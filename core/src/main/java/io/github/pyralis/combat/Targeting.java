package io.github.pyralis.combat;

import io.github.pyralis.model.CombatEntity;
import io.github.pyralis.model.Position;
import java.util.List;

public class Targeting {

    // lop tien ich khong can khoi tao
    private Targeting() {}

    // ham tim muc tieu khi nguoi choi click chuot
    public static CombatEntity getTargetAtPosition(Position mousePos, List<CombatEntity> entities) {
        CombatEntity selectedTarget = null;

        for (CombatEntity entity : entities) {
            if (isInsideHitbox(mousePos, entity)) {
                // neu nhieu quai dung de len nhau, uu tien chon entity co ID nho nhat de on dinh ket qua
                if (selectedTarget == null || entity.getId() < selectedTarget.getId()) {
                    selectedTarget = entity;
                }
            }
        }
        return selectedTarget;
    }

    // ham phu tro kiem tra xem toa do chuot co nam trong hop va cham khong
    private static boolean isInsideHitbox(Position pos, CombatEntity entity) {
        // su dung cac ham lay canh hitbox tu lop Bounds ban da viet
        float left = entity.getHitbox().GetLeftEdge(entity.getPosition());
        float right = entity.getHitbox().GetRightEdge(entity.getPosition());
        float top = entity.getHitbox().GetUpEdge(entity.getPosition());
        float bottom = entity.getHitbox().GetDownEdge(entity.getPosition());

        return pos.getX() >= left && pos.getX() <= right &&
               pos.getY() >= bottom && pos.getY() <= top;
    }
}
