package io.github.pyralis.combat;

import io.github.pyralis.model.Position;

public interface Skill {
    // mac dinh moi phuong thuc se deu co la public abstrac nen chi can viet kieu tra ve va ten ham

    // Phương thức trả về hình học của vùng ảnh hưởng (Preview)
    // Giúp UI vẽ được tia ngắm/vùng ảnh hưởng trước khi thực thi đòn đánh
    // Tạm để Object cho tới khi có lớp hình học cụ thể (ví dụ: Circle, Polygon...)
    Object getPreview(CombatContext context, Position aimDirection);


    ActionResult tryCast(CombatContext context, Position aimDirection);
}
