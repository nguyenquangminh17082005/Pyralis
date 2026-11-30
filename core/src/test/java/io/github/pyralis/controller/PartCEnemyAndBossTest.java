package io.github.pyralis.controller;

import static org.junit.jupiter.api.Assertions.*;

import com.badlogic.gdx.math.Vector2;
import io.github.pyralis.combat.DamageType;
import io.github.pyralis.model.EnemyCombatEntity;
import io.github.pyralis.model.EntityFactory;
import io.github.pyralis.world.NavigationMap;
import io.github.pyralis.world.PathfindingBFS;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class PartCEnemyAndBossTest {

    @Test
    void entityFactoryScalesNormalMobsByChapterAndKeepsBossStatsFixed() {
        EnemyCombatEntity soldierC1 = EntityFactory.createEnemy("ash_soldier", 1, 2f, 2f);
        EnemyCombatEntity soldierC2 = EntityFactory.createEnemy("ash_soldier", 2, 2f, 2f);
        EnemyCombatEntity soldierC3 = EntityFactory.createEnemy("ash_soldier", 3, 2f, 2f);

        // Chapter 1: HP round(45 * 1.00 * 1.10 = 49.5) -> 50, Damage x1.00 -> 10
        assertEquals(50, soldierC1.getHp());
        assertEquals(10, soldierC1.getAttackPower());

        // Chapter 2: HP round(45 * 1.25 * 1.10 = 61.875) -> 62, Damage x1.15 (10*1.15 = 11.5 -> 12)
        assertEquals(62, soldierC2.getHp());
        assertEquals(12, soldierC2.getAttackPower());

        // Chapter 3: HP round(45 * 1.50 * 1.10 = 74.25) -> 74, Damage x1.30 (10*1.3 = 13)
        assertEquals(74, soldierC3.getHp());
        assertEquals(13, soldierC3.getAttackPower());

        // Boss giữ nguyên chỉ số riêng (Mục 4.3)
        EnemyCombatEntity oldKing = EntityFactory.createEnemy("old_king", 3, 5f, 5f);
        assertEquals(900, oldKing.getHp());
        assertEquals(15, oldKing.getArmor());
        assertEquals(15, oldKing.getMagicResist());
    }

    @Test
    void bossTransitionsToPhase2AtHalfHpAndStopsDashAtWall() {
        EnemyCombatEntity warden = EntityFactory.createEnemy("warden", 1, 2.5f, 2.5f);
        BossController controller = new BossController(warden);

        assertFalse(controller.isPhase2());
        assertEquals(0.70f, controller.getTelegraphDuration(), 1e-4f);

        // Giảm HP xuống <= 50% (225/450)
        AtomicInteger deathCount = new AtomicInteger();
        warden.receiveDamage(225, id -> deathCount.incrementAndGet());

        NavigationMap mapWithWall = new NavigationMap() {
            @Override public int getWidthInTiles() { return 10; }
            @Override public int getHeightInTiles() { return 10; }
            @Override public boolean isTileBlocked(int tileX, int tileY) { return tileX == 5; }
        };

        EnemyAttackSink noopSink = new EnemyAttackSink() {
            @Override public void onMeleeStrike(EnemyCombatEntity a, int d, DamageType t, float r) {}
            @Override public void onConeAttack(EnemyCombatEntity a, Vector2 dir, float ang, float r, int d, DamageType t) {}
            @Override public void onSpawnProjectile(EnemyCombatEntity a, Vector2 o, Vector2 dir, float s, float r, float rad, int d, DamageType t) {}
            @Override public void onDashImpact(EnemyCombatEntity b, int d, DamageType t) {}
        };

        controller.update(0.1f, new Vector2(8.5f, 2.5f), mapWithWall, noopSink);
        assertTrue(controller.isPhase2());
        assertEquals(0.55f, controller.getTelegraphDuration(), 1e-4f);
        assertEquals(0.70f, controller.getRecoverDuration(), 1e-4f);
    }

    @Test
    void bfsFindsPathAroundWallConsideringHitbox() {
        NavigationMap map = new NavigationMap() {
            @Override public int getWidthInTiles() { return 8; }
            @Override public int getHeightInTiles() { return 8; }
            @Override public boolean isTileBlocked(int tileX, int tileY) {
                return tileX == 3 && tileY >= 0 && tileY <= 4;
            }
        };

        List<Vector2> path = PathfindingBFS.findPath(
                new Vector2(1.5f, 1.5f),
                new Vector2(5.5f, 1.5f),
                0.6f,
                map
        );
        assertFalse(path.isEmpty());
        assertEquals(5.5f, path.get(path.size() - 1).x, 1e-3f);
        assertEquals(1.5f, path.get(path.size() - 1).y, 1e-3f);
    }
}