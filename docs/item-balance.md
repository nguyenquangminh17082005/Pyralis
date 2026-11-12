# Trang bị và kinh tế — đề xuất playtest

12/11/2026, đồng bộ SPEC v1.0. Đã chốt: Đồng < Bạc < Vàng < Kim cương; Đồng mặc định, ba bậc sau mua bằng vàng; mob/boss chỉ cho vàng/Mảnh Hồn, không đồ/bình miễn phí. Mảnh Hồn dùng nâng4 mục ×3 bậc riêng/class, ví chung, chỉ menu chính. Mọi giá/mức tăng/nguồn thu cụ thể dưới đây là đề xuất cần B/C/D/E playtest.

## Danh mục

| Loại | Bậc | Giá vàng | Attack bonus | Giáp bonus | Kháng phép bonus | Stock/chapter |
|---|---|---:|---:|---:|---:|---:|
| Kiếm / Trượng | Đồng | Mặc sẵn | 0 | 0 | 0 | Không bán |
| Kiếm / Trượng | Bạc | 180 | +6 | 0 | 0 | 1 loại phù hợp |
| Kiếm / Trượng | Vàng | 340 | +12 | 0 | 0 | 1 loại phù hợp |
| Kiếm / Trượng | Kim cương | 520 | +18 | 0 | 0 | 1 loại phù hợp |
| Giáp | Đồng | Mặc sẵn | 0 | +3 | +2 | Không bán |
| Giáp | Bạc | 120 | 0 | +7 | +4 | 1 |
| Giáp | Vàng | 260 | 0 | +12 | +7 | 1 |
| Giáp | Kim cương | 420 | 0 | +18 | +10 | 1 |
| Bình HP | — | 35 | Hồi 40 HP khi dùng | — | — | 4 |
| Bình MP | — | 30 | Hồi 40 mana khi dùng | — | — | 4 |

ID: `{sword|staff|armor}_{bronze|silver|gold|diamond}`, `hp_potion`, `mana_potion`. 14 definitions, mỗi class thấy8 món. Shop4×2: hàng vũ khí Bạc/Vàng/Kim cương +HP, hàng giáp Bạc/Vàng/Kim cương +MP. Đồ Đồng và vũ khí sai class không bán/không hiện; service vẫn kiểm tra điều kiện.

**Trạng thái dữ liệu E3:** runtime `assets/data/items.json` và generator `UiItemCatalog.java` đã đồng bộ loot chỉ tiền/Soul cùng giá/bonus nâng. EconomyCatalog đọc cùng JSON; không còn boss item/vàng bù. Đã đối chiếu JSON tái tạo bằng generator và kiểm tra thu nhập logic; chưa playtest độ khó. ZIP cũ là snapshot lịch sử, không giải nén ghi đè runtime. Giá0/stock0 Đồng chỉ thể hiện đồ khởi đầu.

Power hiệu lực = base + bonus nâng cấp riêng/class + vũ khí. Chưa nâng meta, fighter18 dùng kiếm Kim cương có36, mage14 dùng trượng có32; fighter nâng attack3 theo đề xuất có39. Skill bậc3 nhân hệ số gốc1,30; đây không phải damage cuối sau giáp/crit. Cùng DamageCalculator, không cộng attack speed/crit từ item. Giáp bonus cộng base, thay đồ bỏ modifier cũ; không áp meta/gear lại mỗi frame.

Cho mua thẳng bậc cao, không cần mua tuần tự; cấm mua cùng/thấp hơn bậc đang dùng. Không bán lại, không giữ đồ cũ trong túi, không giảm giá theo món đang mặc. Stock mỗi trang bị bán là 1/chapter; bình 4/chapter, mang tối đa 3 mỗi loại. Shop không tự hồi tài nguyên.

## Khởi đầu và phần thưởng

- Đầu chiến dịch: Kiếm Đồng hoặc Trượng Đồng đúng nhân vật + Giáp Đồng, 0 vàng, 2 HP + 2 MP potion.
- [ĐX] Mob thường: 8 vàng +1 Soul, tự cộng sau xác nhận death/tick khi player còn sống; phát hiệu ứng về HUD, không đi nhặt/không chờ visual xong.
- [ĐX] Clear phòng thường: thêm10 vàng một lần, không cộng lại tiền mob và không tặng bình R2/R3.
- [ĐX] Mỗi boss: 80 vàng +10 Soul một lần; không tặng vũ khí/giáp, không có vàng bù40. Boss cuối mở truyện/thắng và bank Soul còn tạm cùng giao dịch hoàn thành.
- RoomSession/RewardService dedupe theo roomInstance/entity ID; hiệu ứng/đóng mở UI không cấp tiền. Cùng tick player/boss chết ưu tiên thua, không thưởng boss/mở truyện.
- Vàng session rollback theo checkpoint. Soul gồm ví profile đã lưu và phần tạm của chapter; chết/về menu/thoát bỏ phần tạm, chỉ chốt khi lưu đầu chapter tiếp/thắng cuối. Lưu truyện giữa chapter không bank. Menu nâng chỉ tiêu số đã lưu; đã chi thì không được retry hoàn tiền.

