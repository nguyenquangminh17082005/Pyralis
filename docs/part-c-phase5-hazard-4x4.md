# Bàn giao Phần C — Phase 5 (C5.1 — Chu kỳ Bẫy Sàn 4×4)

Phạm vi: Xây dựng máy trạng thái chu kỳ nguy hiểm cho bẫy 4×4 thuần theo `simulationTime` (không phát đòn mỗi frame, không phụ thuộc animation), tương thích trực tiếp với `HazardZone` và phòng thử mẫu `c2_r2` của A (`A5.1`).

## 1. Kiến trúc & danh sách file C5.1

- `core/src/main/java/io/github/pyralis/controller/HazardCycleConfig.java`: cấu hình thời lượng 4 pha và sát thương đề xuất cho C2/C3.
- `core/src/main/java/io/github/pyralis/controller/HazardStateView.java`: snapshot bất biến (`WAITING`, `WARNING`, `ACTIVE`, `RECOVERING`, `CLOSED`) chứa tọa độ `HazardZone`, `cycleNumber`, `attackId`, `remainingSeconds`, `phaseDurationSeconds`, `progress`, `facingDegrees` và `activationKey()`.
- `core/src/main/java/io/github/pyralis/controller/HazardTriggerSink.java`: callback chỉ bắn **đúng 1 lần khi đổi pha** (`onWarningStarted`, `onActiveStarted`, `onActiveEnded`).
- `core/src/main/java/io/github/pyralis/controller/HazardCycleController.java`: bộ chạy chu kỳ theo `simulationTime`, chặn kích hoạt ở phòng Boss, lệch pha bằng seed cố định nếu phòng có nhiều bẫy, hỗ trợ `setPaused`, `deactivateOnRoomClear`, `close`, `reset`.
- `core/src/test/java/io/github/pyralis/controller/PartCPhase5HazardCycleTest.java`: 5 bài test kiểm chứng chu kỳ, độ công bằng né đi bộ, pause/clear/retry, chặn phòng Boss, lệch pha seed và nạp trực tiếp vùng 4×4 từ `assets/maps/normal-four-bars.tmx`.

## 2. Thông số chu kỳ & sát thương đề xuất

| Thông số | Phòng mẫu C2 (`c2_r2`, mặc định) | Mở rộng C3 (nếu duyệt) | Ghi chú cân bằng |
|---|---:|---:|---|
| `WAITING` (chờ) | `1.80s` (108 tick) | `1.50s` (90 tick) | Vào phòng không nổ ngay |
| `WARNING` (báo trước) | `0.90s` (54 tick) | `0.80s` (48 tick) | Đi bộ từ tâm 4×4 ra mép `2.0` tile ở tốc `3.25` mất `0.62s` → vẫn kịp né không bắt buộc Dash |
| `ACTIVE` (tác động) | `0.45s` (27 tick) | `0.45s` (27 tick) | Cửa sổ ngắn, tối đa 1 hit/mục tiêu/lượt `ACTIVE` |
| `RECOVERING` (nghỉ) | `1.15s` (69 tick) | `1.05s` (63 tick) | Tổng chu kỳ `4.30s` (C2) / `3.80s` (C3) |
| Sát thương đề xuất cho B5.1 | `14` raw (`MAGICAL`) | `16` raw (`MAGICAL`) | Chờ B5.1 & nhóm duyệt khi nối combat chung |

## 3. Hợp đồng bàn giao cho A, B, D, E

- **A (`A5.1` & ghép phòng):** Khởi tạo bằng `HazardCycleController.forRoom(definition, activeHazards(), seed)` ngay trong `RoomPlaySession` hoặc `RoomCombatRuntime`; gọi `update(combatDelta, simulationTime, sink)` chỉ khi phòng ở trạng thái `ACTIVE` và `!gameplayBlocked`.
- **B (`B5.1`):**
    - Trong thời gian `view.isActive()`, kiểm tra giao giữa hitbox mục tiêu và `view.zone().bounds()`.
    - Dùng `DamageEvent.fixed(HazardCycleController.ENVIRONMENTAL_SOURCE_ID, targetId, view.attackId(), view.rawDamage(), 0f, 1f, view.damageType(), simulationTime)`: `CombatSystem` tự đảm bảo mỗi cặp `(attackId, targetId)` trúng tối đa 1 lần trong cả lượt `ACTIVE` và chịu `PlayerSurvival` iframe.
    - `ENVIRONMENTAL_SOURCE_ID = -500L` tách biệt hoàn toàn với mob/boss, không gây nhầm boss và không phát `onEnemyDied`.
- **D (`D5.1`):**
    - Bẫy không phá được nên không thêm vào danh sách `enemies`, không tính vào số quái cần hạ và không sinh vàng/Soul.
    - Gọi `setPaused(true/false)` khi Pause/Shop/Truyện, gọi `deactivateOnRoomClear()` ngay khi phòng chuyển sang `PORTAL_READY`, và gọi `close()` / tạo lại sạch khi Retry/đổi phòng.
- **E (`E5.1`):**
    - Đọc `controller.views()` để vẽ vùng cảnh báo (theo `zone.bounds()` và `progress`) khi `isWarning()`, vẽ hiệu ứng tác động khi `isActive()`, ẩn/tắt khi `isClosed()`.
    - Phát âm thanh cảnh báo đúng 1 lần trong `HazardTriggerSink.onWarningStarted` (hoặc chống trùng bằng `view.activationKey()`), không phát mỗi frame.