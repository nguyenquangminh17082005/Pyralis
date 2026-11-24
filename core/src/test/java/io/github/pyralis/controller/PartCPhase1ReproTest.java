package io.github.pyralis.controller;

import static org.junit.jupiter.api.Assertions.*;

import com.badlogic.gdx.math.Vector2;
import io.github.pyralis.combat.ActionResult;
import io.github.pyralis.model.CombatEntity;
import io.github.pyralis.model.EnemyCombatEntity;
import io.github.pyralis.model.PlayableCharacterFactory;
import io.github.pyralis.persistence.SaveDtos.ProfileDto;
import io.github.pyralis.persistence.SaveDtos.VitalsDto;
import io.github.pyralis.progression.CampaignSession;
import io.github.pyralis.progression.RoomCatalog;
import io.github.pyralis.progression.RoomPlaySession;
import io.github.pyralis.world.GridCollisionWorld;
import io.github.pyralis.world.RoomGeometry;
import io.github.pyralis.world.RoomTemplates;
import io.github.pyralis.world.WorldPoint;
import java.util.HashMap;
import org.junit.jupiter.api.Test;

class PartCPhase1ReproTest {

    private RoomPlaySession openNormalRoomC1R1(String characterKind) {
        var campaign = new CampaignSession(new ProfileDto());
        var stats = PlayableCharacterFactory.baseStats(characterKind);
        String weaponId = characterKind.equals("mage") ? "staff_bronze" : "sword_bronze";
        campaign.startNewCampaign(
                characterKind,
                "chapter_1",
                "c1_r1",
                weaponId,
                new VitalsDto(stats.getMaxHp(), stats.getMaxMana(), stats.getMaxSta())
        );

        var definition = RoomCatalog.room("c1_r1");
        var template = RoomTemplates.byId("normal-l-pairs");
        var cells = new boolean[template.width()][template.height()];
        template.walls().forEach(c -> cells[c.x()][c.y()] = true);
        var spawns = new HashMap<String, WorldPoint>();
        for (int i = 0; i < template.enemies().size(); i++) {
            spawns.put("enemy-0" + (i + 1), template.enemies().get(i));
        }

        return new RoomPlaySession(
                campaign,
                definition,
                new RoomGeometry(
                        new GridCollisionWorld(template.width(), template.height(), cells),
                        template.player(),
                        spawns,
                        template.portal()
                ),
                null
        );
    }

    private static void moveEnemy(CombatEntity enemy, float x, float y) {
        if (enemy instanceof EnemyCombatEntity enemyEntity) {
            enemyEntity.setWorldPosition(x, y);
        } else {
            enemy.getPosition().setX(x);
            enemy.getPosition().setY(y);
        }
    }

    @Test
    void c1_1_fighterBasicAttackReducesTargetMobHpInNormalRoom() {
        try (var scene = openNormalRoomC1R1("fighter")) {
            scene.tick(0.81f, Vector2.Zero);
            var target = scene.enemies().get(0);
            int hpBefore = target.getVitals().getHp();

            scene.player().getPosition().setX(target.getPosition().getX() - 1.0f);
            scene.player().getPosition().setY(target.getPosition().getY());

            assertEquals(ActionResult.SUCCESS, scene.combat().requestBasicAttack(target.getId()));
            for (int frame = 0; frame < 12; frame++) {
                scene.tick(1f / 60f, Vector2.Zero);
            }

            assertTrue(
                    target.getVitals().getHp() < hpBefore,
                    "Quai trung don thuong cua Dau si phai giam HP thuc te"
            );
        }
    }

    @Test
    void c1_1_mageProjectileBasicAndSkillReduceTargetMobHpInNormalRoom() {
        try (var scene = openNormalRoomC1R1("mage")) {
            scene.tick(0.81f, Vector2.Zero);
            var basicTarget = scene.enemies().get(0);
            int basicHpBefore = basicTarget.getVitals().getHp();

            scene.player().getPosition().setX(basicTarget.getPosition().getX() - 1.0f);
            scene.player().getPosition().setY(basicTarget.getPosition().getY());

            assertEquals(ActionResult.SUCCESS, scene.combat().requestBasicAttack(basicTarget.getId()));
            for (int frame = 0; frame < 30; frame++) {
                scene.tick(1f / 60f, Vector2.Zero);
            }

            assertTrue(
                    basicTarget.getVitals().getHp() < basicHpBefore,
                    "Quai trung dan thuong cua Phap su phai giam HP thuc te"
            );
        }

        try (var scene = openNormalRoomC1R1("mage")) {
            scene.tick(0.81f, Vector2.Zero);
            var skillTarget = scene.enemies().get(0);
            int skillHpBefore = skillTarget.getVitals().getHp();

            scene.player().getPosition().setX(skillTarget.getPosition().getX() - 1.0f);
            scene.player().getPosition().setY(skillTarget.getPosition().getY());

            assertEquals(
                    ActionResult.SUCCESS,
                    scene.combat().requestSkill(new WorldPoint(
                            skillTarget.getPosition().getX(),
                            skillTarget.getPosition().getY()
                    ))
            );
            for (int frame = 0; frame < 30; frame++) {
                scene.tick(1f / 60f, Vector2.Zero);
            }

            assertTrue(
                    skillTarget.getVitals().getHp() < skillHpBefore,
                    "Quai trung dan ky nang cua Phap su phai giam HP thuc te"
            );
        }
    }

    @Test
    void c1_1_fighterAshCleaveReducesHpOnMultipleMobsInNormalRoom() {
        try (var scene = openNormalRoomC1R1("fighter")) {
            scene.tick(0.81f, Vector2.Zero);
            assertTrue(scene.enemies().size() >= 2, "Phong thuong c1_r1 phai co it nhat 2 quai");

            var firstMob = scene.enemies().get(0);
            var secondMob = scene.enemies().get(1);
            float ex = firstMob.getPosition().getX();
            float ey = firstMob.getPosition().getY();

            scene.player().getPosition().setX(ex - 1.0f);
            scene.player().getPosition().setY(ey);
            moveEnemy(secondMob, ex - 0.25f, ey);

            int firstHpBefore = firstMob.getVitals().getHp();
            int secondHpBefore = secondMob.getVitals().getHp();

            assertEquals(
                    ActionResult.SUCCESS,
                    scene.combat().requestSkill(new WorldPoint(ex + 2.0f, ey))
            );
            for (int frame = 0; frame < 3; frame++) {
                scene.tick(1f / 60f, Vector2.Zero);
            }

            assertTrue(
                    firstMob.getVitals().getHp() < firstHpBefore,
                    "Quai thu 1 trong vung quat Tram Tro phai giam HP thuc te"
            );
            assertTrue(
                    secondMob.getVitals().getHp() < secondHpBefore,
                    "Quai thu 2 trong vung quat Tram Tro phai giam HP thuc te"
            );
        }
    }
}
