# Phần E — các phase triển khai còn lại

Kế hoạch bản 2 ngày12/11/2026, theo SPEC v1.0 mục9, 10, 11, 16–18, backlog B09/B10/B13 và các quyết định người dùng đã chốt. E1 đang triển khai trên `codex/integration-abcd` trong Gradle repository hiện có, module `core`; theo dõi review tại `review-requests/README.md`. Cơ chế/nhánh/API chi tiết tại [integration-decisions.md](integration-decisions.md).

## Điểm xuất phát

- [x] Có spritesheet người chơi, quái, boss và hiệu ứng kèm hướng dẫn để B/C nối renderer.
- [x] Có Skin/atlas, 21 icon, HUD/shop mẫu và dữ liệu item bốn bậc.
- [x] Có font nội dung Noto Sans và font tiêu đề Pyralis Ember.
- [x] Có 20 SFX, manifest, bản nghe thử và soundboard.
- [x] Đã chốt: loot chỉ vàng/Soul tự cộng; nâng4 mục ×3 bậc chỉ menu chính, riêng/class, ví chung; shop8 món/class; hai layout/hitbox và màn chết xám0,4 giây.
- [x] Đưa source B/C/D vào nhánh local từ A, thống nhất model entity/package và làm `:core:compileJava`, `:lwjgl3:compileJava` thành công; API chiến đấu/lưu mới vẫn còn việc E1.2/E3.
- [x] Có menu chính, chọn class, bảng chỉ số/kỹ năng/nâng read-only và New/Continue dùng CampaignSession/SaveRepository của D.
- [ ] Hoàn tất hợp đồng combat/progression và nối campaign room ID vào map thật; E1 chưa đóng.
- [ ] Tạo các asset/UI mới: tile/map hai template, icon/hiệu ứng Soul, bảng nâng cấp, overlay chết xám world.
- [ ] Nối các bộ trên vào luồng game, dữ liệu và dịch vụ thật.

`tools/PyralisUiDemo.java`/`TitleAudioPreview.java` là ví dụ; ví190/timer/giao dịch demo không phải chiến dịch. E2 nối GameScreen vào RoomCatalog/3TMX/sprite/HUD thật; API combat/AI và schema/reward mới vẫn chờ B/C/D. `items.json`/UiItemCatalog đã cập nhật loot/upgrades ở E3; ZIP cũ là snapshot lịch sử, không dùng ghi đè runtime.

## Tổng quan thứ tự

| Phase | Đầu ra dùng được | Phụ thuộc ngoài E | Nghiệm thu chính |
|---|---|---|---|
| E1 | Hợp đồng và bản tích hợp B/C/D trên nền A; menu, chọn class, khung bảng nâng | B/C/D: model/API chung; A: Gradle/input/asset | Build chung, một model entity, menu đi vào phiên chơi đúng; chưa cần mua nâng ở phase này |
| E2 | Tile/tường và2 layout cùng A/C; hitbox/scale B; HUD/Soul/cổng/pause/màn chết xám | B: stats/skill; C: map/AI/boss; D: room/transition | Phòng liên thông, hình/hitbox đúng tỉ lệ; UI không đánh xuyên; chết dừng ngay, bảng giữ màu |
| E3 | Loot vàng/Soul, shop8 món, nâng menu4×3/class, lưu nguyên tử | B: bonus/Equipment; D: ví/profile/checkpoint và schema | Không đồ thưởng/nhân tiền; nâng riêng/class, không hoàn phí khi retry; rollback phần Soul tạm |
| E4 | Truyện, nhật ký và luồng sau boss | C: boss event; D: mở khóa/profile/save/transition | Bỏ qua vẫn giữ truyện; xem lại không nhận thưởng; tĩnh/cuộn đúng |
| E5 | SFX/thiết lập âm lượng, nhạc nền sau SFX và bản tích hợp E | B/C/D: sự kiện gameplay; A: gói desktop | Tiếng đúng sự kiện, không lặp; UI/audio hoạt động trong lượt chơi hoàn chỉnh |

