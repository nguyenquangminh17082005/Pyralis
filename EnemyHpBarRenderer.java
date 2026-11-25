
package io.github.pyralis.presentation;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import io.github.pyralis.model.EnemyCombatEntity;
import io.github.pyralis.model.EnemyRole;
import io.github.pyralis.progression.RoomPlaySession;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

final class EnemyHpBarRenderer {

    private static final float DISPLAY_DURATION = 3f;

    // ID quái -> thời điểm kết thúc hiển thị
    private final Map<Long, Float> visibleUntil = new HashMap<>();

    // Nhận diện phiên phòng
    private String currentRoomInstanceId;

    // Được gọi khi nhận một hit hợp lệ từ B
    void onEnemyHit(
            String roomInstanceId,
            long enemyId,
            float simulationTime
    ) {
        changeRoomIfNeeded(roomInstanceId);

        visibleUntil.put(
                enemyId,
                simulationTime + DISPLAY_DURATION
        );
    }

    // Xóa dữ liệu khi chuyển phòng
    private void changeRoomIfNeeded(String roomInstanceId) {
        if (!roomInstanceId.equals(currentRoomInstanceId)) {
            currentRoomInstanceId = roomInstanceId;
            visibleUntil.clear();
        }
    }

    // Vẽ thanh HP trên đầu quái
    void render(
            ShapeRenderer shapes,
            RoomPlaySession session
    ) {
        String roomId = session.room().getRoomInstanceId();

        changeRoomIfNeeded(roomId);

        float now = session.simulationTime();

        Set<Long> aliveIds = new HashSet<>();

        for (EnemyCombatEntity enemy : session.enemies()) {
            if (enemy.isAlive()) {
                aliveIds.add(enemy.getId());
            }
        }

        // Xóa quái chết hoặc hết thời gian hiển thị
        Iterator<Map.Entry<Long, Float>> iterator =
                visibleUntil.entrySet().iterator();

        while (iterator.hasNext()) {
            Map.Entry<Long, Float> entry = iterator.next();

            if (!aliveIds.contains(entry.getKey())
                    || now >= entry.getValue()) {
                iterator.remove();
            }
        }

        shapes.begin(ShapeRenderer.ShapeType.Filled);

        for (EnemyCombatEntity enemy : session.enemies()) {

            long id = enemy.getId();

            if (!enemy.isAlive()
                    || enemy.getRole() == EnemyRole.BOSS
                    || !visibleUntil.containsKey(id)) {
                continue;
            }

            int hp = enemy.getHp();
            int maxHp = enemy.getMaxHp();

            if (maxHp <= 0) {
                continue;
            }

            float percent = Math.max(
                    0f,
                    Math.min(1f, (float) hp / maxHp)
            );

            float width = Math.max(
                    0.65f,
                    enemy.getHitboxSize() * 1.2f
            );

            float height = 0.075f;

            float x = enemy.getPosition().getX() - width / 2f;

            float y = enemy.getPosition().getY()
                    + enemy.getHitboxSize() / 2f
                    + 0.12f;

            // Nền thanh HP
            shapes.setColor(Color.DARK_GRAY);
            shapes.rect(x, y, width, height);

            // Phần HP còn lại
            shapes.setColor(Color.RED);
            shapes.rect(x, y, width * percent, height);
        }

        shapes.end();
    }

    void clear() {
        visibleUntil.clear();
        currentRoomInstanceId = null;
    }
}
