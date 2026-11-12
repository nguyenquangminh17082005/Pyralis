# Bộ hình boss — bản 1

Ba boss theo hướng thiết kế người dùng đề xuất: kỵ sĩ bộ xương, lich đội miện và dạng linh hồn. Ảnh nguồn tạo bằng image_gen tích hợp, tham khảo phong cách quái hiện có rồi căn khung và giảm bảng màu để dùng trong game.

| Boss | Asset ID | Nhận diện |
|---|---|---|
| Vệ Binh Cổng Tro | `ash-gate-warden` | Skeleton Knight: sọ ngà/mắt than hồng, giáp tro nặng, áo choàng cháy đỏ sẫm, đại kiếm mẻ |
| Tư Tế Giam Hồn | `soulbound-hierophant` | Lich King: sọ ngà, vương miện xương/đồng cũ, áo lễ đen tím, cầu hồn magenta trên trượng |
| Ý Thức Vua Cũ | `old-king-spirit` | Linh hồn xanh ngọc nhạt, vương miện vỡ, tay và đuôi linh hồn, hạt lửa cam trong ngực |

Thiết kế lich dùng hình vị vua pháp sư bất tử nguyên bản cho Pyralis. Bộ hình giữ bộ chiêu, HP, phòng thủ và quy tắc một boss/phòng của SPEC. Dạng linh hồn là hình ảnh: collision, loại sát thương và điều kiện trúng đòn vẫn lấy từ boss definition.

## File bàn giao

- PNG: `assets/textures/bosses/{id}.png`.
- JSON: `assets/data/animations/bosses/{id}.json`.
- Đủ 36 pose và điểm neo: `art/previews/bosses-frames.png`.
- Bản xem di chuyển và từng nhóm chiêu: `art/previews/bosses-animation.gif`.
- Ảnh nguồn nguyên vẹn, prompt và ảnh tham khảo được ghi tại `art/source/bosses/`.

Mỗi sheet **384×288 RGBA**, **4 cột × 3 hàng**, ô **96×96**. Frame đọc theo hàng từ góc trên trái. Dùng Nearest, hướng gốc phải, lật ngang cho trái; tối đa 16 màu/loại, alpha 0/255 và RGB trong suốt bằng 0.

Thân boss khoảng 63–64 pixel, so với người chơi/quái thường khoảng 38–40 pixel. Giữ một tỉ lệ thu nhỏ xuyên suốt từng boss. Khung rộng hơn dành chỗ cho giáp, vương miện, trượng và tư thế lao; trang trí không làm tăng hitbox.

## Điểm neo

Điểm neo ground chung **(48,90)** tính từ trên trái, tương đương origin **(48,6)** tính từ dưới trái của libGDX.

- Vệ Binh và Tư Tế: đáy boots nằm ở y=90. Tư thế lao của Vệ Binh căn theo thân để chân phía sau không kéo điểm neo lệch về trái.
- Vua Cũ: ground vẫn ở (48,90), hạt lửa trong ngực căn gần **(48,54)**, đuôi nằm phía trên y=84. Nhờ đó đuôi đổi hình và thân lao vẫn bám cùng điểm neo world. Các field chest/tail trong `alignment` chỉ dùng khi `mode=chest-core`; boss còn lại dùng mode feet.
- Với tỉ lệ khởi điểm 32 pixel/world unit, toàn ô 96 tương ứng 3×3 world unit. Hitbox boss giữ theo definition (SPEC gợi ý 1,2×1,2 tile), tách khỏi sprite.

## Frame và nhóm chiêu

| Nhóm | Frame | Vai trò |
|---|---|---|
| Move / hover | 0,1,2,3 | 0,16 giây/frame, lặp; idle dùng frame 0 |
| Primary | 4,5 → 6 → 7 | Hai tư thế báo đòn → ra đòn → hồi thế |
| Secondary | 8,9 → 10 → 11 | Hai tư thế báo đòn → ra đòn → hồi thế |

