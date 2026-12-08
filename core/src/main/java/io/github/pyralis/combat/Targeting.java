package io.github.pyralis.combat;

import io.github.pyralis.model.CombatEntity;
import io.github.pyralis.model.Position;
import java.util.List;

public class Targeting {
    /** Back to front; lower Y is drawn last, then the smaller stable ID. */
    public static final java.util.Comparator<CombatEntity> DRAW_ORDER = java.util.Comparator
            .comparingDouble((CombatEntity actor) -> actor.getPosition().getY()).reversed()
            .thenComparing(java.util.Comparator.comparingLong(CombatEntity::getId).reversed());

    // lop tien ich khong can khoi tao
    private Targeting() {}

    // ham tim muc tieu khi nguoi choi click chuot
    public static CombatEntity getTargetAtPosition(Position mousePos, List<CombatEntity> entities) {
        CombatEntity selectedTarget = null;

        for (CombatEntity entity : entities) {
            if (!entity.getVitals().isDead() && isInsideHitbox(mousePos, entity)) {
                // Choose the last rendered hitbox, using the same ordering as the world renderer.
                if (selectedTarget == null || DRAW_ORDER.compare(entity, selectedTarget) > 0) {
                    selectedTarget = entity;
                }
            }
        }
        return selectedTarget;
    }

    // ham phu tro kiem tra xem toa do chuot co nam trong hop va cham khong
    private static boolean isInsideHitbox(Position pos, CombatEntity entity) {
        float left = entity.getHitbox().GetLeftEdge(entity.getPosition());
        float right = entity.getHitbox().GetRightEdge(entity.getPosition());
        float bottom = entity.getHitbox().GetDownEdge(entity.getPosition());
        float headExtra = entity.getTeam() == io.github.pyralis.model.Team.ENEMY
                ? entity.getHitbox().getHeight() * 0.9f
                : 0f;
        float top = entity.getHitbox().GetUpEdge(entity.getPosition()) + headExtra;

        return pos.getX() >= left && pos.getX() <= right &&
                pos.getY() >= bottom && pos.getY() <= top;
    }
}
