# Bàn giao Phần C — Phase 1 (C1.1 / FIX-02)

Ngày: 24/11/2026  
Phạm vi: Chuẩn bị ca kiểm tra quái mẫu (`C1.1`) theo `PHAN_CONG_PYRALIS_CAI_TIEN_ABCDE.md`, đối chiếu trên nền tích hợp `codex/improve-p1-a`.

## 1. Kết quả rà soát mã nguồn hiện tại (`io.github.pyralis`)

1. **Không sửa code logic trong `core/src/main` ở Phase 1:**
    - Giữ nguyên thông số quái thường Chapter 1 (`ash_soldier`: 45 HP, `cinder_archer`: 35 HP, `lost_acolyte`: 40 HP; hitbox `0.6` tile), số lượng quái mỗi phòng và AI trong `controller/MobController.java`, `controller/BossController.java`, `model/EnemyDefinition.java`, `model/EntityFactory.java`.
2. **Ca quái mẫu trên phòng thường hiện có (`c1_r1`, template `normal-l-pairs`):**
    - **Đòn thường cận chiến (Đấu sĩ / `fighter`):** Áp sát 1 quái trong `c1_r1` (không click khóa mục tiêu trước) và đánh thường → entity mục tiêu giảm HP thực tế sau wind-up `0.10s`.
    - **Đòn đạn tầm xa (Pháp sư / `mage` — đòn thường & Ngọn Lửa Nguyên Thủy):** Bắn đạn thường hoặc kỹ năng đạn vào quái trong `c1_r1` → chỉ entity trúng đạn giảm HP thực tế; đạn bị tường chặn không làm giảm HP.
    - **Kỹ năng AoE Trảm Tro (Đấu sĩ / `fighter` — Ash Cleave):** Đứng đối diện cụm ≥ 2 quái trong `c1_r1` và tung Trảm Tro → đồng thời nhiều entity nằm trong vùng quạt bị giảm HP thực tế trong cùng 1 lần tung chiêu.

## 2. Bằng chứng kiểm thử bổ sung

- Đã bổ sung file kiểm thử tự động: `core/src/test/java/io/github/pyralis/controller/PartCPhase1ReproTest.java` gồm 3 ca:
    1. `c1_1_fighterBasicAttackReducesTargetMobHpInNormalRoom`
    2. `c1_1_mageProjectileBasicAndSkillReduceTargetMobHpInNormalRoom`
    3. `c1_1_fighterAshCleaveReducesHpOnMultipleMobsInNormalRoom`
- Lệnh chạy xác nhận trên Windows:
  ```cmd
  .\gradlew.bat :core:test --tests io.github.pyralis.controller.PartCPhase1ReproTest --tests io.github.pyralis.controller.PartCEnemyAndBossTest
  ```

## 3. Lưu ý phối hợp

- **Với E (`E1.1` / FIX-02):** Đối chiếu trực tiếp 3 ca trên (đòn thường, đạn, Trảm Tro trúng nhiều quái) để xác nhận mọi entity thường thực sự giảm HP đều hiện thanh HP trong 3 giây mà không cần click chọn; trúng tiếp thì gia hạn, Pause dừng đếm, chết hoặc đổi phòng thì xóa sạch; Boss vẫn giữ thanh HUD riêng.
- **Chưa triển khai Phase 2 (`C2.1`–`C2.2`) và Phase 3 (`C3.1`):** Giữ đúng thứ tự phase; chỉ tách nhánh sửa `BossController.java` / `EnemyNavigation.java` sau khi cả nhóm đóng cửa kiểm tra Phase 1.
