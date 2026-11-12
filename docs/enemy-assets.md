# Bộ hình quái thường — bản 1

Ba loại quái được thiết kế cùng tỉ lệ chibi/pixel với hai nhân vật người chơi, khác rõ về silhouette, vũ khí và bảng màu. Hình nguồn tạo bằng image_gen tích hợp theo yêu cầu thiết kế trong chat, rồi được căn khung và đưa về 12 màu/loại để dùng trong game.

| Quái | Asset ID / tên PNG | Nhận diện |
|---|---|---|
| Lính Tro | `ash-soldier` | Giáp và mũ sắt xám, vết gỉ, mặt tối với mắt than hồng; kiếm ngắn mẻ |
| Cung Thủ Tàn | `cinder-archer` | Mũ trùm xanh rêu, áo da nâu, mắt vàng, cung gỗ và bao tên |
| Tu Sĩ Lạc Hồn | `lost-priest` | Mũ/áo đỏ rượu viền tro, mặt nạ ngà, trượng có hạt than đỏ cam |

Đây là các ID asset trình bày. C ánh xạ chúng vào enemy definitions của nhóm; bộ hình không thay đổi stats, tầm đánh, AI, số lượng spawn hay hệ số chapter trong SPEC.

## File bàn giao

- `assets/textures/enemies/{id}.png`: 3 spritesheet runtime.
- `assets/data/animations/enemies/{id}.json`: frame, điểm neo, timing tham khảo và trạng thái.
- `art/previews/enemies-frames.png`: xem đủ 24 khung, ô và điểm neo.
- `art/previews/enemies-animation.gif`: đi sang phải/trái, báo đòn, ra đòn và hồi thế; GIF chỉ để xem.
- `art/source/enemies/`: ảnh nguồn nguyên vẹn và `prompts.json`.

## Quy ước hình ảnh

Mỗi sheet **256×128 RGBA**, **4 cột × 2 hàng**, mỗi ô **64×64**, không padding giữa ô. Frame đánh số theo hàng từ góc trên trái. Nền trong suốt có RGB bằng 0 và alpha chỉ 0/255. Mỗi loại dùng tối đa 12 màu.

Điểm neo chân là **(32,60)** tính từ trên trái, tương ứng origin **(32,4)** tính từ dưới trái của libGDX. Thân cao khoảng 37–40 pixel, vừa cùng tỉ lệ với người chơi. Mỗi quái dùng một tỉ lệ thu nhỏ xuyên suốt các pose. Kiếm/cung/trượng đều nằm gọn trong từng ô.

Hướng gốc sang phải; hướng trái lật ngang quanh tâm ô. Di chuyển theo nhiều hướng trong world vẫn dùng hai hướng hình này. Bật lọc `Nearest` khi phóng to, giữ hitbox tách khỏi phần hình. Lấy frame 0 cho ảnh đứng/ảnh minh họa trong UI.

## Frame và trạng thái

| Trạng thái | Frame | Cách phát |
|---|---|---|
| `idle` | 0 | Giữ khung đứng |
| `walk` | 0,1,2,3 | 0,14 giây/frame, lặp |
| `telegraph` | 4,5 | Hai tư thế chuẩn bị, chiếm hai nửa thời gian báo đòn của AI |
| `attack` | 6,7 | Frame 6 là chém/nhả dây cung/phóng phép; frame 7 là hồi thế; tham khảo 0,10 giây/frame |
| `recover` | 7 | Giữ tư thế hồi cho tới khi AI cho hành động tiếp |

| Quái | Báo đòn theo SPEC | Thời gian/pose báo đòn tham khảo | Hồi sau đòn theo SPEC |
|---|---|---|---|
| Lính Tro | 0,40 giây | 0,20 giây | 0,70 giây |
| Cung Thủ Tàn | 0,55 giây | 0,275 giây | 0,90 giây |
| Tu Sĩ Lạc Hồn | 0,65 giây | 0,325 giây | 1,00 giây |

**MobController là nguồn thời gian chính.** Trong TELEGRAPH, chọn pose 4 nếu tiến trình báo đòn dưới 50%, còn lại chọn pose 5. Khi AI chuyển sang ATTACK, hit/phát đạn diễn ra theo sự kiện AI và hiển thị pose 6. Sau khoảng 0,10 giây, dùng pose 7 trong phần RECOVER còn lại. Hai frame action nằm trong thời gian hồi sau đòn; không cộng thêm 0,20 giây animation vào khoảng hồi của SPEC.

Không áp dụng thêm wind-up 0,10/0,12 giây của người chơi cho quái. Các giá trị trong `referenceAiTiming` và thời lượng animation mô tả hình tham khảo; nếu C cân bằng enemy definition thì renderer theo tiến trình/timer AI mới, không mở thêm timer báo đòn độc lập.

Ảnh cung thủ có tên trên dây lúc chuẩn bị và không có tên bay ở frame nhả dây. Tu sĩ chỉ giữ viên than trên đầu trượng; đạn phép bay là projectile độc lập do C/B quản lý. Lính Tro không có vệt sát thương vẽ sẵn trên sheet. Animation không tự gây damage và không được bắn/chém lại vì giữ một pose nhiều frame.

Chưa cần sheet riêng cho hit/chết: có thể dùng nhấp nháy khi trúng đòn và ẩn/fade khi chết theo renderer. Pause/shop/truyện dừng đồng hồ animation chiến đấu theo game state.

## Tích hợp C/E

1. C nối asset ID với entity factory/renderer và chọn pose từ trạng thái AI. Dọn target/controller theo vòng đời entity hiện có.
2. B/C giữ hitbox quái thường theo definition (SPEC gợi ý 0,6×0,6 tile); kích thước texture và vũ khí trang trí không mở rộng hitbox.
3. E tải và dùng chung texture qua cơ chế quản lý asset của nhóm; frame 0 có thể dùng trong màn hướng dẫn/nhật ký nếu cần.

Các file đã sẵn sàng cho renderer; bản prototype A chưa tự tạo ba quái hoặc nối các animation này vào AI.

## Tạo lại

Từ gốc repo, dùng JDK 21 trở lên, không cần thư viện ngoài JDK:

```powershell
.\tools\build-enemy-sprites.ps1
.\tools\build-enemy-sprites.ps1 -CheckOnly
```

Tool giữ nguyên ảnh nguồn, loại các đốm rời quá nhỏ, dùng Nearest và căn chân theo vùng boots của từng pose. Kiểm tra đủ 8 ô không rỗng, kích thước, palette, alpha, khoảng trống ở mép và cùng đường chân y=60. Khi thay ảnh nguồn cần xem lại contact sheet và GIF.

Nguồn hình và ghi nhận công cụ tạo ảnh nằm trong `docs/credits.md`. Prompt đầy đủ ở `art/source/enemies/prompts.json`.
