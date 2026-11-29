# Bàn giao Phần C — Phase 3 (C3.1 & C3.2)

Phạm vi: Đổi AI quái đánh xa (`C3.1`) và chốt bộ đối thủ/tình huống chuẩn để nhóm cân bằng trang bị & chỉ số hai class (`C3.2`). Không tăng HP hoặc số lượng quái trong Phase 3.

## 1. Thay đổi AI Ranged (`C3.1`)

- **File sửa:** `core/src/main/java/io/github/pyralis/controller/MobController.java`.
- **Hành vi mới cho `cinder_archer` và `lost_acolyte`:**
    - **Trong tầm (`<= attackRange`) và có LOS:** Đứng tại chỗ vào `TELEGRAPH` → bắn → `RECOVER`, kể cả khi người chơi áp sát dưới `preferredMinRange` (không còn chạy lùi).
    - **Ngoài tầm (`> attackRange`):** Đuổi theo người chơi qua `EnemyNavigation`; áp dụng bước đệm **hysteresis `0.35` tile** (kèm timeout `0.35s` nếu bị cản) để không rung qua lại đúng ranh giới `6.0`/`6.5` tile.
    - **Trong tầm nhưng bị tường che LOS:** Tìm ô bắn hợp lệ bằng `PathfindingBFS.findRangedPositionTile(..., minRange = 0f, ...)` (khóa ô bắn cho tới khi người chơi dịch `>= 0.5` tile hoặc tới nơi; nếu kẹt `0.30s` thì tạm lùi về đuổi vòng `0.75s` để tránh vòng lặp). Không viết lại pathfinding lớn (để Phase 4 nếu cần).
    - **Giữ nguyên hoàn toàn:** Nhịp báo đòn/nghỉ (`0.55s/0.90s` cho `cinder_archer`, `0.65s/1.00s` cho `lost_acolyte`), tốc độ đạn (`8.0`/`6.5`), bán kính đạn (`0.10`/`0.18`), loại sát thương và logic `ash_soldier`.
- **Kiểm thử tự động:**
    - Thêm `PartCPhase3RangedAiTest.java` (áp sát đứng bắn, đuổi ngoài tầm không rung biên, tìm ô bắn qua tường, khóa chỉ số Phase 3).
    - Cập nhật 1 test cũ trong `Phase3EnemyTest.java` (`rangedMovesAwayWhenThereIsAReachableRetreat` → `rangedStandsGroundAndFiresEvenWhenPlayerClosesIn`) do test cũ kiểm tra hành vi chạy lùi đã bỏ.

## 2. Bộ đối thủ chuẩn và tình huống so sánh trang bị (`C3.2`)

### 2.1. Bảng chỉ số đối thủ chuẩn hiện hành (chưa tăng HP/số quái)

| Mã địch | Tên hiển thị | Vai trò / Đòn | C1 HP / ATK | C2 HP / ATK | C3 HP / ATK | Giáp / Kháng | Tầm / Tốc chạy | Nhịp đòn (Telegraph / Recover) |
|---|---|---|---:|---:|---:|---:|---:|---:|
| `ash_soldier` | Lính Tro | Cận chiến (Vật lý) | 45 / 10 | 56 / 12 | 68 / 13 | 0 / 0 | 1.1 / 2.4 | 0.40s / 0.70s |
| `cinder_archer` | Cung Thủ Tàn | Đánh xa (Vật lý, đạn 8.0, r=0.10) | 35 / 9 | 44 / 10 | 53 / 12 | 0 / 0 | 6.0 / 2.0 | 0.55s / 0.90s |
| `lost_acolyte` | Tu Sĩ Lạc Hồn | Đánh xa (Phép, đạn 6.5, r=0.18) | 40 / 12 | 50 / 14 | 60 / 16 | 0 / 0 | 6.5 / 1.8 | 0.65s / 1.00s |
| `warden` | Vệ Binh Cổng Tro | Boss C1 (`c1_r4`) | 450 / 16 | — | — | 10 / 5 | 2.2 / 2.4 | 0.70s / 0.90s (P2: 0.55s / 0.70s) |
| `priest` | Tư Tế Giam Hồn | Boss C2 (`c2_r4`) | — | 650 / 12 | — | 5 / 15 | 6.5 / 2.0 | 0.70s / 0.90s (P2: 0.55s / 0.70s) |
| `old_king` | Ý Thức Vua Cũ | Boss C3 (`c3_r4`) | — | — | 900 / 22 | 15 / 15 | 7.0 / 2.2 | 0.70s / 0.90s (P2: 0.55s / 0.70s) |

### 2.2. Phòng chuẩn, vị trí spawn và seed cho lượt so sánh Gear (khớp mốc shop D3.1)

