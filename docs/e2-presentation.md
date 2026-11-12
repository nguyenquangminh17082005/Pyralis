# E2 — phòng, sprite, HUD và overlay

Ngày 12/11/2026, nhánh `codex/part-e2-presentation`, dựa trên `codex/integration-abcd` tại `c30a01f`. Phần hình/input/luồng dưới đây đã được triển khai trong ứng dụng chính. E2 vẫn mở vì API combat/AI/cooldown/Soul/reward cần các request B/C/D #2/#3/#4.

## Map và tỉ lệ

| Template | File | Kích thước thử | Bố cục |
|---|---|---|---|
| normal-l-pairs | assets/maps/normal-l-pairs.tmx | 32×20 tile | Hai cụm tường L đối diện |
| normal-four-bars | assets/maps/normal-four-bars.tmx | 32×20 tile | Bốn đoạn tường tách nhau, giữa mở |
| boss-open | assets/maps/boss-open.tmx | 36×24 tile | Không tường trong, biên ngoài kín |

19 tile gốc 32×32 được tạo bằng Java trong `BuildRoomTiles.java`: 3 nền +16 dạng nối tường. Không cắt nền từ ảnh tham khảo. Nguồn hình học là `RoomTemplates`; tool xuất TMX và ảnh bố cục ở `art/previews/rooms`. Runtime luôn đọc collision từ lớp walls TMX qua loader A, không dùng bộ collision thứ hai.

`RoomCatalog` ánh xạ 12 room ID c1_r1…c3_r4 tới template và composition C: 6/7/7 quái thường, boss chỉ 1. Source spawn ID khớp TMX. Kiểm tra primary route cho thân rộng 1,8 tile và đường từ player tới mọi enemy/portal. Hitbox player/mob 0,6 và boss1,2 giữ trong model; `WorldSpriteBank` đọc cell64/96 và origin từ JSON, dùng Nearest, neo chân độc lập với hình kiếm/mũ. Camera vẫn follow/clamp theo map.

## Runtime dùng chung

`RoomCatalog → TiledRoomLoader/RoomGeometry → RoomPlaySession → GameScreen/RoomWorldRenderer/GameplayHud`.

- RoomPlaySession tạo cùng lúc toàn bộ enemy bằng EntityFactory C, player bằng factory B; dùng Vitals/Equipment chung. Death listener chỉ báo RoomSession D; clear/failure được quyết định sau tick. PortalService D giữ pool và source/destination; mở cổng một lần.
- Đi tiếp qua cổng dùng TransitionContext D; đổi room trong chapter giữ HP/mana/stamina hiện tại. Retry dùng checkpoint D, reset khóa shop/stock/vàng và tạo scene mới, dọn target/aim/particles/listeners.
- RoomSession được sửa để death trong LOADING hoặc PORTAL_READY cũng chuyển FAILED. Player/enemy chết cùng tick không nhận clear reward/cổng.
- HUD đọc HP/mana/stamina, vàng, trang bị/bình, số quái/phòng và bossHP từ model/session thật. Soul/cooldown chưa có API nên hiển thị dấu chưa có dữ liệu.

## Input, ngắm và trạng thái màn

- Stage xử lý UI trước, tiếp theo ViewportInputGate rồi gameplay adapter. Gate chặn cả vùng HUD không có listener, modal và phần letterbox; click UI không thành target/đòn đánh.
- Click target dùng hitbox qua Targeting của B. Q bật vùng ngắm; Q/chuột phải hủy. `LegacySkillPreviewAdapter` đọc đúng hai định dạng preview hiện tại của B và xuất `SkillPreviewSnapshot` có kiểu rõ. Tầm/góc/bán kính lấy từ B; raycast A cắt đường ngắm của pháp sư và đánh dấu bị chặn. Adapter không cast, trừ mana hay gây damage.
- Esc mở Pause; mất focus cũng pause, resume hệ điều hành vẫn chờ người chơi. FixedStepClock xóa phần thời gian tích lũy khi block; pause10 giây không chạy bù.
- HP chết chặn simulation ngay. World được render vào FrameBuffer, grayscale tăng trong0,4 giây theo presentation time. Stage/UI vẽ sau compositing nên bảng Thất bại vẫn màu. Bảng có Retry/Về menu; không tự hồi sinh.
- Portal overlay đọc handle D, hiện Đi tiếp/Shop/Hủy. D unlock sau R2 từng chapter đã đúng; giao dịch/routing shop chờ E3 nên nút shop hiện chưa khả dụng. Story/Victory có view theo state D; nội dung/lưu tiến trình kết nối E4.

