# Bàn giao Phần C — Phase 4 (C4.1 & C4.2)

Phạm vi: Tăng HP hiệu lực quái thường +10% (làm tròn 1 lần, giữ nguyên Boss), tăng số lượng quái phòng thường lên `C1=7/7/8`, `C2=7/8/8`, `C3=8/8/9` (spawn đồng thời, không thêm wave) và bố trí cụm 2–3 quái hợp lệ cho cả hai layout phòng thường.

## 1. Bảng HP hiệu lực quái thường & Boss (`C4.1` / `B4.1`)

Công thức duy nhất trong `EntityFactory.effectiveMaxHp`: `Math.round(baseHp * chapterFactor * 1.1)` cho `NORMAL_MOB`, không nhân lặp lại ở bất kỳ lớp nào khác. Boss giữ nguyên bảng HP gốc.

| Mã địch | Base HP | C1 (`×1.00 ×1.10`) | C2 (`×1.25 ×1.10`) | C3 (`×1.50 ×1.10`) | Ghi chú |
|---|---:|---:|---:|---:|---|
| `ash_soldier` | 45 | **50** (`49.5`) | **62** (`61.875`) | **74** (`74.25`) | Làm tròn 1 lần |
| `cinder_archer` | 35 | **39** (`38.5`) | **48** (`48.125`) | **58** (`57.75`) | Làm tròn 1 lần |
| `lost_acolyte` | 40 | **44** (`44.0`) | **55** (`55.0`) | **66** (`66.0`) | Làm tròn 1 lần |
| `warden` / `priest` / `old_king` | 450 / 650 / 900 | **450** | **650** | **900** | Giữ nguyên |

## 2. Thành phần quái chi tiết từng phòng (`C4.1` — bàn giao cho `D4.3`)

| Phòng | Map | Tổng | `ash_soldier` | `cinder_archer` | `lost_acolyte` | Phân cụm (Cụm 1 / 2 / 3) |
|---|---|---:|---:|---:|---:|---|
| `c1_r1` | `normal-l-pairs` | **7** | 4 | 3 | 0 | 3 / 2 / 2 |
| `c1_r2` | `normal-four-bars` | **7** | 3 | 4 | 0 | 3 / 2 / 2 |
| `c1_r3` | `normal-l-pairs` | **8** | 4 | 4 | 0 | 3 / 3 / 2 |
| `c2_r1` | `normal-l-pairs` | **7** | 3 | 2 | 2 | 3 / 2 / 2 |
| `c2_r2` | `normal-four-bars` | **8** | 3 | 3 | 2 | 3 / 3 / 2 |
| `c2_r3` | `normal-l-pairs` | **8** | 3 | 2 | 3 | 3 / 3 / 2 |
| `c3_r1` | `normal-l-pairs` | **8** | 3 | 3 | 2 | 3 / 3 / 2 |
| `c3_r2` | `normal-four-bars` | **8** | 3 | 2 | 3 | 3 / 3 / 2 |
| `c3_r3` | `normal-l-pairs` | **9** | 3 | 3 | 3 | 3 / 3 / 3 |

- **Tổng mob thường & thu nhập trước chi tiêu (khớp D4.3):**
    - **Chapter 1:** 22 mob → **286 vàng** / **32 Soul**
    - **Chapter 2:** 23 mob → **294 vàng** / **33 Soul**
    - **Chapter 3:** 25 mob → **310 vàng** / **35 Soul**
    - **Tổng 3 chapter:** 70 mob thường + 3 boss → **890 vàng** / **100 Soul**
- **Phòng Boss (`c1_r4`, `c2_r4`, `c3_r4`):** giữ nguyên 1 boss (`warden`, `priest`, `old_king`), không thêm wave.

## 3. Bảng 9 marker bố trí cụm cố định (`C4.2` — bàn giao cho `A4.1`)

Sử dụng tập 9 điểm xác định (không random mỗi frame) áp dụng chung trên cả `normal-l-pairs.tmx` và `normal-four-bars.tmx` (`32×20` tile, `player-start = (3.5, 10.5)`, `portal = (28.5, 10.5)`). Mọi điểm đều có khoảng trống 3×3 ô xung quanh, vừa hitbox `0.6`, khoảng cách tâm giữa mọi cặp >= `2.0` tile (>= `0.8`), cách `player-start` >= `8.06` tile (>= `4.0`) và liên thông BFS tới cả người chơi lẫn cổng.

| Marker | Cụm | Tọa độ thế giới `(x, y)` | Dùng cho phòng có |
|---|---:|---|---|
| `enemy-01` | 1 (Tây-Bắc) | `(11.5, 11.5)` | 7, 8, 9 quái |
| `enemy-02` | 1 (Tây-Bắc) | `(13.5, 12.5)` | 7, 8, 9 quái |
| `enemy-03` | 2 (Giữa-Nam) | `(15.5, 7.5)` | 7, 8, 9 quái |
| `enemy-04` | 2 (Giữa-Nam) | `(17.5, 8.5)` | 7, 8, 9 quái |
| `enemy-05` | 3 (Đông-Bắc) | `(26.5, 13.5)` | 7, 8, 9 quái |
| `enemy-06` | 3 (Đông-Bắc) | `(28.5, 14.5)` | 7, 8, 9 quái |
| `enemy-07` | 1 (Tây-Bắc) | `(13.5, 10.5)` | 7, 8, 9 quái |
| `enemy-08` | 2 (Giữa-Nam) | `(17.5, 6.5)` | 8, 9 quái |
| `enemy-09` | 3 (Đông-Bắc) | `(26.5, 15.5)` | 9 quái |

## 4. Ghi chú phối hợp các thành viên
- **A (`A4.1`):** Cần bổ sung marker `enemy-08` và `enemy-09` (và đồng bộ tọa độ cụm `enemy-01`..`enemy-09`) vào `assets/maps/normal-l-pairs.tmx` và `assets/maps/normal-four-bars.tmx` khớp với `RoomTemplates.java` để chạy desktop không báo thiếu spawn ở các phòng 8–9 quái.
- **B (`B4.1`, `B4.2`):** Dùng trực tiếp `EntityFactory.effectiveMaxHp(...)` — thanh HP và combat runtime tự nhận max HP mới mà không nhân thêm lần hai.
- **D (`D4.3`):** Đã mở rộng `RoomDefinition.validate()` lên tối đa 9 quái; cần cập nhật các test kỳ vọng cứng `270 vàng / 30 Soul` sang `286/294/310 vàng` và `32/33/35 Soul`.