Shop mở sau R2 của **mỗi chapter**, không mở vĩnh viễn. Stock giữ nguyên trong chapter; sang chapter mới tạo stock mới. Retry phục hồi checkpoint, không chỉ reset stock riêng.

## Các mốc kiểm tra

| Mốc (chưa chi tiêu) | Vàng cơ bản | Quyết định có thể làm |
|---|---:|---|
| Chapter 1 sau R2 | 124 | Giáp Bạc 120 còn 4, hoặc mua bình; chưa mua vũ khí Bạc |
| Chapter 1 sau R3 | 190 | Vũ khí Bạc 180 còn 10 nếu chưa chi trước đó |
| Sau boss 1 | 270 | Không có gear miễn phí; có thể mua vũ khí Bạc hoặc Giáp Vàng nếu còn đủ tiền |
| Đầu chapter 3 | 540 | Có thể tiết kiệm mua vũ khí Kim cương, nhưng shop chapter 3 vẫn khóa đến R2 |
| Chapter 3 sau R2 | 664 | Đủ vũ khí Kim cương 520; hoặc Giáp Kim cương 420 |
| Chapter 3 sau R3 | 730 | Một món Kim cương và một vài lần hồi phục, không đủ cả bộ 940 vàng |

270/chapter =20×8+3×10+80. Không còn gear/vàng bù. Bảng giả định không chi; luôn trừ tiền mua thật khi tính mốc tiếp. Shop sau boss2 vẫn của chapter2 trước checkpoint chapter3. Sau boss cuối tổng thu vàng trước chi là810, nhưng không có shop sau game; Chơi mới vàng lại0. Ví Soul/nâng cấp đã lưu vẫn giữ.

Không hướng tới mua hết mọi bậc trong một lượt; cho nâng thẳng nếu đủ tiền. Cần cân lại vì mất đồ/bình miễn phí của bản trước: thử boss1 bằng đồ Đồng khi mua bình hoặc Giáp Bạc, so với dành tiền mua vũ khí Bạc sau R3. Kiểm tra lượt đầu không nâng meta và lượt sau có nâng để tránh ép farm hoặc làm boss quá dễ. Giá/thu nhập chưa được tuyên bố đã cân bằng.

## Mảnh Hồn và gói nâng menu

Nguồn thu đề xuất:20 mob +1 boss =30 Soul/chapter,90/campaign. Không XP/level. Ví đã lưu chung, bậc riêng cho fighter/mage; chọn class trong menu chỉ đổi đối tượng xem/nâng, không đổi nhân vật checkpoint.

| Mục | Tăng/bậc [ĐX] | Giá bậc1/2/3 [ĐX] |
|---|---|---|
| Max HP | +5 | 10/20/30 Soul |
| Attack power | +1 | 10/20/30 |
| Max mana | +5 | 10/20/30 |
| Sát thương skill | +10% hệ số gốc, tuyến tính tới+30% | 20/40/60 |

Mỗi mục tối đa3 bậc đã chốt; chưa đóng băng mức tăng/giá. Nâng hết một class theo số trên tốn3×60+120=300 Soul, hai class600; không hướng tới hoàn tất meta trong một campaign90 Soul. Giá có thể phải giảm sau playtest nếu thời lượng đồ án không phù hợp việc chơi lại; không thêm level/cây skill để giải quyết vấn đề giá.

Menu hiển thị giá trị hiện tại→sau nâng, giá, bậc và lý do khóa. Mua lưu ví đã trừ + bậc mới cùng lần ghi; checkpoint đúng class cập nhật vitals theo max mới, không thay tiến trình/vàng/đồ đầu chapter. Retry dùng profile mới, không hoàn phí. Ví dụ20 đã lưu, mua10, kiếm5 rồi chết: còn10, không thành20 hoặc25, vẫn giữ nâng vừa mua.

Hợp đồng lưu/giới hạn tại [integration-decisions.md](integration-decisions.md), SPEC9.5/15.2. Menu hiện số đã lưu, HUD ghi rõ phần chưa lưu; không có nâng trong pause/shop.

## Bàn giao

B áp base/meta/gear và skill coefficient; D quản lý ví/Soul/room/reward/checkpoint/stock/save; E nối ShopService/UpgradeService/UI, C cùng nhóm cân độ khó. E3 đã cập nhật generator/runtime và ghi kết quả AC26–33 tại [e3-economy.md](e3-economy.md). D review transaction/schema, B review modifier/skill; C cùng nhóm playtest cân bằng khi combat nối thật. Demo/ZIP cũ vẫn là snapshot, không thay service runtime.
