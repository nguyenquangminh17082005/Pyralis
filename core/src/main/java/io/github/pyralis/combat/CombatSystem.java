package io.github.pyralis.combat;

import io.github.pyralis.model.CombatEntity;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.DoubleSupplier;
import io.github.pyralis.controller.HazardCycleController;
/** One ordered damage pass, independent from screens and progression. */
public final class CombatSystem {
    private record Hit(long attack, long target) {}
    private final ArrayList<DamageEvent> queue = new ArrayList<>();
    private final Set<Hit> applied = new HashSet<>();
    private final DoubleSupplier random;
    private BiPredicate<DamageEvent, CombatEntity> hitAllowed = (event, target) -> true;
    private Consumer<DamageEvent> hitListener = ignored -> {};
    private BiConsumer<DamageEvent, Integer> hitDamageListener = (ignoredEvent, ignoredDamage) -> {};
    private BiConsumer<DamageEvent, DamageResult> hitResultListener = (ignoredEvent, ignoredResult) -> {};

    public CombatSystem() { this(Math::random); }
    public CombatSystem(DoubleSupplier random) { this.random = Objects.requireNonNull(random); }

    public void allowHit(BiPredicate<DamageEvent, CombatEntity> rule) { hitAllowed = Objects.requireNonNull(rule); }
    public void onHit(Consumer<DamageEvent> listener) { hitListener = Objects.requireNonNull(listener); }
    public void onHitWithDamage(BiConsumer<DamageEvent, Integer> listener) { hitDamageListener = Objects.requireNonNull(listener); }
    public void onHitResult(BiConsumer<DamageEvent, DamageResult> listener) { hitResultListener = Objects.requireNonNull(listener); }
    public void queueDamage(DamageEvent event) { if (event != null) queue.add(event); }

    public void processCombatTick(CombatContext context, Map<Long, CombatEntity> entities) {
        queue.sort(Comparator.comparingDouble(DamageEvent::getTimestamp)
                .thenComparingLong(DamageEvent::getAttackerId).thenComparingLong(DamageEvent::getTargetId)
                .thenComparingLong(DamageEvent::getAttackId));
        for (DamageEvent event : queue) {
            CombatEntity target = entities.get(event.getTargetId());
            if (target == null || target.getVitals().isDead()) continue;
            boolean environmental = event.getAttackerId() == HazardCycleController.ENVIRONMENTAL_SOURCE_ID;
            CombatEntity attacker = environmental ? null : entities.get(event.getAttackerId());
            if (!environmental && (attacker == null || attacker.getTeam() == target.getTeam())) continue;
            if (environmental && Float.isNaN(event.rawDamage())) continue;
            if (event.getAttackId() != 0 && !applied.add(new Hit(event.getAttackId(), target.getId()))) continue;
            if (!hitAllowed.test(event, target)) continue;
            DamageResult result = Float.isNaN(event.rawDamage())
                    ? DamageCalculator.calculateFinalResult(attacker, target, event.getDamageCoefficient(), event.getDamageType(), random.getAsDouble())
                    : DamageCalculator.calculateResult(event.rawDamage(), event.critRate(), event.critMultiplier(), target, event.getDamageType(), random.getAsDouble());
            if (result.getFinalDamage() <= 0) continue;
            target.receiveDamage(result);
            hitListener.accept(event);
            hitDamageListener.accept(event, result.getFinalDamage());
            hitResultListener.accept(event, result);
        }
        queue.clear();
    }

    public ActionResult executeBasicAttack(CombatEntity actor, CombatEntity target, CombatContext context) {
        return actor == null ? ActionResult.BLOCKED : actor.tryBasicAttack(context, target);
    }

    public void clear() { queue.clear(); applied.clear(); }
}