Đây là thứ tự mặc định để E triển khai từng lát chức năng. Có thể chuẩn bị UI/fixture của E3/E4 khi API phụ thuộc chưa xong. Mỗi mục đánh dấu dưới đây là một đơn vị bàn giao nhỏ; chia tiếp nếu sửa quá nhiều file trong một lần. Chỉ tick phase khi đã nối dịch vụ thật và đạt điều kiện hoàn thành, không chỉ chạy demo độc lập.

## E1 — Hợp đồng tích hợp, menu và nền UI

**Mục tiêu:** có một nền tích hợp và hợp đồng thật, từ menu vào đúng phiên chơi. Các việc tích hợp combat/model do B/C/D sở hữu, E phối hợp và dùng API, không tự viết thay toàn bộ phần họ.

- [x] E1.1. Source B/C/D được đưa có chọn lọc vào nhánh local nền A, model B dùng chung; C có `EnemyCombatEntity` kế thừa model chung và adapter sang collision A; D được đổi namespace. Source SHA ghi tại `integration-decisions.md`; hai compile task thành công.
- [ ] E1.2. Đã gửi [request B #2](https://github.com/nguyenquangminh17082005/Pyralis/issues/2), [C #3](https://github.com/nguyenquangminh17082005/Pyralis/issues/3), [D #4](https://github.com/nguyenquangminh17082005/Pyralis/issues/4) và xin cả ba review [PR #8](https://github.com/nguyenquangminh17082005/Pyralis/pull/8). Cần chốt typed snapshot/command cho stats/vitals/cooldown/preview, boss/state/asset ID và campaign/profile/checkpoint/save result; thống nhất damage representation, ID/death owner và thời gian. Chưa coi việc gửi request là API đã hoàn thành.
- [x] E1.3. Skin/font do PyralisGame sở hữu; Stage/texture riêng theo screen, chuyển màn sau khi kết thúc dispatch/render. Đường dẫn asset dùng resolver chung trong IDE/distribution. Desktop smoke kiểm tra New/Continue, chuyển lại menu không mất input, glyph tiếng Việt và resize. Audio lifecycle nối ở E5.
- [x] E1.4. Menu có Chơi mới (xác nhận thay chiến dịch), Tiếp tục từ đầu chapter, Chỉ số & Kỹ năng, Nhật ký, Thiết lập, Thoát. Nhật ký/Thiết lập hiện khóa chờ E4/E5; không đổi profile khi Chơi mới.
- [x] E1.5. Có chọn class và toàn bộ chỉ số/kỹ năng, 4 dòng nâng với giá/trước-sau bậc đầu. Nút nâng khóa, rank hiển thị chưa có dữ liệu; không giả ví Soul bằng 0. Chọn tab không sửa checkpoint, giao dịch/profile thật nối E3.
- [ ] E1.6. New/Continue đã gọi D, B tạo player model áp base + gear, D cấp đồ Đồng và2 bình mỗi loại. Test save roundtrip, profile truyện/checkpoint độc lập, save failure và desktop hai class đã qua. Còn xác nhận API/profile với B/D; meta nối E3, room/map thật nối E2.

**Hoàn thành khi:** nhánh tích hợp build được với model/API thống nhất; menu → chọn class → phiên chơi và Continue đọc dữ liệu thật, không dispose nhầm Skin. Bảng nâng có layout đúng nhưng chỉ đóng chức năng mua sau E3; Nhật ký/Thiết lập hoàn thiện E4/E5. B/C/D không được đánh dấu đã xong chỉ vì có class skeleton/TODO. Chưa có API thì được làm fixture và ghi rõ blocker, phase chưa đóng.

**Tham khảo:** `core/src/main/java/io/github/pyralis/PyralisGame.java`, `presentation/GameScreen.java`, `docs/ui-assets.md`, `docs/title-font.md`. Nghiệm thu liên quan AC20, AC23 và menu mục 16.

## E2 — Phòng/tile, hitbox, HUD và màn chết

Nhánh `codex/part-e2-presentation` đã push; [PR #9](https://github.com/nguyenquangminh17082005/Pyralis/pull/9) vào nhánh tích hợp, chờ B/C/D review. Chưa merge và chưa đóng phase.

**Mục tiêu:** người chơi nhìn được trạng thái và điều khiển các luồng phòng/pause/thua mà không làm sai gameplay.

- [x] E2.1. Có tile32×32 và3 TMX normal-l-pairs/normal-four-bars/boss-open. Tường1tile, biên kín, route chính rộng1,8tile đi được; spawn/cổng liên thông. RoomCatalog ánh xạ12room ID và counts6/7/7/1; collision vẫn từ walls A. Kích thước32×20/36×24 là trial để review cùng C.
- [x] E2.2. WorldSpriteBank đọc sprite64/96, origin JSON và Nearest; hitbox model0,6/1,2 độc lập hình. Camera follow/clamp, debug property mặc định tắt; native smoke tải đủ hai class/ba boss.
- [ ] E2.3. Gắn HUD thật: tài nguyên/cooldown, vàng, Soul tổng và phần chưa lưu, bình/trang bị, phòng/địch/boss. Tạo icon Soul và hiệu ứng bay vàng/Soul tới HUD; chỉ nghe RewardEvent đã được D xác thực, không cộng tiền trong callback hình ảnh. Nếu service mới chưa xong, để rõ fixture tới E3.
- [ ] E2.4. Nối target/vùng ngắm/bị chặn và boss HP/telegraph/phase theo B/C. Overlay cổng Đi tiếp/Shop/Hủy đọc sourceChapterId/nextRoomId từ D, R1 khóa/R2 mở; không tự tăng phòng hoặc tính lại raycast/damage trong UI.
- [ ] E2.5. Dựng Pause/Thua/Thắng: khi chết D dừng mô phỏng ngay, E chuyển xám world khoảng0,4 giây theo đồng hồ trình bày rồi bảng giữ màu. Retry/Về menu không tự hồi sinh; nhắc mất tiến trình/Soul tạm. Khi mất focus tự pause; trở lại chờ người chơi.
- [ ] E2.6. Chặn input xuyên overlay/viền viewport, hủy ngắm và xóa click chờ khi chuyển cảnh. Không tích lũy tick/cooldown khi pause/shop/truyện hoặc đợi fade. Retry dọn đạn/target/voice combat cũ; âm lượng nối E5.

**Trạng thái triển khai E2 (12/11):** HUD tài nguyên/trang bị/gold/room/bossHP thật; target từ B; typed adapter preview2skill +raycast A; Dportal/transition giữ vitals; Pause/focus/failure0,4s/Retry và gate HUD/modal/letterbox đã có, 24test +native smoke pass. Có icon Soul/RewardFlights visual-only và Story/Victory view. E3 đã nối RewardEvent/Soul/shop/nâng cấp thật. Các mục3–6 còn mở do cooldown/attack/AI/telegraph và audio phụ thuộc #2/#3/E5; enemy hiện idle, không đánh dấu E2 hoàn thành từ fixture. Chi tiết: [e2-presentation.md](e2-presentation.md).

**Hoàn thành khi:** hai template và boss map liên thông, tỉ lệ sprite/hitbox được duyệt; HUD/target/overlay dùng dữ liệu thật. Chết dừng ngay, world xám nhưng bảng có màu; Retry/menu đúng. Pause10 giây không hồi/chạy bù. Hiệu ứng tiền không thay số dư và không cần entity đi nhặt. Luồng thắng/truyện chốt E4.

**Nghiệm thu:** AC05, AC13–14, AC19, AC23–24, AC30–31; đối chiếu AC26 ở E3. B/C giữ combat/AI và hitbox; A/C giữ map/collision, E không làm thay toàn bộ phần này.

## E3 — Loot vàng/Soul, shop và nâng cấp menu

[PR #10](https://github.com/nguyenquangminh17082005/Pyralis/pull/10) đang mở từ `codex/part-e3-economy` vào E2; B/C/D được yêu cầu review. Chưa merge.

**Trạng thái 12/11:** E3.1–7 đã nối service/UI thật trên `codex/part-e3-economy`, 47test và native smoke qua. Đang chờ B/D review và E3.8 playtest combat/giá; phase chưa đóng. Chi tiết/migration/phạm vi fixture: [e3-economy.md](e3-economy.md).

**Mục tiêu:** dùng một hệ thống ví/profile/chiến dịch thật, không nhân tài nguyên, không nâng miễn phí nhờ rollback. Đây là phần thay đổi luật lớn nhất sau khi đọc B/C/D, nên chia thành từng việc nhỏ và nghiệm thu cùng người sở hữu.

- [x] E3.1. D bỏ reward gear/bình R2/R3/boss và vàng bù40; mob/boss cấp vàng + Soul một lần sau xác thực tick, clear chỉ bonus vàng. Đồng bộ dữ liệu/generator items.json/UiItemCatalog cũ, room reward schema và đề xuất loot/upgrade mới. Không chỉ sửa UI mà để JSON/source cũ ghi đè luật khi rebuild.
- [x] E3.2. D triển khai ví profile đã lưu + Soul tạm/session, cấp thưởng rồi phát RewardEvent cho HUD; bank cùng checkpoint đầu chapter mới/thắng cuối. Retry/về menu bỏ Soul tạm; lưu story không bank. Thiết kế save schema2 và di trú an toàn schema/ID cũ trước khi dùng Continue.
- [x] E3.3. E nối shop4×2: hàng vũ khí Bạc/Vàng/Kim cương +HP, hàng giáp Bạc/Vàng/Kim cương +MP. Chỉ8 món hợp class, không Đồng; service kiểm tra class/tier cả khi UI ẩn đúng. Hiện ví/stock/trước-sau/lý do khóa, xác nhận thay đồ.
- [x] E3.4. ShopService cùng D/B kiểm tra đang ở đúng shop/chapter mở, item/class/tier/stock/vàng/cap bình; commit trừ tiền/stock + đổi đồ/bình nguyên vẹn. Click nhanh không nhân đồ, cho nâng thẳng nhưng không cùng/hạ bậc. B thay modifier, không cộng dồn.
- [x] E3.5. Giữ stock khi đóng/mở, shop sau boss vẫn của chapter nguồn; xong shop mới bank Soul/tạo checkpoint mới. Retry hoàn nguyên cả ví/đồ/bình/stock và khóa shop; UI không giữ cache cũ.
- [x] E3.6. Nối bảng nâng menu với UpgradeService điều phối D/B: ví Soul chung, bậc riêng fighter/mage cho HP/power/mana/skillDamage, tối đa3. Chỉ menu chính, chỉ tiêu số đã lưu; đổi tab class xem không đổi nhân vật Continue. Giá/bonus theo catalog đề xuất, không hardcode khác ở UI.
- [x] E3.7. D lưu nguyên tử phí Soul + bậc nâng và cập nhật vitals checkpoint đúng class nếu có, giữ nguyên tiến trình/stock/gold đầu chapter. Lưu lỗi không báo mua thành công; Continue/retry không hoàn phí hay xóa nâng. B tính base + meta + gear một lần, skill dùng hệ số gốc ×(1+0,1×bậc) theo số thử, không thêm level/XP.
- [ ] E3.8. Cùng B/C/D cân lại boss đầu, giá shop và nguồn thu Soul sau khi bỏ đồ/bình miễn phí. Ghi kết quả từng tình huống AC, không coi giá180/340/520 hay thưởng1/10 Soul là đã kiểm chứng. Dùng ví dụ profile20→mua10→kiếm5 rồi chết→còn10 và giữ nâng để chặn exploit.

**Hoàn thành khi:** không có item thưởng; tiền/Soul cấp một lần không phụ thuộc hiệu ứng; shop8 món/class và giao dịch nguyên vẹn. Soul tạm rollback, phần đã bank chỉ commit một lần; nâng riêng/class từ menu, giữ sau retry/Chơi mới và không hoàn phí; save/migration lỗi không mất dữ liệu. Các số cân bằng có ghi chú playtest.

**Nghiệm thu:** AC10, AC13–17, AC26–29, AC32–33. E giữ UI/ShopService/UpgradeService điều phối; D giữ ví/profile/save/transaction; B giữ modifier/damage. UiShopView vẫn là ví dụ riêng; runtime E3 dùng ShopView/ShopService/UpgradeService và SaveRepository thật.

## E4 — Truyện, nhật ký và luồng sau boss

[PR #11](https://github.com/nguyenquangminh17082005/Pyralis/pull/11) đang mở từ `codex/part-e4-story` vào E3; B/C/D được yêu cầu review. Chưa merge.

**Trạng thái 12/11:** E4.1–5 đã nối reader/journal/transaction thật trên `codex/part-e4-story`, 57test và native smoke qua. Nội dung viết theo outline SPEC với sự đồng ý của người dùng. Chờ B/C/D review và lượt chơi combat thật; chưa coi fixture là nghiệm thu toàn game. Chi tiết tại [e4-story.md](e4-story.md).

**Mục tiêu:** truyện là nội dung đọc được, lưu mở khóa và xem lại được trong phiên chơi thật.

- [x] E4.1. Soạn lời văn chính thức cho `memory_01`, `memory_02`, `memory_03` từ cốt truyện nhóm đã chọn; lưu story definitions ở assets. Đã viết ba đoạn trong assets/data/stories.json theo outline mục11 SPEC; đây là lời văn mới được người dùng cho phép, không phải nguyên văn file truyện gốc.
- [x] E4.2. Dựng StoryScreen/overlay: đo chiều cao sau wrap theo font/vùng đọc; vừa thì tĩnh, vượt thì cuộn từ dưới lên, tốc khởi đầu 24 pixel UI/giây. Có Tiếp tục/Bỏ qua, Tạm dừng bản cuộn; xem lại có cuộn tay.
- [x] E4.3. Phối hợp D: boss chết hợp lệ → cấp vàng/Soul session một lần → lưu story ID nhưng chưa bank Soul → đọc/bỏ qua → cổng/shop chapter nguồn, hoặc chốt Soul/thắng cuối cùng payload completedGame/checkpoint rỗng. Player/boss chết cùng tick ưu tiên thua; UI không tự cấp thưởng.
- [x] E4.4. Nhật ký từ menu: danh sách mở/khóa, xem lại không nhận vàng/Soul hoặc thay checkpoint/bank Soul. Bỏ qua vẫn giữ truyện; save profile không xóa ví/bậc nâng đã có. Đóng/mở game vẫn đọc được.
- [x] E4.5. Nối màn Thắng/truyện kết và luồng về menu/Chơi mới; bảo đảm gameplay dừng trong truyện, click Bỏ qua/Tiếp tục không thành đòn đánh. Thử nội dung dài ở cửa sổ nhỏ để không cắt mất chữ Việt.

**Hoàn thành khi:** ba đoạn có nội dung thật; đoạn ngắn/dài hiển thị đúng; bỏ qua rồi mở lại game vẫn có truyện trong Nhật ký; xem lại không cấp thưởng; boss cuối dẫn tới truyện kết/Thắng/menu đúng thứ tự.

**Nghiệm thu:** AC18–22; phối hợp D xử lý persistence và C cung cấp boss event. Kế thừa phần screen/overlay của E1/E2, không tạo hệ thống chuyển scene thứ hai.

## E5 — Âm thanh, thiết lập và hoàn thiện bản tích hợp

[PR #12](https://github.com/nguyenquangminh17082005/Pyralis/pull/12) đang mở từ `codex/part-e5-audio` vào E4, chờ B/C/D review. Chưa merge.

**Trạng thái12/11:** audio service20SFX +Music gốc, settings menu/pause và Credits đã nối;69test, real-audio native và regression E4 qua. E5.2 mới nối sự kiện hiện có +typed hook B/C, E5.3 code settings xong nhưng còn nghe loa/tai nghe, E5.5 còn combat đầy đủ/máy thứ hai. Phase chưa đóng; chi tiết [e5-audio.md](e5-audio.md).

**Mục tiêu:** nghe đúng sự kiện và hoàn tất luồng UI/audio của E trong bản chơi được.

- [x] E5.1. Tạo AudioService hoặc lớp tương đương: tải 20 SFX một lần bằng Sound, đọc cue/gain từ `assets/data/audio.json`, quản lý vòng đời voice/tài nguyên. Không phát theo frame animation hoặc load WAV mỗi lần đánh.
- [ ] E5.2. Nối sự kiện từ B/C/D/UI: đòn/skill hợp lệ, trúng/bị thương/chết, lướt, bình, mua vật phẩm/nâng cấp, cổng/thua/thắng, UI. Dedupe death/portal/reward; áp minInterval/maxVoices, ưu tiên tiếng nguy hiểm. Có thể dùng shop-buy cho nâng thành công, chưa cần SFX mới; fade chết dùng thời gian trình bày.
- [ ] E5.3. Hoàn thiện Thiết lập/âm lượng trong Pause: master, SFX, lưu lựa chọn; tắt âm có hiệu lực. Pause/mất focus dừng voice combat và không phát bù; tiếng UI/shop vẫn dùng được. Nghe thử trên loa/tai nghe, chỉnh mix khi nhiều địch cùng đánh.
- [x] E5.4. Sau khi SFX ổn, thêm nhạc nền có điều chỉnh âm lượng theo yêu cầu âm thanh tối thiểu hiện tại của SPEC; dùng Music và lưu nguồn/giấy phép. Có thể dùng một track lặp làm mức tối thiểu đề xuất, chưa cần nhạc riêng từng chapter. Nếu nhóm muốn bỏ nhạc nền khỏi bản nộp thì cần sửa phạm vi SPEC, không tự coi đã được bỏ.
- [ ] E5.5. Hoàn thiện credits và tài liệu phần E, xử lý chữ/resize/lỗi asset; cùng A đóng gói và chạy ngoài IDE trên máy thứ hai. Cùng cả nhóm đi hết game bằng hai nhân vật, chốt kết quả các AC E phụ trách; không còn nút trống, dữ liệu fixture hoặc tiếng/màn hình cũ còn hoạt động.

**Hoàn thành khi:** toàn bộ luồng Menu → chơi → shop → boss → truyện → chapter mới → thua/retry hoặc thắng hoạt động với dữ liệu thật; các nút có chức năng; settings và tiếng ổn khi pause/chuyển cảnh. Nhạc nền là việc làm sau SFX, không làm chậm nghiệm thu riêng bộ SFX đã bàn giao.

**Nghiệm thu:** AC19, AC21–23, AC25–33 và mục18.1/18.2 cho các phần liên quan. B/C/D thực hiện cùng các kiểm tra thuộc sở hữu họ. Không cần đợi E5 mới tích hợp: sau mỗi phase giữ một bản chạy chung, ít nhất hai lần/tuần. Đây là các kiểm tra phải làm khi triển khai, chưa chạy trong đợt chỉ lập kế hoạch.

## Quy tắc chốt phase và bàn giao

- Bàn giao một chức năng chạy được trong ứng dụng chính, kèm ghi chú API đang dùng, file liên quan và kết quả tình huống nghiệm thu; chưa coi ảnh preview là tính năng đã xong.
- Chưa có API B/C/D: có thể dựng fixture cho phát triển và ghi rõ phần chờ; phase vẫn mở tới khi thay bằng dữ liệu thật. Không nhân bản luật shop/checkpoint/combat trong UI để lách phụ thuộc.
- Mọi lỗi làm kẹt vòng chơi, âm tiền/nhân đồ, mất truyện/save, click UI gây đánh hoặc dispose asset đang dùng phải được xử lý trước khi tick phase.
- Tuần 6 theo kế hoạch nhóm chỉ sửa lỗi/tài liệu/demo; không đưa thêm hệ thống UI/nhạc mới vào giai đoạn đóng băng.

Tài liệu: `docs/integration-decisions.md`, `ui-assets.md`, `title-font.md`, `sound-effects.md`, `item-balance.md`, `credits.md`. Hai ảnh giữ ở `art/source/rooms/`. Không bắt E tự vẽ lại bộ đã có; mỗi gói cần có người sở hữu/reviewer B/C/D tương ứng.

**Việc đầu tiên khi người dùng yêu cầu triển khai:** E1.1/E1.2 — chốt model/package/API và bản tích hợp, đồng thời E có thể dựng layout menu. Không bắt đầu bằng cách merge mọi nhánh rồi chữa toàn bộ lỗi trong UI. Kế hoạch này không tự thực hiện các bước code/branch/push.
