# Bàn giao Phần D — Phase 5 (Option Bẫy 4×4 & Hazard Lifecycle)

Nền tích hợp: `codex/bcd-local-playtest` (`io.github.pyralis`).  
Phạm vi Phần D: Định nghĩa hình học/an toàn cho bẫy **4×4 ô** (`HazardZone4x4`), vòng đời theo phiên phòng (`RoomHazardLifecycle`), bộ preset an toàn theo 12 phòng (`RoomHazardPresets`) và kiểm thử tự động (`PartDPhase5Hazard4x4Test`). Không chỉnh sửa schema `save.json` (bẫy là trạng thái runtime theo phiên phòng, tự reset sạch khi Retry/Continue).

## 1. Quy tắc kỹ thuật của Option Bẫy 4×4

- **Kích thước cố định:** `4×4` tile (`128×128 px` với `tileSize = 32f`), hỗ trợ khởi tạo từ tọa độ tile (`HazardZone4x4.standard(...)`) hoặc tọa độ thế giới từ object Tiled của A5 (`HazardZone4x4.fromWorldTopLeft(...)`).
- **Kiểm tra bố trí an toàn (`HazardZone4x4.validateLayout`):**
  - Bẫy 4×4 phải nằm gọn trong vùng chơi (chừa tường viền 1 ô).
  - Không đè lên vùng an toàn quanh `player-start` và `portal` (bán kính mặc định `96 px` = 3 ô).
  - Không trùng ID và không chồng lấn với bẫy 4×4 khác.
- **Chu kỳ trạng thái xác định (Deterministic Lifecycle):**
  - `IDLE` (2,5s + độ trễ khởi động) → `TELEGRAPH` (1,0s cảnh báo để người chơi né/lướt) → `ACTIVE` (1,5s gây sát thương mỗi `0,5s`: C1 = 8, C2 = 10, C3 = 12) → quay lại `IDLE`.
- **Ràng buộc theo `RoomState`:**
  - Chỉ chạy đồng hồ và gây sát thương khi `RoomState == ACTIVE` và `!paused`.
  - Đóng băng hoàn toàn (không chạy bù) khi `LOADING`, `paused` (Pause/Shop/Truyện/mất focus).
  - Tự động chuyển `DISARMED` ngay khi phòng sang `PORTAL_READY`, `STORY` hoặc `FAILED` để người chơi đi shop/cổng an toàn sau khi dọn phòng.
  - Gọi `dispose()` khi Retry / đổi phòng / unload: dọn sạch hàng đợi sự kiện và chặn mọi hit/âm thanh muộn.

## 2. Hợp đồng nối ghép cho A5, B5, E5

- **Cho A (Map/Tiled):** Có thể đọc marker bẫy 4×4 từ `.tmx` rồi chuyển bằng `HazardZone4x4.fromWorldTopLeft(id, kind, objX, objY, 32f, delay, RoomHazardPresets.damageForChapter(chapter))`, hoặc dùng ngay danh sách mặc định `RoomHazardPresets.forRoom(roomId)`.
- **Cho B (Combat):** Trong fixed tick của `RoomPlaySession`, truyền `TargetHitbox` của người chơi (với `invulnerable = playerDash.isInvulnerable()`) vào `hazards.step(dt, roomSession, paused, targets)` rồi áp dụng danh sách `HazardDamageHit` trả về lên HP người chơi. Nếu người chơi chết do bẫy, gọi `roomSession.finishCombatTick(false, campaign)` như chuẩn `PLAYER_FAILED`.
- **Cho E (Renderer & Audio):**
  - Đọc `hazards.snapshots()` (`HazardSnapshot`) để vẽ khung cảnh báo (`TELEGRAPH` với `phaseProgress` `0..1`), hiệu ứng gai/lửa (`ACTIVE`), hoặc trạng thái tắt (`DISARMED`).
  - Gọi `hazards.drainEvents()` mỗi tick để kích âm thanh cảnh báo (`TELEGRAPH_STARTED`), bật bẫy (`ACTIVATED`) và trúng đòn (`DAMAGE_APPLIED`) đúng một lần mỗi chuyển pha.

## 3. Lệnh kiểm tra

```cmd
.\gradlew.bat :core:test --tests io.github.pyralis.progression.PartDPhase5Hazard4x4Test
```
