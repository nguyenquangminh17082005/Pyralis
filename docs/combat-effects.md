# Hiệu ứng chiến đấu — bản 1

Bộ hình được tạo bằng công cụ image_gen tích hợp, sau đó căn khung, thu nhỏ Nearest và đưa về bảng 3–5 màu. Ảnh nguồn và prompt đầy đủ giữ tại `art/source/effects/`; PNG chạy game nằm trong `assets/textures/effects/`.

## Danh sách và animation đã chốt

Tất cả sheet là **một hàng**, frame đánh số trái sang phải từ 0. PNG RGBA nền trong suốt, alpha 0/255, pixel trong suốt có RGB bằng 0. Dùng `Nearest` khi phóng to. File cấu hình là `assets/data/animations/combat-effects.json`.

| ID / tên file PNG | Ô / số khung | Thời gian/khung | Cách phát | Điểm neo từ trên trái |
|---|---|---|---|---|
| `slash-basic` — chém thường | 32×32 / 3 | 0,04 giây | Một lượt 0,12 giây | (4,16) |
| `ash-cleave` — Trảm Tro | 64×64 / 4 | 0,05 giây | Một lượt 0,20 giây | (8,32) |
| `mage-bolt` — đạn thường pháp sư | 16×16 / 2 | 0,08 giây | Lặp khi còn bay | (11,8) |
| `primordial-flame` — Mũi Lửa Khởi Nguyên | 32×32 / 3 | 0,06 giây | Lặp khi còn bay | (24,16) |
| `hit-flash` — trúng đòn dùng chung | 16×16 / 3 | 0,04 giây | Một lượt 0,12 giây | (8,8) |

Vệt chém thường trắng ngà/xám; Trảm Tro vàng/cam và tro xám. Đạn thường là cầu cyan nhỏ; skill là mũi lửa xanh thuôn dài, lõi trắng. Hiệu ứng trúng đòn dùng trắng/xám để B/E tint cyan cho phép và tăng nhẹ tỉ lệ cho skill.

## Điểm neo, hướng và tỉ lệ

- Ảnh gốc hướng sang phải (+X). Renderer xoay theo hướng đòn/vector vận tốc quanh điểm neo, không tạo lại texture mỗi lần đổi hướng.
- `originBottomLeftPixels` trong JSON đã đổi sang tọa độ dưới trái để dùng với libGDX. Không đặt origin ở giữa toàn ô đối với hai loại đạn: đầu đạn phải trùng tọa độ projectile, còn đuôi là phần trang trí phía sau.
- Vệt chém thường đặt gần phần trước của kiếm; chỉ phản ánh đòn vào target đã chọn. Trảm Tro đặt neo tại đúng tâm tính vùng skill của CombatSystem, hình đã cắt theo quạt 90°.
- Trảm Tro có bán kính hình tham chiếu khoảng 36 pixel. Để mép cung sáng khớp bán kính 2,2 tile, dùng khoảng `2.2 / 36` world unit/pixel. Toàn ô 64 tương ứng khoảng 3,91 world unit; tro rời có thể nằm gần mép cung.
- Đạn thường có bán kính hình tham chiếu 3 pixel; skill khoảng 6 pixel. Có thể bắt đầu với tỉ lệ `0.10 / 3` và `0.18 / 6` world unit/pixel. Hitbox và tầm bay lấy từ combat definition, không đo lại từ texture.
- `referenceRadiusPixels` mô tả hình để căn tỉ lệ, không phải dữ liệu gây sát thương.

## Khi nào phát hiệu ứng

| Sự kiện | Hiệu ứng |
|---|---|
| Đấu sĩ thực hiện phần chém sau wind-up 0,10 giây | Phát `slash-basic`; hụt vẫn có vệt vung, chỉ hit hợp lệ mới có flash |
| Xác nhận Trảm Tro hợp lệ | Phát `ash-cleave` ngay, chạy đúng một lượt |
| Pháp sư bắn thường sau wind-up 0,12 giây | Tạo projectile dùng `mage-bolt`, reset animation về 0 |
| Xác nhận Mũi Lửa hợp lệ | Tạo projectile dùng `primordial-flame` ngay; animation nhân vật chạy đồng thời |
| Hit hợp lệ | Phát `hit-flash` tại điểm va chạm; phép tint cyan |
| Đạn va tường | Thu hồi đạn, có thể phát flash tại điểm chạm; không gây damage lên địch |

VFX không gọi gây sát thương. CombatSystem quyết định hit, sát thương, cooldown và điều kiện hợp lệ. Một animation nhiều frame không tạo nhiều hit. Đạn dừng khi gặp địch đầu tiên/tường hoặc hết tầm, rồi trả vào pool; không đợi animation loop kết thúc. Giữ cơ chế Trảm Tro vật lý và Mũi Lửa phép theo SPEC; bộ hình không thêm cháy kéo dài, stun, knockback hay nổ diện rộng.

One-shot bị gỡ khi hết thời lượng; pause/shop/truyện đóng băng thời gian VFX chiến đấu. Trảm Tro có thể còn tan tro sau khi phòng clear; B có thể cho phần tàn này hoàn tất bằng đồng hồ trình bày, nhưng không phát lại hit hoặc cập nhật projectile chiến đấu. Tải sheet một lần và vẽ bằng SpriteBatch chung.

## Vùng ngắm

Cấu hình màu/hình gợi ý trong `aimPreview` của JSON. A/B vẽ vùng này trực tiếp theo dữ liệu combat để tầm hiển thị theo đúng chiêu:

- Trảm Tro: quạt 90°, bán kính 2,2 tile; màu vàng `#FFD15A`, nền mờ khoảng 18%; phần bị tường che được đánh dấu/cắt theo kiểm tra đường nhìn.
- Mũi Lửa: tia cyan `#6BF3F7`, tối đa 9 tile, thể hiện bán kính đạn 0,18 tile; dừng ở tường đầu tiên. Dấu chặn trên tường vẫn cho phép bắn vào tường và tiêu mana theo SPEC.
- Thiếu mana hoặc cooldown: vùng ngắm màu xám `#777777` và hiển thị lý do. Xác nhận hợp lệ bắn ngay, không thêm thời gian nạp chiêu.

## Bản xem thử và bàn giao

- `art/previews/combat-effects-frames.png`: toàn bộ frame, ô ảnh và dấu điểm neo xanh.
- `art/previews/combat-effects-animation.gif`: ghép nhân vật, hiệu ứng và điểm trúng minh họa. GIF là bản xem trước; tốc độ/khung cảnh demo không dùng làm dữ liệu combat và chuyển động được lấy mẫu mỗi 20 ms.
- PNG và JSON sẵn sàng cho B nối renderer/projectile; E có thể dùng cùng hình cho icon hoặc ghép UI. Prototype hiện tại chưa nối các hiệu ứng vào combat.
- File đạn tĩnh `mage-projectile.png` ở gói nhân vật trước vẫn giữ làm tham khảo. Bộ animation mới dùng `mage-bolt.png` và `primordial-flame.png`.

Tạo lại từ gốc repo, cần JDK 21+ và không cần thư viện ngoài JDK:

```powershell
.\tools\build-combat-effects.ps1
.\tools\build-combat-effects.ps1 -CheckOnly
```

Tool kiểm tra kích thước, số frame, alpha, mép ô, số màu và độ ổn định tâm sáng của đầu đạn. Xem nguồn/prompt tại `art/source/effects/prompts.json` và thông tin asset tại `docs/credits.md`.
