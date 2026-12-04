# Bàn giao Phần C — Phase 5 (C5.1 — 5 Bẫy Sàn 3×3 Bám Khu Vực Nhân Vật)

Phạm vi: Điều khiển chu kỳ 5 vùng bẫy 3×3 theo `simulationTime`, thời gian báo trước ngắn tạo áp lực né tránh, thời điểm xuất hiện ngẫu nhiên (có tỷ lệ đồng thời hoặc lệch pha) và tự chọn vùng 3×3 hợp lệ quanh hướng chuyển động của nhân vật.

## 1. Thông số chu kỳ

| Thông số | Chương 2 (`c2_r2`, mặc định) | Chương 3 (nếu mở rộng) | Ghi chú |
|---|---:|---:|---|
| Số lượng & kích thước | `5` vùng `3×3` tile (`96×96` px) | `5` vùng `3×3` tile | Tự mở rộng và chuẩn hóa từ `HazardZone` trên map |
| `WAITING` (chờ cơ sở) | `1.10s` (`0.45×–1.45×`) | `0.90s` (`0.45×–1.45×`) | Ngẫu nhiên theo seed + `35%` tỷ lệ trùng nhịp (tối đa `3` bẫy đồng thời) |
| `WARNING` (báo trước) | `0.55s` | `0.50s` | Ép di chuyển liên tục hoặc dùng Dash |
| `ACTIVE` (tác động) | `0.40s` | `0.40s` | Tối đa 1 hit/mục tiêu/lượt qua `attackId` riêng của từng bẫy |
| `RECOVERING` (nghỉ) | `3.00s` | `2.50s` | Tạo khoảng thở rõ giữa các đợt bẫy |
| Sát thương (`MAGICAL`) | `14` raw | `16` raw | Nguồn `ENVIRONMENTAL_SOURCE_ID = -500L` |

## 2. Cơ chế định vị quanh khu vực di chuyển của nhân vật

- Khi bẫy chuyển `WAITING -> WARNING`, `HazardCycleController` lấy điểm đón đầu cách vị trí nhân vật `+1.6` tile theo hướng chạy hiện tại.
- Bẫy đầu tiên ưu tiên vòng gần (`0.0–2.2` tile); các bẫy đang bật cùng thời điểm ưu tiên vòng vây (`1.4–4.8` tile) và tránh chồng lên bẫy đang cảnh báo/nổ.
- Mọi vùng 3×3 đều kiểm tra `!collision.isBlocked(bounds)` để không đè tường; `HazardRenderer` ẩn pha `WAITING`.
- Phòng Boss (`RoomType.BOSS`) bị chặn kích hoạt; Pause/Shop/Truyện đóng băng chu kỳ; Clear/Death/Close đóng sạch toàn bộ 5 bẫy.