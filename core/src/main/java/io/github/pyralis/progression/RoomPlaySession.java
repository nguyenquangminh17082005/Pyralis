package io.github.pyralis.progression;

import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import io.github.pyralis.controller.HazardCycleController;
import io.github.pyralis.controller.HazardStateView;
import io.github.pyralis.controller.HazardTriggerSink;
import io.github.pyralis.model.CombatEntity;
import io.github.pyralis.model.EnemyCombatEntity;
import io.github.pyralis.model.EntityFactory;
import io.github.pyralis.model.PlayableCharacterFactory;
import io.github.pyralis.movement.PlayerMovement;
import io.github.pyralis.persistence.SaveDtos.VitalsDto;
import io.github.pyralis.world.HazardZone;
import io.github.pyralis.world.PortalService;
import io.github.pyralis.world.RoomGeometry;
import io.github.pyralis.world.WorldPoint;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Connects existing B entities, C spawning/hazards and D room/portal state without a second wallet. */
public final class RoomPlaySession implements AutoCloseable {
    /** Phase 5 A5.1: bật bẫy 3x3 trên phòng giữa C2 (c2_r2) và C3 (c3_r2). */
    public static final String PHASE5_HAZARD_ROOM_ID = "c2_r2";
    public static final Set<String> PHASE5_HAZARD_ROOM_IDS = Set.of("c2_r2", "c3_r2");

    private final CampaignSession campaign;
    private final RoomDefinition definition;
    private final RoomGeometry geometry;
    private final RoomSession room;
    private final CombatEntity player;
    private final List<EnemyCombatEntity> enemies = new ArrayList<>();
    private final List<EnemyCombatEntity> enemiesView = java.util.Collections.unmodifiableList(enemies);
    private final PortalService portals = new PortalService();
    private final PlayerMovement movement;
    private final io.github.pyralis.combat.RoomCombatRuntime combat;
    private final HazardCycleController hazards;
    private HazardTriggerSink hazardTriggerSink = HazardTriggerSink.NOOP;
    private float simulationTime;
    private boolean gameplayBlocked;

    public List<HazardZone> activeHazards() {
        return PHASE5_HAZARD_ROOM_IDS.contains(definition.id()) ? geometry.hazards() : List.of();
    }

    public List<HazardStateView> hazardStates() {
        return hazards.views();
    }

    public void setHazardTriggerSink(HazardTriggerSink sink) {
        this.hazardTriggerSink = sink == null ? HazardTriggerSink.NOOP : sink;
    }

    public RoomPlaySession(CampaignSession campaign, RoomDefinition definition,
                           RoomGeometry geometry, VitalsDto entryVitals) {
        this(campaign, definition, geometry, entryVitals, null);
    }

    public RoomPlaySession(CampaignSession campaign, RoomDefinition definition, RoomGeometry geometry,
                           VitalsDto entryVitals, io.github.pyralis.combat.CombatCarryover entryCombat) {
        this(campaign, definition, geometry, entryVitals, entryCombat, null);
    }

    /** Navigation is injected by the desktop scene; omitted only in isolated B/D tests. */
    public RoomPlaySession(CampaignSession campaign, RoomDefinition definition, RoomGeometry geometry,
                           VitalsDto entryVitals, io.github.pyralis.combat.CombatCarryover entryCombat,
                           io.github.pyralis.world.NavigationMap navigation) {
        this(campaign, definition, geometry, entryVitals, entryCombat, navigation, Math::random);
    }

    /** The composition root can supply a seeded roll stream for reproducible integration checks. */
    public RoomPlaySession(CampaignSession campaign, RoomDefinition definition, RoomGeometry geometry,
                           VitalsDto entryVitals, io.github.pyralis.combat.CombatCarryover entryCombat,
                           io.github.pyralis.world.NavigationMap navigation, java.util.function.DoubleSupplier random) {
        if (entryCombat != null && entryVitals == null) {
            throw new IllegalArgumentException("Carryover requires current vitals");
        }
        this.campaign = campaign;
        this.definition = definition;
        this.geometry = geometry;
        room = new RoomSession(definition, campaign.getCampaignId());
        if (!room.matchesCampaign(campaign)) {
            throw new IllegalArgumentException("Room/campaign mismatch");
        }
        movement = new PlayerMovement(geometry.collision());
        player = PlayableCharacterFactory.create(campaign, geometry.playerSpawn());
        if (entryVitals != null) {
            player.getVitals().setInitialHp(entryVitals.hp, player.getBaseStats().getMaxHp());
            player.getVitals().setInitialMana(entryVitals.mana, player.getBaseStats().getMaxMana());
            player.getVitals().setInitialStamina(entryVitals.stamina, player.getBaseStats().getMaxSta());
        }
        requireFree(player);
        for (var entry : definition.enemies()) {
            WorldPoint spawn = geometry.enemySpawns().get(entry.spawnId());
            if (spawn == null) {
                throw new IllegalArgumentException("Missing spawn: " + entry.spawnId());
            }
            EnemyCombatEntity enemy = EntityFactory.createEnemy(entry.definitionId(),
                    RoomCatalog.chapterNumber(definition.chapterId()), spawn.x(), spawn.y());
            requireFree(enemy);
            enemy.setDeathListener(entity -> room.onEnemyDied(room.getRoomInstanceId(), entity.getId()));
            enemies.add(enemy);
        }
        room.completeSpawn(enemies.stream().map(EnemyCombatEntity::getId).toList());

        long hazardSeed = 2026L ^ definition.id().hashCode() ^ room.getRoomInstanceId().hashCode();
        hazards = HazardCycleController.forRoom(definition, activeHazards(), geometry.collision(), hazardSeed);

        combat = new io.github.pyralis.combat.RoomCombatRuntime(player, enemies, geometry.collision(),
                room.getRoomInstanceId(), () -> room.getState() == RoomState.ACTIVE && !gameplayBlocked, random);
        combat.connectHazards(this::hazardStates);
        combat.restore(entryCombat);
        if (navigation != null) {
            combat.connectEnemies(enemies, navigation);
        }
    }