| Boss | Primary | Secondary |
|---|---|---|
| Vệ Binh | Chém quạt 90° | Lao thẳng |
| Tư Tế | Quạt 3 viên | Vòng 8 viên |
| Vua Cũ | Dùng chung động tác cho quạt 5 viên và vòng 8 viên | Lao linh hồn |

`patternBindings` trong JSON ánh xạ pattern sang nhóm hình. Tư thế chung cho quạt/vòng của Vua Cũ chỉ dùng lại phần hình; C vẫn tạo đúng số lượng và hướng đạn của pattern đang chạy.

## Đồng bộ BossController

BossController điều khiển lịch tuần tự báo đòn → thực hiện → nghỉ và là nguồn thời gian chính:

| Phase | Báo đòn | Hồi sau chiêu |
|---|---|---|
| Phase 1 | 0,70 giây | 0,90 giây |
| HP ≤50%, chuyển phase một lần | 0,55 giây | 0,70 giây |

1. Trong TELEGRAPH, dùng pose đầu khi tiến trình dưới 50%, pose sau khi từ 50% trở lên. Hướng/vị trí được khóa cuối báo đòn theo SPEC.
2. Khi AI thực hiện chém/phóng phép, phát hit hoặc projectile theo combat definition và dùng pose 6 hoặc 10. Animation không thêm wind-up và không tự gây damage.
3. Với chém/cast, pose ra đòn rồi hồi thế có thể đổi sau khoảng 0,10 giây. Phần hình này chạy trong thời gian nghỉ đã có, không cộng thêm thời gian nghỉ.
4. Với lao, giữ pose 10 trong suốt phần lao: tối đa 0,40 giây và dừng sớm nếu chạm tường. Hết lao chuyển pose 11 trong RECOVER; không lặp pose để gây nhiều hit.
5. Phase 2 dùng chung sheet, rút timing theo tiến trình AI. C/E có thể cho mắt/ngực/vương miện nháy nhẹ khi chuyển phase để báo hiệu mà không cần thêm bộ pose.

Đạn boss vẫn theo SPEC: tốc 5 tile/giây, tầm 10 tile, quạt cách 15°, vòng chia đều 360°, không xuyên tường. Phần trượng/bàn tay trên sprite không chứa đạn bay; projectile là object riêng. Phòng boss giữ đúng một enemy có HP là boss.

Nhận sát thương/chết có thể dùng nhấp nháy và fade bằng renderer; chưa cần sheet riêng. Pause/shop/truyện đóng băng animation chiến đấu theo game state.

## Preview và tích hợp

GIF dùng ba cột: phía trên là move/hover và đổi hướng; phía dưới lần lượt là hai nhóm chiêu với timing phase 1. Đây là các clip minh họa pose, không phải bản kiểm thử combat; độ dịch chuyển nhỏ trong clip lao không thay thế tầm lao 5 tile của game.

C nối các asset ID vào boss definitions/renderer và state machine. B/C giữ projectile, vùng chém, sát thương và collision trong combat. E dùng chung các texture/metadata khi ghép asset và HUD boss. Bộ này chuẩn bị hình; prototype A chưa tự spawn ba boss hoặc chạy các pattern trên.

## Tạo lại và kiểm tra

Từ gốc repo, cần JDK 21+:

```powershell
.\tools\build-boss-sprites.ps1
.\tools\build-boss-sprites.ps1 -CheckOnly
```

Tool giữ nguyên ảnh nguồn, cắt đúng 12 ô, loại thành phần rời lọt từ ô cạnh bên, giảm bảng màu và thu nhỏ Nearest. Các kiểm tra gồm kích thước, frame không rỗng, alpha, khoảng trống mép, baseline boots và tâm hạt lửa linh hồn. Khi thay nguồn phải xem lại contact sheet/GIF và hiệu chỉnh neo nếu cần.

Nguồn/prompt: `art/source/bosses/prompts.json`; credits: `docs/credits.md`.
