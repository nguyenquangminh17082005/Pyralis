# Bàn giao sprite nhân vật — phiên bản 1

Hai nhân vật dùng thiết kế người dùng đã cung cấp: đấu sĩ tóc vàng cầm kiếm và pháp sư mũ trùm tím, trượng ngọc xanh. Đây là các pose gốc được cắt, thu nhỏ theo Nearest và căn lại; không bổ sung pose mới.

## File đưa vào game

| File tính từ `assets/` | Nội dung |
|---|---|
| `textures/characters/fighter.png` | Đấu sĩ, sheet 256×128 RGBA |
| `textures/characters/mage.png` | Pháp sư, sheet 256×128 RGBA |
| `data/animations/fighter.json` | Vị trí frame, điểm neo và thời lượng của đấu sĩ |
| `data/animations/mage.json` | Vị trí frame, điểm neo và thời lượng của pháp sư |
| `textures/effects/mage-projectile.png` | Đạn phép 32×32, tách từ hiệu ứng trên ảnh mẫu; neo giữa (16,16) |

Ảnh nguồn giữ tại `art/source/`. Bản xem từng khung là `art/previews/characters-frames.png`; bản chuyển động là `art/previews/characters-animation.gif`. GIF chỉ để xem, game tải PNG.

## Quy ước chung đã chốt

- Mỗi ô **64×64 pixel**, sheet **4 cột × 2 hàng**, không padding giữa ô.
- Đánh số từ trái sang phải, trên xuống dưới: hàng đầu `0,1,2,3`; hàng sau `4,5,6,7`.
- Nền trong suốt; alpha chỉ 0 hoặc 255. Pixel trong suốt có RGB bằng 0 để loại viền màu nền.
- Điểm neo chân **(32,60)** tính từ góc trên trái. Trong hệ tọa độ góc dưới trái của libGDX, origin tương ứng **(32,4)**.
- Tất cả pose được căn đáy bàn chân tại đường y=60. Giữ khoảng trống quanh sprite để kiếm và trượng không chạm ô bên cạnh.
- Một tỉ lệ thu nhỏ cố định cho toàn bộ pose của mỗi nhân vật. Thân nhân vật cao khoảng 38–40 pixel, không tính khoảng trống của ô.
- Hướng gốc sang phải. Hướng trái dùng lật ngang quanh tâm ô; di chuyển 8 hướng vẫn dùng hai hướng hình trái/phải này.
- Dùng lọc **Nearest** khi phóng to. Sprite và hitbox có kích thước độc lập.

## Animation

| Trạng thái | Frame | Thời gian/frame | Tổng thời gian | Lặp |
|---|---|---|---|---|
| Idle, cả hai | `0` | 0,12 giây | Khung đứng giữ nguyên | Có |
| Walk, cả hai | `0,1,2,3` | 0,12 giây | 0,48 giây | Có |
| Attack, đấu sĩ | `4,5,6,7` | 0,05 giây | 0,20 giây | Không |
| Attack/cast, pháp sư | `4,5,6,7` | 0,06 giây | 0,24 giây | Không |
| Skill | Dùng lại 4 frame attack của nhân vật tương ứng | Như attack | Như attack | Không |

Khi bắt đầu hành động mới, reset đồng hồ animation về 0. Khi action kết thúc, chọn lại walk nếu đang di chuyển, hoặc idle nếu đứng yên. `NORMAL` dùng cho action; `LOOP` dùng cho walk. Không lấy số lần lặp animation để tạo thêm đòn.

Thời điểm gây sát thương do **CombatSystem** quyết định: đánh thường đấu sĩ có wind-up 0,10 giây, pháp sư 0,12 giây; skill theo SPEC thực thi ngay khi xác nhận hợp lệ. Animation chỉ minh họa, không trì hoãn skill hoặc tự phát lại hit. Lướt hủy wind-up theo SPEC. Khi action hoàn tất trước cooldown, tiếp tục hiển thị walk/idle và vẫn chờ cooldown của combat.

Lướt dùng pose hiện tại/idle; nhận sát thương nhấp nháy bằng renderer. Chưa cần sheet riêng cho lướt, hit hay chết. Có thể ẩn/fade khi chết trong bản đầu.

Đạn xanh và các hạt rời trên hai pose cuối của pháp sư đã được tách khỏi thân, giữ đầu ngọc trên trượng. Ảnh tĩnh `mage-projectile.png` được giữ làm tham khảo. Bộ hiệu ứng mới dùng `mage-bolt.png` cho đạn thường và `primordial-flame.png` cho skill; chi tiết tại `docs/combat-effects.md`. Projectile bay độc lập trong world, hitbox lấy từ combat definition.

## Tích hợp cho B/E

1. B đọc sheet thành lưới 64×64, chọn frame theo bảng; renderer đặt origin đúng điểm neo chân. Hai file JSON là hợp đồng dữ liệu, chưa có loader trong bản prototype A.
2. B giữ timer animation tách khỏi timer cooldown và chọn trạng thái từ hành vi thực tế. Pause/shop/truyện dừng animation nhân vật cùng gameplay.
3. E dùng frame 0 để làm ảnh chọn nhân vật; crop theo ô có sẵn và dùng Nearest. E có thể tải các texture chung bằng AssetManager theo quy ước của nhóm.
4. Khi vẽ ở tỉ lệ 32 pixel/world unit, toàn ô 64 pixel tương ứng 2×2 world unit; vị trí hiển thị neo theo chân và không thay đổi hitbox 0,6×0,6 tile.

E2 đã nối WorldSpriteBank vào GameScreen: đọc JSON/cell/origin và dùng Nearest, animation idle/walk theo simulation time. Combat animation/state B/C còn chờ API; GIF vẫn chỉ là bản xem độc lập. Xem `e2-presentation.md`.

## Tạo lại và kiểm tra

Từ thư mục gốc repo, cần Java 21 trở lên, không cần thư viện xử lý ảnh bổ sung:

```powershell
java tools/NormalizeCharacterSprites.java
java tools/NormalizeCharacterSprites.java --check
```

Tool giữ ảnh nguồn, tạo lại PNG/JSON/preview và kiểm tra từng ô: kích thước 64×64, alpha 0/255, RGB ở vùng trong suốt bằng 0, không chạm mép ô, bàn chân kết thúc ở y=60. Các điểm neo nguồn được hiệu chỉnh riêng cho tám pose; khi thay ảnh nguồn cần chỉnh cấu hình này rồi xem lại preview.

Nguồn và thông tin credits: xem `docs/credits.md`.