- **Seed / tính lặp lại:** Phase 3 **không dùng random spawn** — thành phần quái và marker (`player-start`, `enemy-01`..`enemy-07`, `portal`) cố định tuyệt đối theo `RoomCatalog` + `RoomTemplates`. Yếu tố ngẫu nhiên duy nhất trong combat là roll Crit (khi đo DPS chuẩn bằng test, đặt `critRate = 0` hoặc chạy lặp 3 lượt lấy trung bình khi chơi tay).
- **4 mốc phòng chuẩn dùng chung cho cả Đấu sĩ (`fighter`) và Pháp sư (`mage`):**

| Mốc đo | Phòng & Map | Mục đích so sánh (đối chiếu D3.1) | Số lượng / Bố cục |
|---|---|---|---|
| **Mốc 1 — Khởi đầu (Đồ Đồng)** | `c1_r2` (`maps/normal-four-bars.tmx`) | Đo cảm giác quái ranged đứng bắn có tường che với vũ khí/giáp Đồng trước shop đầu tiên | 7 mob thường (`enemy-01`..`enemy-07`), player tại `player-start` |
| **Mốc 2 — Bậc Bạc** | `c1_r3` (`maps/normal-l-pairs.tmx`) & `c1_r4` (`maps/boss-open.tmx`) | So sánh Đồng vs Giáp Bạc (120g sau `c1_r2`) / Vũ khí Bạc (180g sau `c1_r3`) trên mob C1 và Boss `warden` (450 HP) | `c1_r3`: 7 mob thường; `c1_r4`: 1 boss `warden` tại `enemy-01` |
| **Mốc 3 — Bậc Vàng** | `c2_r2` (`maps/normal-four-bars.tmx`) & `c2_r4` (`maps/boss-open.tmx`) | So sánh hiệu quả Vũ khí Vàng (340g sau `c2_r2`) trên mob C2 (+25% HP) và Boss `priest` (650 HP) | `c2_r2`: 7 mob thường; `c2_r4`: 1 boss `priest` tại `enemy-01` |
| **Mốc 4 — Cuối game (Kim cương)** | `c3_r3` (`maps/normal-l-pairs.tmx`) & `c3_r4` (`maps/boss-open.tmx`) | Kiểm tra sức chịu đòn & thời gian hạ mob C3 (+50% HP) và Boss `old_king` (900 HP) ở cuối chiến dịch | `c3_r3`: 7 mob thường; `c3_r4`: 1 boss `old_king` tại `enemy-01` |

### 2.3. Cách chạy cùng tình huống cho hai class (không đè save thật)

Dùng cơ chế sandbox của D (`-Dpyralis.saveDir`) để tách riêng từng lượt thử Rank 0 và Đã nâng cho `fighter` và `mage`, ghi lại cho mỗi mốc: thời gian clear, HP còn lại, số lần dùng skill/bình, số lần thiếu mana, trang bị và vàng hiện có để A3.2 tổng hợp.

## 3. Nhận xét tác động của AI đứng bắn tới Đấu sĩ vs Pháp sư

- **Đấu sĩ (`fighter`) dễ tiếp cận và ít ức chế hơn rõ rệt:** Trước đây khi Đấu sĩ áp sát, `cinder_archer` và `lost_acolyte` lập tức bỏ chạy ra ngoài `4.0` tile khiến Đấu sĩ phải đuổi dài (đặc biệt nặng nếu B3.3 thử giảm tốc chạy xuống `3.25`), vừa mất nhịp chém vừa khó gom mục tiêu cho Trảm Tro. Với AI mới, khi áp sát thành công, Đấu sĩ đánh trúng ổn định và hạ quái ranged nhanh hơn rõ rệt.
- **Vẫn giữ áp lực sát thương ở cự ly gần (không làm Đấu sĩ quá dễ):** Vì quái ranged không mất thời gian quay đầu chạy lùi mà lập tức vào `TELEGRAPH` (`0.55s`/`0.65s`) và bắn thẳng ở cự ly gần — nhất là `lost_acolyte` gây sát thương phép (`12/14/16`) xuyên giáp vật lý cao của Đấu sĩ — nếu Đấu sĩ đứng yên chém trực diện không né ngang theo hướng báo đòn thì vẫn mất máu nhanh.
- **Tác động với Pháp sư (`mage`):** Khi giữ khoảng cách tầm xa ít thay đổi so với trước, nhưng dễ căn góc Ngọn Lửa Nguyên Sơ hơn vì mục tiêu ranged đứng yên trong suốt thời gian `TELEGRAPH` thay vì chạy giật lùi bất ngờ.
- **Ghi chú chơi thử cho A3.2:** Kết quả nhận xét cuối cần xác nhận thêm sau 1 lượt chơi tay đầy đủ cả hai class trên bản ghép cấu hình B3.2/B3.3 (đặc biệt đo HP còn lại của Đấu sĩ ở `c1_r2` và `c2_r2` khi có nhiều `lost_acolyte`).