    public void tick(float delta, Vector2 direction) {
        if (!Float.isFinite(delta) || delta < 0) {
            throw new IllegalArgumentException("Invalid tick delta");
        }
        if (gameplayBlocked) {
            return;
        }
        RoomState state = room.getState();
        if (state == RoomState.FAILED || state == RoomState.STORY || state == RoomState.VICTORY
                || state == RoomState.TRANSITIONING || state == RoomState.DISPOSED) {
            return;
        }
        if (player.getVitals().isDead()) {
            hazards.deactivateOnRoomClear();
            combat.stop();
            room.finishCombatTick(false, campaign);
            return;
        }
        float combatDelta = delta;
        if (state == RoomState.LOADING) {
            float countdown = room.getEntryCountdown();
            room.updateLoadingCountdown(delta);
            combatDelta = Math.max(0, delta - countdown);
        }
        if (room.getState() == RoomState.ACTIVE) {
            simulationTime += combatDelta;
            combat.move(direction, combatDelta);
            float dirX = direction == null ? 0f : direction.x;
            float dirY = direction == null ? 0f : direction.y;
            hazards.update(
                    combatDelta,
                    simulationTime,
                    player.getPosition().getX(),
                    player.getPosition().getY(),
                    dirX,
                    dirY,
                    hazardTriggerSink
            );
            combat.update(combatDelta, simulationTime);
        } else if (room.getState() == RoomState.PORTAL_READY) {
            combat.updateFacing(direction);
            Rectangle moved = movement.move(hitbox(player), direction,
                    player.getEffectiveStats().getTotalRunSpeed(), delta);
            player.getPosition().setX(moved.x + moved.width / 2f);
            player.getPosition().setY(moved.y + moved.height / 2f);
        }
        RoomState beforeFinish = room.getState();
        room.finishCombatTick(!player.getVitals().isDead(), campaign);
        if (beforeFinish == RoomState.ACTIVE && room.getState() != RoomState.ACTIVE) {
            hazards.deactivateOnRoomClear();
            combat.stop();
        }
        if (room.markPortalPreparedOnce() && definition.nextRoomId() != null) {
            portals.prepare(definition.id(), definition.chapterId(), definition.nextRoomId(),
                    definition.nextChapterId(), geometry.portalSpawn().x(), geometry.portalSpawn().y());
        }
        portals.update(delta);
    }

    public static Rectangle hitbox(CombatEntity entity) {
        var bounds = entity.getHitbox();
        var position = entity.getPosition();
        return new Rectangle(position.getX() - bounds.getWidth() / 2f,
                position.getY() - bounds.getHeight() / 2f, bounds.getWidth(), bounds.getHeight());
    }

    private void requireFree(CombatEntity entity) {
        if (geometry.collision().isBlocked(hitbox(entity))) {
            throw new IllegalArgumentException("Blocked actor spawn in " + definition.id());
        }
    }

    public VitalsDto currentVitals() {
        var vitals = player.getVitals();
        return new VitalsDto(vitals.getHp(), vitals.getMana(), vitals.getStamina());
    }

    public io.github.pyralis.combat.RoomCombatRuntime combat() { return combat; }
    public CampaignSession campaign() { return campaign; }
    public RoomDefinition definition() { return definition; }
    public RoomSession room() { return room; }
    public CombatEntity player() { return player; }
    public List<EnemyCombatEntity> enemies() { return enemiesView; }
    public PortalService portals() { return portals; }
    public RoomGeometry geometry() { return geometry; }

    public void setGameplayBlocked(boolean blocked) {
        gameplayBlocked = blocked;
        hazards.setPaused(blocked);
    }

    public float simulationTime() { return simulationTime; }

    @Override
    public void close() {
        hazards.close();
        hazardTriggerSink = HazardTriggerSink.NOOP;
        combat.close();
        portals.releaseActivePortal();
        enemies.forEach(entity -> entity.setDeathListener(null));
        room.dispose();
    }
}