## Tiền bay về HUD

Có icon Soul gốc tại `assets/ui/icons/soul.png`, cùng tool tạo tile. `RewardVisualEvent` chỉ nhận sự kiện sau khi dịch vụ thưởng đã xác thực. `RewardFlights` chỉ có Stage/Skin và set chống trùng ID, không giữ campaign/wallet; animation hoàn tất không cộng tiền. Native fixture kiểm tra vàng giữ nguyên trước/sau khi phát cả vàng và Soul, cùng ID chỉ vẽ một lần.

D chưa có event thưởng vàng/Soul đã xác thực theo luật mới nên runtime chưa tự gọi hiệu ứng từ callback quái chết. Gold hiện vẫn được D gộp lúc clear phòng (8/mob +10 clear cho phòng thường); chưa có Soul hoặc boss reward mới. E3 phải thay luồng đó và nối event thật. Không dùng fixture để coi kinh tế đã hoàn thành.

## Cập nhật sau E3

E3 đã nối Soul/RewardEvent, shop, nâng menu và giao dịch checkpoint; xem [e3-economy.md](e3-economy.md). Các đoạn E2 dưới đây mô tả baseline trước E3, không phải trạng thái kinh tế mới. Combat/AI/cooldown vẫn chờ B/C.

## Phần còn chờ ở thời điểm E2

Bản E2 đã push trên `codex/part-e2-presentation`, [PR #9](https://github.com/nguyenquangminh17082005/Pyralis/pull/9) vào `codex/integration-abcd`, chưa merge. Đã yêu cầu B/C/D review và cập nhật các request #2/#3/#4; xem [bảng theo dõi](review-requests/README.md).

- **B #2:** basic attack còn null, skill/projectile còn TODO; chưa gọi cast chỉ để nhận SUCCESS giả. Cooldown và event attack thật chưa nối. Adapter preview là cầu nối tạm, cần B review/đổi sang API typed chính thức.
- **C #3:** quái/boss được spawn/render theo definitions thật, nhưng controller/EnemyAttackSink chưa tick trong runtime vì chưa thống nhất damage bridge B/C. Hiện enemy đứng idle, chưa có telegraph/phase động. Không coi đây là bản chơi combat hoàn chỉnh.
- **D #4/E3:** Soul/profile/schema2, event thưởng/loot mới và shop transactions; E4 nối truyện và lưu story/victory. Khung Story/Victory được kiểm tra bằng fixture, chưa phải luồng thắng chiến dịch thật.
- **E5:** AudioService/voice cleanup và settings. Scene mới hiện không có voice combat để phát/dọn.

## Kiểm tra và chạy thử

`core:test`: **24 test, 0 failures/errors** (15 nền E1 +9 E2). E2 kiểm tra biên/map/TMX, lối chính rộng, spawn/count, portal pool/unlock R2, giữ vitals qua room/retry, cùng-tick death priority, pause/no time debt, gate và typed preview không tiêu mana.

`tools/preview-e2.ps1`: native hidden-window smoke thành công. Test dùng save ngẫu nhiên riêng và asset distribution từ cwd khác. Có fixture damage/reward/boss transition trong tool, không có phím gian lận trong game. Kiểm tra target, click HUD không xuyên, preview hai class, pause/focus/10 giây không tick, portal/chuyển phòng, deathgrayscale/coloredUI/Retry, visual reward không đổi ví, cả3boss, story/victory view và resize1000×800/letterbox. Đã xem và chỉnh ảnh overlay về giữa, bố cục HUD và chiều rộng skillshot.

```powershell
.\tools\build-room-assets.ps1
.\gradlew.bat :core:test :lwjgl3:installDist
.\tools\preview-e2.ps1
```

Ảnh kiểm tra mới ở `build/e2-smoke/screenshots`, bản review tại `docs/screenshots/e2/`. Không sửa save người chơi mặc định. `-Dpyralis.debugHitboxes=true` bật overlay geometry để nhóm duyệt tỉ lệ; mặc định tắt.

![Phòng thường và HUD](screenshots/e2/e2-room-l.png)
![Boss và tỉ lệ](screenshots/e2/e2-boss-warden.png)
![Thất bại: world xám, UI có màu](screenshots/e2/e2-defeat.png)
