# PYRALIS: LÒNG ĐẤT TRO TÀN — ĐẶC TẢ XÂY DỰNG GAME

**Phiên bản:** 1.0 — chốt Mảnh Hồn, nâng cấp menu, layout phòng và màn hình chết; kế hoạch phối hợp E/B/C/D

**Ngày tạo:** 18/10/2026

**Cập nhật:** 12/11/2026

**Bối cảnh:** đồ án OOP, nhóm 5 người, thời gian 6 tuần

**Stack bắt buộc:** Java + libGDX + Gradle

Tài liệu mô tả sản phẩm cần xây, chưa phải phần mềm đã được triển khai hay kiểm thử. Các con số về sát thương, giá bán và thời gian là giá trị khởi điểm để playtest.

Đọc nhanh: mục 1–3 chốt phạm vi và tiến trình; mục 5–9 mô tả luật chơi; mục 12–15 dành cho thiết kế kỹ thuật; mục 17–19 dùng để chia việc, nghiệm thu và quyết định những phần còn mở.

## 1. Cách đọc và các quyết định đã chốt

Ba nhãn trong tài liệu:

- **[YC]**: yêu cầu do nhóm đưa ra, cần giữ trong bản nộp.
- **[ĐX]**: đề xuất bổ sung để các thành viên có thể triển khai thống nhất; nhóm có thể chỉnh.
- **[MR]**: mở rộng, chỉ làm khi bản chính đã ổn định.

Các quy tắc và con số không có trong yêu cầu ban đầu đều là **[ĐX]**, kể cả khi được viết dưới dạng quy định cụ thể. Bảng sau ghi lại những điểm đã được nhóm xác nhận:

| Quyết định | Trạng thái |
|---|---|
| Java, libGDX, Gradle; game pixel góc nhìn từ trên xuống | [YC]; góc nhìn là [ĐX] theo hướng game tương tự Soul Knight |
| 5 thành viên, nộp sau 6 tuần, không có yêu cầu UML/pattern cụ thể | Đã xác nhận |
| Cửa hàng mở sau khi hoàn tất **2 phòng đầu trong mỗi chapter** | Đã xác nhận, cập nhật 23/10/2026 |
| Chết thì chơi lại **chapter đang chơi** | Đã xác nhận |
| Đánh thường: **mỗi click thực hiện một đòn**, không tự đánh liên tục | Đã xác nhận |
| Vùng nhìn: **camera đi theo người chơi**, chưa làm vùng tối/fog of war | Đã xác nhận |
| 2 nhân vật: đấu sĩ sát thương vật lý, pháp sư sát thương phép | [YC] |
| Phòng thường có 6–7 quái, xuất hiện cùng lúc; cuối chapter là phòng boss | [YC] |
| Đánh thường click-to-target; WASD; skill có hiển thị tầm; skillshot dùng vector và raycast | [YC] |
| Cổng dùng Object Pool, xuất hiện khi hạ hết quái | [YC] |
| Phong cách pixel; thiết kế hình ảnh và bố cục UI chi tiết làm sau | [YC] |
| Mob/boss chỉ cho vàng và Mảnh Hồn; vật phẩm mua bằng vàng | Đã xác nhận 12/11/2026; bỏ bình/trang bị thưởng miễn phí của các bản spec trước |
| Tài nguyên có hiệu ứng bay về HUD và tự cộng, không đi nhặt | Đã xác nhận; visual không quyết định giao dịch |
| Không có level nhân vật; nâng HP, attack power, mana và sát thương skill, mỗi mục tối đa 3 bậc | Đã xác nhận; mức tăng/giá còn là [ĐX] |
| Nâng chỉ ở bảng Chỉ số & Kỹ năng trong menu chính; ví Mảnh Hồn chung, bậc nâng riêng từng class | Đã xác nhận; nâng cấp vĩnh viễn, Mảnh Hồn kiếm trong chapter thất bại hoàn nguyên |
| Shop hiện cùng lúc 8 món phù hợp class; đấu sĩ chỉ mua kiếm, pháp sư chỉ mua trượng | Đã xác nhận; giáp và bình dùng chung |
| Hai layout thường theo ảnh tham khảo; tường dày 1 tile, lối chính tối thiểu 2 tile; boss không tường trong nhưng biên ngoài kín | Đã xác nhận; tọa độ cụ thể cần dựng thử |
| Tile 32×32; hitbox người chơi/mob 0,6×0,6 tile, boss 1,2×1,2 tile; sprite độc lập hitbox | Chốt tỉ lệ ban đầu để thử trong game |
| Khi chết: dừng gameplay ngay, cảnh chuyển xám khoảng 0,4 giây, bảng Thất bại giữ màu | Đã xác nhận; Thử lại chapter hoặc Về menu |

**Phạm vi đề xuất:** game offline một người trên Windows, 3 chapter, mỗi chapter 3 phòng thường và 1 phòng boss. Tổng cộng 12 phòng chiến đấu, 3 loại quái thường dùng lại theo chapter, 3 boss, 1 skill chủ động cho mỗi nhân vật.

Cửa hàng phục vụ trong từng chapter: sau R1 còn khóa, hoàn tất R2 thì mở ngay tại cổng của R2, trước khi vào R3. Shop giữ mở đến khi rời chapter đó. Sang chapter mới hoặc thử lại từ checkpoint đầu chapter, tiến trình mở shop bắt đầu lại từ 0 phòng; đồ và vàng vẫn theo quy tắc chuyển chapter/checkpoint ở mục 3.4.

Nguồn cốt truyện ban đầu: [CỐT TRUYỆN.md](<C:/Users/TU LINH/Downloads/CỐT TRUYỆN.md>); file không còn ở đường dẫn này khi rà soát 12/11/2026 nên chưa xác nhận lại nguyên văn. Bối cảnh Pyralis, Ngọn Lửa Khởi Nguyên, Kẻ Thắp Lửa Vô Danh và kết thúc buông bỏ được giữ làm nền. Quyết định người dùng trong hội thoại 12/11/2026 là nguồn xác nhận cho luật Mảnh Hồn/nâng cấp ở bản này. Kim cương chỉ là bậc trang bị cao nhất, không thêm tiền tệ kim cương.

## 2. Mục tiêu và giới hạn đồ án

### 2.1. Trải nghiệm cần đạt

Người chơi chọn một hình thái của Kẻ Thắp Lửa Vô Danh, đi qua các phòng của Pyralis, dùng vị trí đứng, chọn mục tiêu và né đòn để đánh bại quái. Mỗi boss mở thêm một phần ký ức, đưa người chơi từ hậu quả bên ngoài tới nguyên nhân của thảm họa.

Ba điểm cần làm tốt:

1. Đánh, né, trúng đòn và dùng skill có phản hồi rõ; đòn nguy hiểm có dấu hiệu báo trước.
2. Phòng → cổng → cửa hàng/phòng sau → boss → truyện hoạt động liền mạch.
3. Thiết kế OOP thể hiện được đóng gói, trừu tượng, kế thừa và đa hình trong mã thực tế.

### 2.2. Mốc hoàn thành

| Mốc | Nội dung | Ý nghĩa |
|---|---|---|
| Bản chơi xuyên suốt đầu tiên | 1 nhân vật, 1 chapter đủ 3 phòng thường + boss, cổng, truyện, chết và thử lại | Chứng minh vòng chơi trước khi tăng nội dung |
| Bản nộp mục tiêu | 2 nhân vật, 3 chapter, shop, checkpoint, truyện, Mảnh Hồn/nâng cấp menu, âm thanh/đồ họa cơ bản | Phạm vi 6 tuần sau cập nhật người dùng 12/11 |
| Mở rộng | Phòng sinh ngẫu nhiên, fog of war, skill thứ hai, cây nâng cấp phân nhánh | Không nằm trên đường bắt buộc để nộp |

Không đưa vào bản chính: multiplayer, tài khoản online, backend, crafting, cây trang bị lớn, vật lý phức tạp, thế giới mở, boss triệu hồi lính. Bản chính dùng phòng thiết kế sẵn; có thể dùng lại layout với dữ liệu quái khác nhau.

## 3. Vòng chơi và tiến trình

### 3.1. Thuật ngữ

| Từ | Nghĩa trong spec |
|---|---|
| Campaign / chiến dịch | Một lần chơi bằng nhân vật đã chọn, từ chapter 1 đến kết thúc |
| Chapter | Một chặng có 3 phòng thường rồi 1 phòng boss |
| Room / phòng | Một bản đồ chiến đấu riêng; chỉ một phòng chiến đấu hoạt động tại một thời điểm |
| Room template | Layout TMX có thể được nhiều phòng sử dụng |
| Chapter checkpoint | Bản chụp trạng thái tại đầu chapter để khôi phục khi chết hoặc chọn Tiếp tục |
| Profile | Truyện đã mở, ví Mảnh Hồn đã lưu và bậc nâng riêng từng class; tồn tại qua chết/Chơi mới; settings có thể lưu riêng |
| Mảnh Hồn đã lưu | Số dư được chốt ở ranh giới chapter/thắng cuối, dùng nâng cấp trong menu chính |
| Mảnh Hồn chưa lưu | Phần kiếm được trong chapter hiện tại; mất khi quay về checkpoint, chưa được tiêu ở menu |

### 3.2. Luồng chính

```mermaid
flowchart TD
    Menu[Menu chính] --> Upgrade[Bảng chỉ số và skill; chọn class; nâng bằng Mảnh Hồn đã lưu]
    Upgrade --> Menu
    Menu --> Choice{Mới hay tiếp tục?}
    Choice -->|Mới| Select[Chọn đấu sĩ hoặc pháp sư]
    Select --> Entry[Chuẩn bị đầu chapter; khóa shop và lưu checkpoint]
    Choice -->|Tiếp tục| Restore[Khôi phục checkpoint đầu chapter]
    Restore --> Room[Vào phòng được chỉ định]
    Entry --> Room
    Room --> Fight[Spawn toàn bộ quái và chiến đấu]
    Fight -->|Chết| Defeat[Cảnh xám; Thất bại]
    Defeat -->|Thử lại| Restore
    Defeat -->|Về menu| Menu
    Fight -->|Phòng thường hoàn tất| Progress[Ghi nhận phòng clear; đủ 2 phòng thì mở shop]
    Progress --> Gate[Cổng và lựa chọn chuyển tiếp]
    Gate --> Destination{Đích đã chọn}
    Destination -->|Phòng hoặc chapter sau| Advance{Sang chapter mới?}
    Destination -->|Cửa hàng đã mở| Shop[Cửa hàng của chapter vừa chơi]
    Shop -->|Tiếp tục| Advance
    Advance -->|Không| Room
    Advance -->|Có| Entry
    Fight -->|Boss bị hạ, người chơi còn sống| Story[Mở khóa và xem truyện]
    Story -->|Còn chapter| Gate
    Story -->|Boss cuối| Win[Kết thúc chiến dịch]
```

Trong sơ đồ, đích của `Room` luôn được lấy từ `nextRoomId` đã tính trước. Rời cửa hàng không tự tăng thêm chỉ số phòng.

`Destination` là nhánh xử lý lựa chọn đã có, không phải hộp thoại thứ hai. Nếu ghé shop sau boss, xử lý giao dịch của chapter cũ trước, rồi mới khởi tạo và lưu checkpoint chapter tiếp theo. Khôi phục checkpoint luôn vào R1 với shop còn khóa.

### 3.3. Luật tiến trình

- Hai nhân vật đều mở sẵn. Chỉ chọn nhân vật khi bắt đầu chiến dịch; thử lại chapter giữ nguyên nhân vật.
- Mỗi chapter có chuỗi `R1 → R2 → R3 → Boss`, không quay lại phòng đã hoàn tất.
- Phòng thường lần lượt có 6, 7, 7 quái. Tổng mỗi chapter: 20 quái thường và 1 boss.
- Phòng boss chỉ có **1 địch có HP là boss**. Người chơi, đạn, hiệu ứng và cổng vẫn là object/entity kỹ thuật, không được tính vào số quái cần hạ.
- Sau boss 1 và boss 2: nhận thưởng, mở truyện, sau đó cổng dẫn tới chapter tiếp theo.
- Trong mỗi chapter, hoàn tất hai phòng thường đầu tiên thì mở shop ngay tại cổng R2. Từ đó, cổng mỗi phòng đã hoàn tất đều cho chọn ghé shop hoặc đi tiếp.
- Shop sau boss 1/boss 2 vẫn thuộc chapter vừa hoàn tất; rời shop mới sang chapter tiếp theo. Boss không phải điều kiện mở shop.
- Sau boss cuối: truyện kết thúc → màn thắng. Không tạo một đích “phòng tiếp theo” không tồn tại.
- Sang chapter mới, thử lại chapter hoặc bắt đầu chiến dịch mới: shop khóa cho tới khi hoàn tất hai phòng đầu của chapter đang chơi. Truyện đã mở trong profile vẫn xem lại được.

`shopUnlocked` là giá trị suy ra từ `clearedNormalRoomIds.size() >= 2` trong chapter hiện tại, không phải cờ mở khóa vĩnh viễn. Chỉ thêm ID khi phòng thường đã chuyển sang CLEARED hợp lệ; tập ID giúp sự kiện clear bị lặp không mở shop sớm. Phòng shop và phòng boss không tăng bộ đếm này.

### 3.4. Checkpoint và chết — [YC] chơi lại chapter

**[ĐX] Chính sách khôi phục:** chụp toàn bộ trạng thái chơi tại đầu chapter, rồi hoàn nguyên về đúng bản chụp đó khi chết.

Checkpoint gồm nhân vật, chapter, vàng, đồ, bình, vitals đầu chapter, tập phòng clear rỗng và tồn kho đầu chapter. Mảnh Hồn tách thành ví đã lưu trong profile và phần kiếm tạm trong session; checkpoint bắt đầu với phần tạm bằng 0. Khôi phục bỏ phần tạm, dùng số dư profile hiện tại sau các giao dịch nâng cấp hợp lệ ở menu, không hoàn lại Mảnh Hồn đã tiêu. Shop khóa ở đầu chapter. Không lưu vị trí quái, đạn, target hoặc trạng thái ngắm.

| Tình huống | Kết quả |
|---|---|
| Chết ở phòng thường hoặc boss | Dừng gameplay, cảnh chuyển xám 0,4 giây rồi chờ chọn Thử lại chapter/Về menu; không tự hồi sinh |
| Vàng, đồ mua và Mảnh Hồn kiếm trong chapter thất bại | Vàng/đồ hoàn nguyên về checkpoint; bỏ phần Mảnh Hồn chưa lưu |
| Bình đã uống, vàng đã tiêu trong chapter thất bại | Cũng hoàn nguyên; không chỉ hoàn nguyên phần có lợi |
| Truyện đã mở khóa | Giữ trong profile |
| Nâng cấp vĩnh viễn đã mua ở menu | Giữ cho class tương ứng, không hoàn phí và không ảnh hưởng bậc nâng của class kia |
| Tiếp tục sau khi đóng game | Bắt đầu lại chapter từ checkpoint; UI ghi rõ điều này |
| Chapter mới | Chốt Mảnh Hồn tạm vào profile; giữ vàng/đồ/bình, hồi đầy vitals theo chỉ số hiệu lực, reset cooldown; tạo checkpoint/tồn kho/phòng mới trong cùng giao dịch lưu |

**Thứ tự tại ranh giới chapter:** nhận vàng/Mảnh Hồn boss một lần vào session → lưu mở khóa truyện (chưa chốt Mảnh Hồn tạm) → đọc/bỏ qua → cổng với hai lựa chọn → shop của chapter cũ nếu chọn → tiếp tục → chốt Mảnh Hồn và tạo đầu chapter mới → lưu chung profile/checkpoint → vào R1. Bỏ qua shop nếu đi thẳng. Thắng cuối chốt Mảnh Hồn cùng `completedGame=true` và bỏ checkpoint trong một lần lưu. Không có overlay nâng cấp ở ranh giới chapter; nâng cấp chỉ ở menu chính.

Mua tại shop sau R2/R3 rồi chết trong cùng chapter: hoàn nguyên vàng, đồ, bình, tồn kho và tiến trình mở shop về checkpoint; phải hoàn tất lại R1/R2 mới mua được. Mua tại shop sau boss rồi sang chapter kế tiếp: đồ đã mua và số vàng còn lại được ghi vào checkpoint mới, nên thử lại chapter kế tiếp vẫn giữ chúng. Nếu thoát trước khi sang chapter mới, khôi phục checkpoint cũ theo chính sách lưu game ở mục 15.2.

Nếu người chơi và boss cùng về 0 HP trong một bước mô phỏng, ưu tiên thua: không nhận thưởng boss, không mở truyện mới, không sang chapter mới. Quy tắc này phải được xử lý tập trung, không phụ thuộc thứ tự cập nhật entity.

Màn chết giữ một ảnh/cảnh world ngừng cập nhật, chuyển xám bằng hiệu ứng trình bày khoảng 0,4 giây; HUD/đạn/AI không chạy thêm. Bảng THẤT BẠI và nút giữ màu, nêu sẽ khôi phục đầu chapter. Không dùng timer combat để chạy fade khi mô phỏng đã dừng. Trước retry phải dọn target, click chờ, đạn/hazard và voice combat cũ.

## 4. Chapter, quái và cốt truyện

### 4.1. Nội dung đề xuất

| Chapter | Bối cảnh | Quái thường | Boss | Điều được hé lộ |
|---|---|---|---|---|
| 1 — Ngoại vi Tro Tàn | Cổng thành, nhà đổ, doanh trại | Lính Tro, Cung Thủ Tàn | Vệ Binh Cổng Tro | Cư dân vẫn lặp lại nhiệm vụ sau khi vương quốc đã chết |
| 2 — Thánh Đường Giam Hồn | Thư viện, nơi hành lễ | Lính Tro, Cung Thủ Tàn, Tu Sĩ Lạc Hồn | Tư Tế Giam Hồn | Nghi lễ của nhà vua đã giữ linh hồn lại thay vì cứu họ |
| 3 — Tâm Lò Vương Triều | Lò lửa, hành lang ngai vàng | Ba loại cũ với chỉ số mạnh hơn | Ý Thức Vua Cũ | Giải thoát ngọn lửa và để Pyralis yên nghỉ |

Đấu sĩ và pháp sư là hai hình thái chiến đấu của cùng Kẻ Thắp Lửa Vô Danh; dùng chung mạch truyện. Không cần viết hai chiến dịch riêng.

### 4.2. Dữ liệu quái thường ban đầu

Các giá trị trong bảng là ở chapter 1; một số loại chỉ xuất hiện từ chapter 2. Đơn vị khoảng cách là tile, thời gian là giây.

| Loại | HP | Sát thương / loại | Tốc chạy | Tầm đánh | Báo đòn / hồi sau đòn | Hành vi |
|---|---:|---|---:|---:|---|---|
| Lính Tro | 45 | 10 vật lý | 2,4 | 1,1 | 0,40 / 0,70 | Đuổi gần, dừng lại báo đòn, chém |
| Cung Thủ Tàn | 35 | 9 vật lý | 2,0 | 6,0 | 0,55 / 0,90 | Giữ khoảng cách 4–6 tile, bắn thẳng |
| Tu Sĩ Lạc Hồn | 40 | 12 phép | 1,8 | 6,5 | 0,65 / 1,00 | Bắn một viên đạn phép lớn, dễ nhìn |

- Quái thường có giáp và kháng phép bằng 0 trong bản đầu; crit rate bằng 0.
- Chapter 2 nhân HP ×1,25 và sát thương ×1,15; chapter 3 nhân HP ×1,50 và sát thương ×1,30. Làm tròn một lần khi tạo entity.
- Không tăng số lượng quái vượt 7 để tăng độ khó. Tăng phối hợp vị trí, loại địch và một phần chỉ số.
- Thành phần phòng mẫu: C1 = `4 lính + 2 cung`, `4 lính + 3 cung`, `3 lính + 4 cung`; C2/C3 = `3 lính + 2 cung + 1 tu sĩ`, `3 lính + 2 cung + 2 tu sĩ`, `2 lính + 3 cung + 2 tu sĩ`.

### 4.3. Boss

| Boss | HP | Giáp / kháng phép | Bộ chiêu đề xuất |
|---|---:|---|---|
| Vệ Binh Cổng Tro | 450 | 10 / 5 | Chém quạt 16 vật lý; lao thẳng 20 vật lý |
| Tư Tế Giam Hồn | 650 | 5 / 15 | Bắn quạt 3 viên ×12 phép; vòng 8 viên ×10 phép |
| Ý Thức Vua Cũ | 900 | 15 / 15 | Quạt 5 viên ×12 phép; lao 22 vật lý; vòng 8 viên ×10 phép |

- Boss dùng lịch hành động tuần tự: báo đòn → thực hiện → nghỉ. Không chạy mọi chiêu bằng các timer độc lập.
- Chiêu chém: góc 90°, tầm 2,2 tile. Chiêu lao: đường dài tối đa 5 tile, dừng ở tường, mỗi lần lao gây sát thương tối đa một lần lên người chơi.
- Một lần lao boss kéo dài tối đa 0,40 giây ở tốc 12,5 tile/giây; chạm tường thì chuyển sang nghỉ sớm.
- Đạn boss: tốc 5 tile/giây, tầm tối đa 10 tile; quạt cách nhau 15°, vòng chia đều 360°; không tự tìm mục tiêu, không xuyên tường.
- Báo đòn 0,70 giây, nghỉ 0,90 giây. Vị trí/hướng được khóa cuối thời gian báo đòn để người chơi né được.
- Khi HP ≤50%, chuyển phase một lần: báo đòn còn 0,55 giây, nghỉ còn 0,70 giây. Vẫn giữ dấu hiệu báo đòn.
- Tất cả boss không triệu hồi quái phụ để giữ yêu cầu một boss trong phòng.
- Đây là dữ liệu riêng của boss, không nhân thêm hệ số chapter của quái thường.

### 4.4. AI và tìm đường

AI cơ bản dùng trạng thái `IDLE → CHASE/POSITION → TELEGRAPH → ATTACK → RECOVER`, có thể sang `DEAD` từ mọi trạng thái còn sống.

- Toàn bộ quái được tạo lúc vào phòng. Chúng có thể phát hiện người chơi ở khoảng cách 8 tile; bị đánh cũng kích hoạt truy đuổi.
- Quái đã phát hiện giữ truy đuổi tới khi chết hoặc rời phòng; boss bắt đầu hành động sau đếm ngược vào phòng, không cần chờ người chơi tới bán kính 8 tile.
- Nếu đường đi thẳng bị tường chặn, dùng BFS trên lưới ô đi được, 4 hướng, cập nhật lại tối đa mỗi 0,25 giây. Với 6–7 quái và phòng nhỏ, chưa cần navmesh.
- Lưới tính đường phải xét kích thước hitbox. Không tạo lối mà nhân vật thấy ô trống nhưng không chui vừa.
- Quái tầm xa chỉ bắt đầu đòn khi có đường ngắm; nếu chưa có thì tìm vị trí khác. Khi bị dồn góc, được đứng bắn thay vì liên tục tìm đường lùi không hợp lệ.
- Quái ngoài khung camera vẫn được cập nhật. Cắt phần vẽ không được làm quái đứng im hoặc mất khỏi điều kiện hoàn tất phòng.
- Bản đầu không cần va chạm cứng giữa các nhân vật; có thể đi xuyên thân nhau. Quái dùng lực tách nhẹ để giảm chồng hình. Mọi nhân vật đều bị tường chặn.

## 5. Điều khiển và chọn mục tiêu

### 5.1. Bảng điều khiển đề xuất

| Thao tác | Chức năng |
|---|---|
| W/A/S/D | Di chuyển 8 hướng; chuẩn hóa vector để đường chéo không nhanh hơn |
| Chuột trái lên quái | Chọn mục tiêu và yêu cầu thực hiện một đòn đánh thường |
| Chuột phải | Hủy ngắm skill; nếu không ngắm thì bỏ mục tiêu |
| Q | Bật/tắt chế độ ngắm skill chủ động |
| Chuột trái khi đang ngắm | Xác nhận dùng skill |
| Space | Lướt theo hướng WASD; nếu đứng yên thì theo hướng nhìn gần nhất |
| 1 / 2 | Uống bình HP / mana |
| E khi đứng trong vùng cổng | Mở lựa chọn chuyển phòng/cửa hàng |
| Esc | Hủy ngắm trước; nếu không ngắm thì mở/đóng pause hoặc hộp thoại hiện tại |

Phím là [ĐX]. Việc dùng E trong cổng giúp tránh chuyển cảnh do vô tình bước qua; cả hai lựa chọn cửa hàng/phòng sau vẫn được giữ.

### 5.2. Click-to-target được hiểu cụ thể thế nào?

**[YC — đã xác nhận] Mỗi click yêu cầu một đòn.** Click vào địch vừa chọn mục tiêu vừa yêu cầu đánh một lần. Đòn chỉ bắt đầu nếu mục tiêu còn sống, trong tầm, không bị tường chắn và nhân vật đã hết cooldown. Người chơi tự di chuyển bằng WASD; nhân vật không tự chạy đuổi target.

- Click nền trống bỏ target; click địch khác đổi target.
- Khi nhiều hitbox trùng nhau, chọn entity được vẽ trên cùng; dùng ID để phá hòa cho kết quả ổn định.
- Chỉ chọn được địch có thể nhìn thấy trong khung chơi. Click vào địch ngoài tầm hoặc bị tường chắn vẫn có thể hiện dấu chọn, nhưng không bắt đầu đòn; hiển thị lý do ngắn.
- Target chết hoặc đổi phòng thì xóa target; không tự chuyển sang địch khác.
- Đang ngắm skill thì tạm ngừng đánh thường, tránh click xác nhận gây đồng thời hai hành động.
- Đạn đánh thường của pháp sư bay theo hướng tới vị trí target ở lúc bắn. Đạn không tự uốn theo mục tiêu; click-to-target là hỗ trợ chọn hướng ban đầu, không bảo đảm trúng.
- Đòn cận chiến chỉ trúng target đã chọn, không tự quét toàn bộ quái xung quanh. Skill cận chiến có thể gây sát thương vùng.
- Click trên UI hoặc vùng viền đen của viewport không được truyền xuống chiến đấu.

Giữ chuột không tự lặp đòn. Click khi đang cooldown bị bỏ qua, không xếp hàng để tự đánh sau đó. Một lần nhấn chuột chỉ được tiêu thụ một lần, kể cả khi một frame có nhiều bước mô phỏng. Target còn được đánh dấu không có nghĩa là nhân vật sẽ tự đánh.

### 5.3. Thời điểm bắt đầu và trúng đòn

- Chỉ bắt đầu đánh thường khi target hợp lệ, nhân vật còn sống, không lướt/ngắm, và cooldown đã hết.
- Khi bắt đầu: đặt `nextAttackAt = simulationTime + 1 / attacksPerSecond`.
- Đấu sĩ có wind-up 0,10 giây; tại thời điểm chạm đòn kiểm tra lại khoảng cách và đường nhìn. Target đã né ra ngoài thì hụt, không hoàn cooldown.
- Pháp sư có wind-up 0,12 giây; lúc phóng đạn lấy hướng tới vị trí target hiện tại. Nếu target đã chết thì hủy viên đạn, cooldown vẫn giữ.
- Mỗi tick chỉ bắt đầu tối đa một đòn cho một entity; không bắn bù hàng loạt sau khi khựng hình.
- Lướt hủy wind-up và chế độ ngắm; đòn đã bắt đầu không được hoàn cooldown.

Wind-up 0,10/0,12 giây trên dành cho hai nhân vật người chơi. Quái/boss dùng thời gian báo đòn và nghỉ từ definition ở mục 4, không cộng chồng thêm wind-up của người chơi.

## 6. Chỉ số, sát thương và tài nguyên

### 6.1. Chỉ số khởi đầu đề xuất

| Chỉ số | Đấu sĩ | Pháp sư | Quy ước |
|---|---:|---:|---|
| HP tối đa | 120 | 85 | HP ≤0 là chết |
| Mana tối đa | 40 | 100 | Dùng cho skill chủ động |
| Stamina tối đa | 100 | 80 | Dùng cho lướt |
| Attack power cơ bản | 18 | 14 | Chưa cộng bonus vũ khí |
| Loại sát thương đánh thường | Vật lý | Phép | Độc lập với cách đánh gần/xa |
| Tốc chạy | 3,5 | 3,5 | Tile/giây |
| Tốc đánh | 1,6 | 1,8 | Lần/giây; interval = nghịch đảo |
| Tầm đánh thường | 1,4 | 7,0 | Khoảng cách giữa tâm hai entity |
| Giáp vật lý | 15 | 5 | Giảm sát thương vật lý |
| Kháng phép | 5 | 15 | Giảm sát thương phép |
| Crit rate | 0,10 | 0,10 | 10%; lưu dưới dạng xác suất 0–1 |
| Crit multiplier | 1,50 | 1,50 | Tổng sát thương khi crit = 150% |
| Hồi mana | 2 | 4 | Điểm/giây khi chiến đấu |
| Hồi stamina | 20 | 20 | Điểm/giây, bắt đầu sau 1 giây không tiêu stamina |

Không tự hồi HP. Đánh thường không tiêu mana hoặc stamina để người chơi không mất khả năng chiến đấu khi cạn tài nguyên.

`Stats` lưu chỉ số cơ bản; `Equipment` cung cấp modifier; `EffectiveStats` được tính lại khi đổi đồ. Không cộng modifier vào chỉ số gốc mỗi frame. Giá trị hiện tại như HP/mana nằm trong `Vitals`, tách khỏi giá trị tối đa.

Ràng buộc: HP/mana/stamina trong `[0, max]`; tốc đánh và tốc chạy >0; giáp/kháng ≥0; crit rate trong `[0,1]`; crit multiplier ≥1. Với bản đầu, chặn tốc đánh cuối ở 5 lần/giây để wind-up luôn ngắn hơn interval.

### 6.2. Công thức sát thương

```text
power        = baseAttackPower + equippedWeapon.attackBonus
rawDamage    = power × attackCoefficient
critical     = randomValue < critRate
beforeArmor  = rawDamage × (critical ? critMultiplier : 1)
defense      = (damageType == PHYSICAL) ? target.armor : target.magicResist
finalDamage  = max(1, round(beforeArmor × 100 / (100 + defense)))
```

Hệ số đánh thường bằng 1. Công thức này chỉ áp dụng cho **hit hợp lệ**. Nếu đòn hụt, bị tường chặn hoặc mục tiêu đang bất tử thì sát thương bằng 0; không áp dụng `max(1, ...)`.

Bảng quái/boss ở mục 4 ghi sát thương thô trước phòng thủ. Với các chiêu boss có sát thương cố định, definition cung cấp trực tiếp `rawDamage`; bỏ bước nhân power nhưng vẫn dùng chung bước crit/giáp. Không nhân thêm attack power của người chơi hoặc hệ số chapter lên số đã định riêng cho boss.

Ví dụ: power 18, không crit, mục tiêu có giáp 20 → `18 × 100 / 120 = 15`. Nếu crit ×1,5 → làm tròn 22,5 thành 23.

- Mỗi lần trúng một mục tiêu roll crit một lần; không roll lại theo frame. Đòn diện rộng roll riêng từng mục tiêu.
- Một đòn có `attackId`, lưu các target đã trúng để không gây nhiều hit do hitbox tồn tại nhiều frame.
- Không friendly fire. `Team.PLAYER` và `Team.ENEMY` xác định quan hệ gây sát thương.
- Người chơi có 0,25 giây miễn sát thương sau một hit hợp lệ; quái không có khoảng miễn sát thương này. Dấu nháy sprite báo rõ trạng thái.
- Khi nhiều va chạm cùng tick, xử lý theo thời điểm va chạm, sau đó theo ID ổn định. Một entity chết chỉ phát sự kiện chết một lần.
- Sát thương gây ra không tự làm gián đoạn chiêu boss. Bản đầu chưa có stun, knockback hoặc hệ thống trạng thái nguyên tố.

### 6.3. Lướt dùng stamina

- Space tiêu 25 stamina; cooldown 0,80 giây; lướt trong 0,18 giây ở tốc 9 tile/giây.
- 0,12 giây đầu miễn sát thương; phần còn lại có thể trúng đòn.
- Lướt dừng ở tường và không vượt ra ngoài phòng. Có thể xuyên thân quái theo quy tắc không va chạm cứng giữa nhân vật.
- Không đủ stamina/cooldown chưa xong thì không lướt và không trừ tài nguyên.
- Không đánh thường, dùng skill hoặc uống bình trong khi lướt. Có thể uống bình khi đang di chuyển bình thường.

### 6.4. Đồng hồ mô phỏng

Cooldown, hồi tài nguyên, AI và đạn dùng thời gian mô phỏng, không dùng đồng hồ hệ thống. Pause, cửa hàng, truyện, menu và hộp thoại cổng đóng băng các cơ chế này. Khi phòng đã hoàn tất, tài nguyên/cooldown cũng dừng; không dùng cửa hàng hoặc đứng ở cổng để hồi miễn phí.

Khi sang phòng cùng chapter: giữ HP/mana/stamina và cooldown còn lại. Khi sang chapter mới hoặc khôi phục checkpoint: bắt đầu với tài nguyên đầy và cooldown bằng 0 như đã ghi ở mục 3.4.

## 7. Skill và raycast

### 7.1. Bộ skill tối thiểu

| Nhân vật | Skill | Hình dạng và tác dụng | Chi phí / cooldown |
|---|---|---|---|
| Đấu sĩ | Trảm Tro | Quạt 90°, bán kính 2,2 tile; gây 1,8× power vật lý cho mỗi địch trong vùng và không bị tường che | 12 mana / 5 giây |
| Pháp sư | Mũi Lửa Khởi Nguyên | Đạn thẳng, bán kính 0,18 tile, tốc 12 tile/giây, tầm 9 tile; 2,0× power phép, dừng tại địch đầu tiên hoặc tường | 20 mana / 4 giây |

Đánh thường của pháp sư: đạn bán kính 0,10 tile, tốc 10 tile/giây, tầm 7 tile, hệ số 1. Không xuyên địch, không xuyên tường. Cả đánh thường lẫn skillshot đều dùng bộ kiểm tra va chạm đạn chung.

### 7.2. Trạng thái ngắm

```text
IDLE --Q--> AIMING --chuột trái đủ điều kiện--> CAST --> IDLE
               |--Q / chuột phải / Esc--> IDLE
```

Cooldown là timer độc lập với chế độ ngắm. Vì vậy có thể vào AIMING trong lúc cooldown còn chạy để xem tầm, nhưng chưa thể CAST.

- Trong AIMING vẫn được đi WASD; tâm hình xem trước đi theo nhân vật, hướng theo chuột.
- Hiển thị vùng ảnh hưởng, tầm tối đa, phần bị tường chặn; dùng màu riêng khi thiếu mana hoặc chưa hồi chiêu.
- Có thể xem tầm khi chưa đủ điều kiện dùng; click khi không hợp lệ chỉ báo lý do, không tiêu mana/cooldown.
- Hủy ngắm không tiêu tài nguyên. Xác nhận hợp lệ mới đồng thời trừ mana và đặt cooldown.
- Sau xác nhận, skill thực thi ngay; hướng được chốt tại thời điểm đó, lia chuột sau đó không đổi đường đạn.
- Tường chặn phía trước không làm thao tác dùng skill “không hợp lệ”: skill vẫn có thể bắn vào tường, preview phải cho thấy kết quả. Chi phí vẫn bị tiêu khi đã dùng.
- Không xếp hàng tự dùng skill khi cooldown hết. Một lần bấm chỉ tạo một lệnh.

### 7.3. Tọa độ chuột và vector

```text
mouseWorld = worldViewport.unproject(mouseScreen)
delta      = mouseWorld - castOrigin
direction  = normalize(delta)
endPoint   = castOrigin + direction × maxRange
```

Nếu `delta` gần 0, dùng hướng ngắm hợp lệ gần nhất; không chuẩn hóa vector 0. Dùng tọa độ world cho mọi tính toán gameplay, không dùng trực tiếp pixel chuột.

`Viewport.unproject` chuyển tọa độ màn hình sang world theo viewport và camera; viewport phải được cập nhật khi resize. Tham khảo [libGDX Viewports](https://libgdx.com/wiki/graphics/viewports).

### 7.4. Raycast và va chạm đạn là hai việc riêng

**Raycast khi ngắm:** tìm tường gần nhất trên đoạn từ điểm bắn đến tầm tối đa. Preview dừng ở điểm chặn; một phần đường phía sau có thể vẽ mờ. Với bản đầu, raycast chạy trên các hình chữ nhật tường của tilemap, không bắt buộc dùng Box2D.

**Khi đạn bay:** mỗi tick xét toàn bộ đoạn từ vị trí cũ đến vị trí mới. Tìm va chạm sớm nhất giữa tường và hitbox địch; chỉ xử lý vật cản đầu tiên. Nếu thời điểm trùng nhau trong sai số, ưu tiên tường. Kiểm tra một điểm ở cuối bước là không đủ vì đạn nhanh có thể xuyên vật cản.

- Đạn có bán kính: kiểm tra theo swept circle, hoặc segment với hình chữ nhật được nới theo bán kính đạn. Preview dùng cùng quy tắc độ dày để không báo đường trống mà đạn lại vướng mép tường.
- Tâm đạn xuất phát tại tâm nhân vật trong bản đầu; như vậy không xuất hiện phía bên kia một bức tường do offset nòng súng.
- Đạn bị trả pool khi trúng, hết tầm, ra ngoài map hoặc đổi phòng. Hết tầm tính theo tổng quãng đường, không chỉ khoảng cách tới vị trí người bắn hiện tại.
- Trảm Tro kiểm tra góc và bán kính với từng target, sau đó kiểm tra đoạn từ tâm người chơi tới tâm target không bị tường chặn.
- Khi dùng một thuật toán ray/segment chung cho preview, line of sight và đạn, kết quả cần thống nhất ở mép và góc tường.

## 8. Phòng, spawn và cổng dịch chuyển

### 8.1. Dữ liệu và khởi tạo phòng

`RoomDefinition` gồm: ID, chapter, loại phòng, map template, điểm vào, điểm cổng, danh sách quái và vị trí spawn, phần thưởng, `nextRoomId` hoặc `nextChapterId`.

Quy trình vào phòng:

1. Load và kiểm tra map/dữ liệu. Điểm vào, spawn và cổng phải nằm trên vùng đi được có đường nối với nhau.
2. Tạo đủ 6/7 quái thường hoặc đúng 1 boss, gán ID riêng. Không có wave tiếp theo.
3. Đặt người chơi ở điểm vào, xóa target/aim cũ; hiển thị đếm ngược 0,8 giây, chưa ai được đánh.
4. Đưa toàn bộ quái vào danh sách hoạt động cùng một tick, đặt `spawnCompleted = true`, chuyển sang ACTIVE.

Spawn cách điểm vào ít nhất 3 tile, không chồng tường hoặc trùng hitbox ban đầu. Nếu map không đủ chỗ hoặc thiếu loại quái: báo lỗi dữ liệu; không cho chạy một phòng thiếu quái rồi chờ vô hạn.

### 8.2. Trạng thái phòng

```mermaid
stateDiagram-v2
    [*] --> LOADING
    LOADING --> ACTIVE: dữ liệu hợp lệ, spawn xong
    ACTIVE --> CLEARED: mọi địch đã chết và người chơi còn sống
    ACTIVE --> FAILED: người chơi chết
    CLEARED --> PORTAL_READY: phòng thường
    CLEARED --> STORY: phòng boss
    STORY --> PORTAL_READY: còn chapter
    STORY --> VICTORY: boss cuối
    PORTAL_READY --> TRANSITIONING: xác nhận đi tiếp hoặc cửa hàng
    TRANSITIONING --> DISPOSED
    FAILED --> DISPOSED
    VICTORY --> DISPOSED
```

Hộp thoại lựa chọn cổng là overlay; việc hủy hộp thoại giữ `PORTAL_READY`, không tạo lại phòng/cổng.

### 8.3. Điều kiện hoàn tất phòng

Không suy ra hoàn tất từ “danh sách enemy đang rỗng”, vì trước lúc spawn danh sách cũng rỗng. Điều kiện cần đồng thời:

```text
room.state == ACTIVE
room.spawnCompleted == true
room.expectedEnemyCount > 0
room.defeatedEnemyIds.size == room.expectedEnemyCount
player.hp > 0
```

`expectedEnemyCount` bằng số địch đã cấu hình và được tạo thành công. `defeatedEnemyIds` là tập ID, chỉ thêm khi nhận sự kiện chết hợp lệ của địch thuộc đúng phòng hiện tại. Quái chết hai lần, projectile hết hạn, hoặc entity bị unload không được tăng bộ đếm.

Thứ tự xử lý thống nhất, thay cho cơ chế dồn toàn bộ vàng quái tới lúc clear của bản cũ:

1. Nhận death event đúng `roomInstanceId`, enemy ID thuộc phòng ACTIVE và chưa ghi nhận; đưa vào tập ID chết và hàng đợi thưởng của tick hiện tại.
2. Áp dụng hết damage trong tick. Nếu người chơi chết thì chuyển FAILED, không mở truyện/thưởng boss/cổng; retry hoàn nguyên phần session chưa lưu.
3. Nếu người chơi còn sống, cấp vàng và Mảnh Hồn của từng death event mới đúng một lần vào session ngay tick đó; phát thông báo cho HUD/hiệu ứng. Mảnh Hồn này chưa phải số dư tiêu được trong menu.
4. Nếu đủ điều kiện clear: đổi CLEARED trước, dọn đạn/hazard, cấp bonus vàng clear phòng thường một lần. Không cộng lại vàng/Mảnh Hồn đã cấp theo mob và không phát vật phẩm.
5. Phòng thường ghi ID clear, mở shop nếu đủ R1/R2 rồi chuẩn bị một cổng. Boss lưu mở khóa truyện rồi đi theo luồng truyện/cổng/thắng cuối.

Hiệu ứng tài nguyên bay về HUD chỉ biểu diễn kết quả, không cấp tiền khi animation kết thúc. Chuyển cảnh sớm, tắt animation hoặc nhận callback lặp không làm thay số dư. Không có entity loot phải đi nhặt.

Phòng hoàn tất xóa đạn và vùng gây sát thương còn lại, bảo đảm người chơi không chết trong lúc đọc truyện hoặc mở lựa chọn cổng.

Trong nhánh phòng thường, ghi nhận ID phòng vào `CampaignSession.clearedNormalRoomIds` một lần trước khi tạo cổng. Cổng đọc `shopUnlocked` từ tiến trình chapter để R2 vừa clear là đã cho phép ghé shop; mở/đóng hộp thoại không thay đổi bộ đếm.

### 8.4. Object Pool cho cổng — [YC]

`PortalService` sở hữu một `Pool<Portal>` sống suốt phiên ứng dụng; đổi phòng không tạo pool mới. `Portal` triển khai `Pool.Poolable`.

Vòng đời:

1. Phòng hoàn tất, cổng chưa tồn tại: `obtain()` một object.
2. Khởi tạo `roomId`, vị trí, đích, trạng thái active và timer animation.
3. Vẽ cổng; khi người chơi ở vùng tương tác và bấm E thì mở lựa chọn.
4. Chỉ khi đã xác nhận chuyển cảnh: sao chép đích sang `TransitionContext`, xóa cổng khỏi world rồi `free()` đúng một lần.
5. `reset()` xóa đích, room ID, active flag, vị trí, timer và mọi callback/tham chiếu tạm. Texture dùng chung không bị dispose ở đây.

Mỗi world chỉ cho **tối đa một cổng đang hoạt động**. Giới hạn này do `PortalService` và trạng thái phòng bảo đảm; tham số `max` của pool chỉ giới hạn số object nhàn rỗi giữ lại, không tự giới hạn số đang hoạt động.

Khởi tạo sẵn 1 portal là đủ. Pool cổng phục vụ yêu cầu OOP; lợi ích hiệu năng rõ hơn ở `Pool<Projectile>`, cũng nên dùng cho đạn. Sau khi trả pool, không giữ reference cổng trong UI hoặc transition context.

libGDX cung cấp `Pool`, `Poolable`, `obtain/free`; `free()` gọi `reset()` với object Poolable. Tham khảo [libGDX Memory management](https://libgdx.com/wiki/articles/memory-management).

### 8.5. Chuyển phòng qua cửa hàng

`TransitionContext` là dữ liệu độc lập gồm `campaignId`, `sourceRoomId`, `sourceChapterId`, `nextRoomId`, `destinationChapterId`. Shop dùng danh mục/tồn kho của `sourceChapterId`; `nextRoomId` luôn giữ đúng đích sau khi mua. Không giữ nguyên một object Portal đã có thể được tái sử dụng.

- Khi cửa hàng còn khóa, nút cửa hàng bị vô hiệu và ghi “Hoàn tất 2 phòng đầu của chapter để mở cửa hàng”; nút phòng sau vẫn dùng được. Ngay sau khi clear R2, nút shop được bật.
- Khi đã mở, người chơi chọn một trong hai đích. Nút bị khóa ngay khi lệnh chuyển được chấp nhận để double-click không chuyển hai phòng.
- Chọn cửa hàng: dỡ phòng chiến đấu cũ nhưng giữ tiến trình và tồn kho chapter nguồn; mở shop với `nextRoomId` đã giữ sẵn. Rời cửa hàng đi qua cùng logic chuyển tiếp như chọn đi thẳng.
- Chọn đi thẳng: dỡ phòng cũ, dùng `nextRoomId`. Nếu đích vẫn cùng chapter thì giữ tiến trình/tồn kho; nếu khác chapter thì khởi tạo chapter mới và lưu checkpoint trước khi vào phòng đích.
- Không trở lại phòng đã clear; không nhận lại thưởng, không spawn lại quái.
- Sau boss không phải cuối: ghé shop vẫn thuộc chapter cũ. Chỉ khóa shop, khởi tạo tồn kho và chụp checkpoint của chapter mới sau khi kết thúc lần ghé đó; không làm mất lựa chọn shop vì reset chapter quá sớm.

## 9. Phần thưởng, trang bị và cửa hàng

### 9.1. Nguồn tài nguyên và thời điểm tiếp cận shop

| Nguồn | Phần thưởng đề xuất |
|---|---|
| Bắt đầu chiến dịch | Kiếm Đồng hoặc Trượng Đồng đúng nhân vật, Giáp Đồng, 0 vàng, 2 bình HP, 2 bình mana |
| Mỗi quái thường bị hạ | [ĐX] 8 vàng + 1 Mảnh Hồn, tự cộng sau xác nhận death hợp lệ trong tick |
| Hoàn tất phòng thường | [ĐX] Thêm 10 vàng; không tặng bình/trang bị |
| Mỗi boss hợp lệ | [ĐX] 80 vàng + 10 Mảnh Hồn; không tặng trang bị, bình hoặc vàng bù đồ thưởng |
| Boss cuối | Nhận tài nguyên một lần, mở truyện kết, thắng và chốt phần Mảnh Hồn chưa lưu vào profile |
| Bắt đầu chapter mới | Hồi đầy tài nguyên như chính sách checkpoint |

Với số đề xuất: mỗi chapter cho `20 × 8 + 3 × 10 + 80 = 270` vàng và `20 × 1 + 10 = 30` Mảnh Hồn trước chi tiêu. Sau R2 chapter 1 có 124 vàng, đủ mua Giáp Bạc 120 hoặc bình. Vàng mang sang là số thực tế sau mua; Mảnh Hồn đang kiếm chỉ được chốt khi ghi đầu chapter tiếp hoặc thắng cuối. Không còn +40 vàng bù đồ boss. Ba chapter cho 90 Mảnh Hồn trước nâng cấp nếu hoàn tất và chốt đầy đủ.

**[YC]** Mob/boss không rơi vật phẩm; đồ ngoài bộ khởi đầu chỉ mua bằng vàng. HUD phát hiệu ứng vàng/Mảnh Hồn từ vị trí địch về bộ đếm khi có sự kiện thưởng đã xác thực. D giữ tập death/reward ID để không cấp lại; E chỉ vẽ hiệu ứng. Số dư vẫn đúng nếu hiệu ứng bị bỏ qua. Chết/quay menu giữa chapter bỏ tài nguyên tạm theo checkpoint, không giữ để farm.

### 9.2. Trang bị và bình

- Một slot vũ khí, một slot giáp, hai bộ đếm bình. Chưa có túi đồ dạng ô, độ bền hay bán lại.
- Đấu sĩ dùng kiếm, pháp sư dùng trượng; giáp dùng chung. Loại sát thương do đòn quyết định, không suy từ tên item.
- Bốn bậc đã chốt: Đồng < Bạc < Vàng < Kim cương. Vũ khí đúng nhân vật và Giáp Đồng được trang bị sẵn khi bắt đầu chiến dịch; không bán bậc Đồng. Shop bán ba bậc còn lại.
- Bonus vũ khí cộng vào attack power cơ bản, không phải tổng sát thương. Vũ khí Đồng có bonus 0. Giáp Đồng cộng riêng +3 giáp/+2 kháng phép theo đề xuất; không ghi đè chống chịu cơ bản của nhân vật.
- Có thể mua thẳng bậc cao nếu đủ vàng, không cần mua lần lượt; chỉ cho mua trang bị có bậc cao hơn món đang dùng. Không cộng tốc đánh theo item trong danh mục này.
- Khi đổi trang bị, bỏ modifier của món cũ rồi áp dụng món mới; không giữ cộng dồn các món từng mua.
- Bình HP hồi 40 HP; bình mana hồi 40 mana; không vượt tối đa.
- Mỗi loại tối đa 3 bình. Shop từ chối mua khi đã đầy; không có bình miễn phí từ mob/phòng/boss. Hai bình mỗi loại lúc tạo chiến dịch là bộ khởi đầu, không phải loot.
- Uống bình chỉ trong phòng ACTIVE, nhân vật còn sống và không lướt; cooldown dùng chung 1 giây. Không tiêu bình khi thanh tương ứng đã đầy.
- Không dùng bình trong shop, truyện hoặc menu. Shop không tự hồi HP/mana và không reset cooldown.

### 9.3. Danh mục cửa hàng

| Mặt hàng | Giá | Hiệu ứng | Tồn kho ban đầu mỗi chapter |
|---|---:|---|---:|
| Kiếm Bạc / Trượng Bạc | 180 | Attack bonus +6 | 1 món phù hợp nhân vật |
| Kiếm Vàng / Trượng Vàng | 340 | Attack bonus +12 | 1 món phù hợp nhân vật |
| Kiếm Kim cương / Trượng Kim cương | 520 | Attack bonus +18 | 1 món phù hợp nhân vật |
| Giáp Bạc | 120 | Giáp +7, kháng phép +4 | 1 |
| Giáp Vàng | 260 | Giáp +12, kháng phép +7 | 1 |
| Giáp Kim cương | 420 | Giáp +18, kháng phép +10 | 1 |
| Bình HP | 35 | Thêm 1 bình | 4 |
| Bình mana | 30 | Thêm 1 bình | 4 |

**[ĐX]** Giá/chỉ số giữ làm điểm khởi đầu để playtest lại sau khi bỏ đồ/bình thưởng. Có 124 vàng sau R2: Giáp Bạc 120 hoặc hồi phục, không đủ cả hai. Nếu không chi, sau R3 có 190 để mua vũ khí Bạc 180; sau boss đầu có 270, không có đồ Bạc tự cấp. Đầu chapter 3 có tối đa 540 vàng trước chi; trước boss cuối có 730, không đủ cả vũ khí/giáp Kim cương 940. Cần kiểm tra khả năng vượt boss đầu bằng đồ Đồng, lựa chọn mua vũ khí so với bình và tác động nâng cấp vĩnh viễn; chưa tuyên bố giá đã cân bằng. Chi tiết tại `Pyralis/docs/item-balance.md`. `assets/data/items.json` và tool demo đang là snapshot cũ có đồ boss, phải di trú ở phase E3, chưa sửa trong đợt chỉ lập kế hoạch này.

Shop bốn cột × hai hàng, hiển thị cả 8 món, không cần cuộn ở 1280×720: hàng 1 vũ khí Bạc/Vàng/Kim cương + bình HP; hàng 2 giáp Bạc/Vàng/Kim cương + bình MP. Đấu sĩ chỉ thấy/mua kiếm, pháp sư chỉ thấy/mua trượng; service cũng kiểm tra class, không chỉ ẩn nút. Đồ Đồng không nằm trong danh sách bán.

Danh mục và tồn kho được khởi tạo cho từng chapter; bản đầu dùng chung danh mục ở cả ba chapter để giảm lượng nội dung. Không reroll/restock khi đi qua cổng trong cùng chapter hoặc đóng/mở UI. Sang chapter mới tạo tồn kho mới nhưng phải clear hai phòng đầu mới truy cập được. Thử lại chapter phục hồi tồn kho từ checkpoint cùng với ví, đồ và bộ đếm phòng; không chỉ hoàn lại riêng tồn kho.

### 9.4. Giao dịch

`ShopService.tryBuy(itemId)` kiểm tra trong một thao tác:

1. Shop của `sourceChapterId` đã mở và người chơi đang ở shop đó; không lấy cờ unlock của chapter đích để cho phép giao dịch.
2. Item hợp lệ với nhân vật, có trong danh mục bán (bậc 2–4 hoặc bình), còn tồn, đủ tiền, còn chỗ chứa nếu là bình. Trang bị phải cao bậc hơn món đang dùng; không bắt buộc sở hữu bậc liền trước.
3. Nếu đổi trang bị: hiển thị món cũ/mới; người chơi xác nhận trước khi ghi nhận mua.
4. Thành công mới trừ vàng, giảm tồn và thêm/thay item. Thất bại không thay đổi bất cứ giá trị nào.

Click liên tiếp không được mua vượt tồn kho hoặc làm vàng âm. Mua trang bị thứ hai vẫn thay slot và bỏ món cũ; không hoàn tiền. UI cần nói rõ điều này trước nút xác nhận.

### 9.5. Mảnh Hồn và nâng cấp vĩnh viễn — [YC]

- Không có level nhân vật/XP. Hai class đều mở sẵn; một ví Mảnh Hồn đã lưu dùng chung, nhưng mỗi class giữ riêng 4 bậc nâng: HP tối đa, attack power, mana tối đa, sát thương skill. Mỗi mục từ 0 tới 3; không có cây skill hay skill mới.
- Chỉ nâng tại menu chính → chọn class → Chỉ số & Kỹ năng. Không nâng trong pause, item shop hoặc overlay chuyển chapter. Việc chọn class để nâng không đổi class của chiến dịch đang lưu.
- Bảng hiển thị toàn bộ chỉ số/skill; bốn mục có nút nâng, bậc hiện tại, giá trị trước/sau, giá Mảnh Hồn; các mục còn lại chỉ xem. Nút khóa khi thiếu Mảnh Hồn hoặc bậc 3, giá được service kiểm tra lại.
- Trong trận, HUD có thể hiện tổng đang có kèm phần chưa lưu. Ở menu chỉ có số đã lưu để tiêu. Về menu/thoát giữa chapter bỏ phần tạm như khôi phục checkpoint, không chốt tiền chỉ vì mở menu.
- Tạo checkpoint chapter mới chốt Mảnh Hồn tạm đúng một lần cùng profile/checkpoint. Thắng cuối cũng chốt đúng một lần. Chỉ lưu mở khóa truyện không được chốt Mảnh Hồn/tiến trình chiến đấu giữa chapter.
- Giao dịch nâng trong menu lưu đồng thời số dư đã trừ và bậc của class đó. Nếu đang có checkpoint của class được nâng, cập nhật vitals đầy theo max mới nhưng giữ nguyên room đầu, vàng/đồ/stock/tập phòng đầu checkpoint; không lấy trạng thái giữa chapter làm checkpoint. Thất bại lưu không áp nửa giao dịch hoặc báo mua thành công.
- Retry/Continue dùng profile nâng cấp mới nhất, không nạp đè bậc nâng hoặc ví đã tiêu từ snapshot cũ. Chơi mới đặt lại vàng/đồ/bình/tiến trình chiến dịch nhưng giữ ví Mảnh Hồn đã lưu, bậc nâng và truyện.
- B tính chỉ số hiệu lực từ base + bonus nâng của class + trang bị một lần; không cộng lại mỗi frame. Skill giữ animation/pattern/tầm/mana/cooldown, bậc nâng chỉ tác động hệ số damage; mọi hit vẫn qua DamageCalculator chung.

| Mục nâng | Mức tăng mỗi bậc [ĐX] | Giá bậc 1 / 2 / 3 [ĐX] |
|---|---|---|
| HP tối đa | +5 HP | 10 / 20 / 30 Mảnh Hồn |
| Attack power | +1 | 10 / 20 / 30 |
| Mana tối đa | +5 mana | 10 / 20 / 30 |
| Sát thương skill | +10% hệ số gốc, cộng tuyến tính; bậc 3 = +30% | 20 / 40 / 60 |

Ví dụ [ĐX]: Trảm Tro gốc 1,8×power, bậc 3 dùng 1,8×1,30 = 2,34×power, không nhân 1,1 lặp ba lần. Nâng power cũng tác động skill theo công thức sẵn có, nên cần playtest tác động kết hợp. Các mức tăng/giá và nguồn thu Mảnh Hồn đều chưa đóng băng.

## 10. Bản đồ, camera và va chạm

### 10.1. Định dạng map

**[YC]** Tile 32×32 pixel, `1 world unit = 1 tile`; camera đi theo, không ép toàn phòng vào một màn hình. **[ĐX]** Giữ Tiled `.tmx` trực giao hữu hạn; kích thước thử ban đầu thường khoảng 32×20, boss 36×24 tile, chưa chốt tọa độ/kích thước cuối.

Hai mẫu thường đã chốt theo ảnh: `normal-l-pairs` gồm hai cụm chữ L đối diện; `normal-four-bars` gồm bốn đoạn tường ngắn bao quanh khoảng trống giữa. Tường dày 1 tile, lối chính tối thiểu 2 tile, mọi vùng spawn/cổng nối được; không tạo túi kín. Boss dùng `boss-open`: không vật cản/tường bên trong, vẫn có biên ngoài kín chặn entity/đạn. Chỉ trang trí không collision trong vùng boss.

Ảnh tham khảo lưu tại `Pyralis/art/source/rooms/reference-layout-01.png` và `reference-layout-02.png`, không dùng trực tiếp làm texture. A hỗ trợ tiles/map loader/collision, C dựng/duyệt layout và navigation, E bảo đảm HUD/đạn/báo đòn dễ nhìn. Bộ tile dự kiến gọn: nền ít chi tiết, tường ngang/dọc, góc, đầu mút; nền tối hơn entity/đạn. Tọa độ spawn phải xét hitbox, không chỉ điểm tâm.

Các layer/object bắt buộc:

| Tên | Công dụng |
|---|---|
| `ground` | Nền đi được |
| `walls` | Ô tường chặn di chuyển, đường ngắm và đạn |
| `decoration` | Trang trí không ảnh hưởng gameplay |
| `player_spawn` | Một điểm xuất hiện người chơi |
| `enemy_spawns` | Các điểm có ID để dữ liệu phòng tham chiếu |
| `portal_spawn` | Một điểm cổng có thể tiếp cận từ vùng chiến đấu |

Không tự đổi quy tắc collision theo sprite trang trí. Kiểm tra kết nối từ điểm vào tới spawn/cổng bằng dữ liệu `walls`. Các cửa sổ hay tường “chỉ chặn đạn” để phần mở rộng, tránh nhiều loại mask ngay từ đầu.

libGDX có `TmxMapLoader` và `OrthogonalTiledMapRenderer`; dùng unit scale `1/32f` khi tile 32 pixel tương ứng 1 world unit. Tham khảo [libGDX Tile maps](https://libgdx.com/wiki/graphics/2d/tile-maps).

### 10.2. Camera — [YC] chỉ đi theo nhân vật

- `OrthographicCamera` bám vị trí người chơi, giới hạn trong biên map; nếu map nhỏ hơn khung nhìn thì căn giữa trục đó.
- Dùng world `FitViewport(20, 11.25)` và cửa sổ khởi đầu 1280×720. HUD dùng viewport riêng để không trôi theo camera.
- Vùng nhìn được cập nhật sau khi xử lý di chuyển; khung vẽ và phép đổi tọa độ chuột phải dùng cùng camera đã cập nhật.
- Ngoài khung camera chỉ bỏ vẽ các sprite không thấy; không dừng AI, đạn hay logic đếm quái.
- Không có fog of war, bán kính nhìn hoặc vùng bản đồ chưa khám phá trong bản chính.
- Texture pixel dùng lọc `Nearest`. Pixel-perfect khi resize là bước hoàn thiện hình ảnh, không làm tròn vị trí vật lý khiến di chuyển bị giật.

Vì phòng có thể lớn hơn khung nhìn, HUD có thể hiện mũi tên ở mép màn hình tới quái còn sống gần nhất khi không thấy quái nào. Đây là [ĐX] nhỏ để người chơi không phải tìm địch cuối trong phòng đã gần hoàn tất.

### 10.3. Hitbox và va chạm

- Tỉ lệ ban đầu đã chốt để thử: hitbox người chơi/quái thường 0,6×0,6 tile, boss 1,2×1,2 tile. Sprite độc lập hitbox: người chơi/mob ô 64×64, boss ô 96×96. Ở tỉ lệ nguồn 32 px/tile, toàn ô lần lượt là 2×2 và 3×3 tile; vùng alpha trống/kiếm/mũ không nới hitbox. Điểm neo chân lấy từ JSON, hitbox quanh phần chân/thân dưới; B/C thống nhất cùng tọa độ entity với A.
- Di chuyển thường có thể tách trục X rồi Y để trượt dọc tường. Không chỉ xét tâm; toàn bộ hitbox phải nằm ngoài tường.
- Lướt và projectile dùng kiểm tra quét đoạn liên tục để không xuyên tường ở tốc cao hoặc khi frame chậm.
- Tọa độ trong TMX được chuyển sang world một lần lúc load, thống nhất trục Y; không đảo Y rải rác trong nhiều hệ thống.
- Map renderer và world renderer dùng cùng unit scale. Việc đổi sprite sau này không làm đổi tầm đánh theo pixel ảnh.

## 11. Mở khóa và trình bày cốt truyện

Mỗi boss gắn một `storyId`. Khi boss bị hạ hợp lệ, ghi ID vào tập `unlockedStoryIds` trong profile trước khi trình bày. Bỏ qua đoạn truyện vẫn giữ mở khóa; xem lại trong nhật ký không cấp thưởng.

| ID đề xuất | Nội dung cần truyền đạt | Gợi ý hình thức |
|---|---|---|
| `memory_01` | Người lính canh vẫn bảo vệ nơi không còn ai sống; lời thề đã trở thành xiềng xích | Đoạn ngắn |
| `memory_02` | Nhà vua dùng Ngọn Lửa để níu giữ linh hồn; hành động cứu rỗi biến thành giam cầm | Đoạn ngắn hoặc cuộn |
| `memory_03` | Người chơi chấm dứt vòng lặp; ngọn lửa không dựng lại Pyralis mà mở đường cho đời sống mới | Cuộn kết thúc |

Đây là outline để nhóm viết lời văn, chưa phải lời thoại chính thức. Tên tiếng Việt và nội dung gốc trong file truyện được giữ làm cơ sở.

**Quy tắc ngắn/dài:** sau khi áp dụng font và xuống dòng, nếu toàn bộ nội dung vừa vùng đọc thì hiển thị tĩnh. Nếu cao hơn vùng đọc thì chạy chữ từ dưới lên, tốc khởi điểm 24 pixel UI/giây. Không dùng một ngưỡng số ký tự cố định vì độ dài hiển thị thay đổi theo font và kích thước cửa sổ.

- Có nút Tiếp tục/Bỏ qua; bản cuộn có Tạm dừng và cho cuộn tay khi xem lại.
- Gameplay dừng hoàn toàn khi đọc truyện. Click đóng truyện không được lọt xuống thành một đòn đánh.
- Lần đánh lại boss có thể chỉ hiện “Ký ức đã mở” cùng nút xem lại, tránh ép đọc lặp. Boss vẫn cấp thưởng đúng một lần trong lần thử chapter đó.
- Font phải có đầy đủ dấu tiếng Việt; kiểm tra trực tiếp với các tên và đoạn truyện trong game.

## 12. Nền tảng kỹ thuật và cấu trúc project

### 12.1. Lựa chọn kỹ thuật

| Thành phần | Chọn cho bản chính | Lý do |
|---|---|---|
| Java | JDK 21, language level 21 | Một phiên bản thống nhất cho cả nhóm và desktop |
| Framework | libGDX 1.14.2 | Bản ổn định được tài liệu chính thức ghi nhận lúc soạn spec |
| Backend | LWJGL3, chỉ desktop | Khớp điều khiển WASD/chuột và thời hạn |
| Khởi tạo | gdx-liftoff | Sinh cấu hình core + lwjgl3 |
| Build | Gradle Wrapper được generator sinh và commit vào repo | Mọi người dùng cùng bản; không phụ thuộc Gradle global |
| Map | Tiled TMX hữu hạn | Dễ chia việc thiết kế phòng |
| Va chạm | Hitbox + hình học 2D trên tilemap | Đủ cho tường, melee và đạn; chưa cần Box2D |
| UI chức năng | Scene2D UI | Menu, HUD, shop, truyện dùng cùng hệ thống |
| Lưu dữ liệu | JSON local, có schema version | Đơn giản, dễ kiểm tra và demo |
| Test logic | JUnit Jupiter | Chạy công thức, tiến trình và giao dịch không cần mở cửa sổ |

Phiên bản libGDX và cách sinh project: [Creating a Project](https://libgdx.com/wiki/start/project-generation). Gợi ý JDK 21 cho desktop đóng gói có trong [gdx-liftoff README](https://github.com/libgdx/gdx-liftoff/blob/master/README.md). Gradle hỗ trợ chạy bằng Java 21 từ 8.5; khi sinh project, chốt và ghi lại phiên bản Wrapper thực tế, không tự nâng giữa đồ án. Xem [Gradle Compatibility Matrix](https://docs.gradle.org/current/userguide/compatibility.html).

Không thêm Ashley/ECS hoặc một framework kiến trúc khác trong bản đầu. libGDX đã có toán vector, pool, input, map và quản lý asset; phần tự viết tập trung vào luật game. Logic model có thể dùng các lớp toán học không phụ thuộc OpenGL, nhưng không gọi trực tiếp `Gdx.input`, tải texture hoặc ghi file từ entity.

### 12.2. Cấu trúc thư mục đề xuất

```text
pyralis/
  build.gradle
  settings.gradle
  gradle.properties
  gradlew
  gradlew.bat
  gradle/wrapper/
  core/
    src/main/java/.../pyralis/
      GameApp.java
      model/          # Entity, Stats, Vitals, Equipment, định nghĩa dữ liệu
      combat/         # Targeting, DamageCalculator, Skill, Projectile
      controller/     # PlayerController, MobController, BossController
      world/          # Room, collision, navigation, PortalService
      progression/    # CampaignSession, checkpoint, rewards, story unlock
      shop/           # Catalog, stock, ShopService
      persistence/    # SaveRepository và JSON DTO
      presentation/   # Screen, renderer, HUD, input adapter, âm thanh
    src/test/java/.../pyralis/
  lwjgl3/
    src/main/java/.../pyralis/lwjgl3/Lwjgl3Launcher.java
  assets/
    maps/
    textures/
    audio/
    fonts/
    data/             # characters, enemies, bosses, rooms, items, chapters
    stories/
  docs/
    spec.md
    uml/
    test-results.md
    credits.md
```

Cây trên là cấu trúc mục tiêu. Nếu generator dùng source directory khác, thống nhất source set hoặc giữ đường dẫn sinh sẵn; không tạo song song hai thư mục source mà Gradle chỉ compile một thư mục.

### 12.3. Build và đóng gói

Lệnh chuẩn trên Windows, sau khi đã sinh project:

```powershell
.\gradlew.bat :lwjgl3:run
.\gradlew.bat :core:test
.\gradlew.bat build
```

Tuần 1 phải chạy được các lệnh này trên máy cả 5 thành viên. Bản nộp cần một gói desktop chạy được ngoài IDE, có README nêu phiên bản Java hoặc có runtime kèm theo. Tên task đóng gói phụ thuộc template Liftoff đã chọn, xác nhận bằng `gradlew tasks` ở tuần 1; không đợi tuần cuối mới kiểm tra.

## 13. Thiết kế class OOP

### 13.1. Hai trục phân loại độc lập

**Phương thức tấn công:** `MELEE` / `RANGED`.

**Loại sát thương:** `PHYSICAL` / `MAGICAL`.

Một đòn tầm xa vẫn có thể là vật lý; skill của boss thiên cận chiến vẫn có thể phóng đạn phép. Không dùng tên class `RangedEntity` để mặc định mọi sát thương của nó là phép.

**Khuyến nghị sau rà soát 23/10/2026: giữ hai loại sát thương, dùng chung cách xử lý.** Hai loại không đòi hỏi hai hệ thống chiến đấu riêng; phần cần kiểm soát thêm chủ yếu là dữ liệu giáp/kháng phép, cân bằng và test chọn đúng chỉ số phòng thủ.

| Đòn | Cách đánh trúng | Loại sát thương | Phòng thủ dùng để giảm |
|---|---|---|---|
| Đấu sĩ chém thường | Cận chiến | Vật lý | Giáp vật lý |
| Cung Thủ Tàn bắn tên | Tầm xa | Vật lý | Giáp vật lý |
| Pháp sư bắn thường | Tầm xa | Phép | Kháng phép |

Giới hạn triển khai để giữ logic gọn:

- Dùng `enum DamageType { PHYSICAL, MAGICAL }` cho hai giá trị cố định; enum phục vụ chính loại phân loại hữu hạn này trong Java. Tham khảo [Oracle — Enum Types](https://docs.oracle.com/javase/tutorial/java/javaOO/enum.html).
- Loại damage thuộc **từng đòn/skill/projectile**, được truyền cùng `rawDamage` vào `DamageCalculator`; không suy loại damage từ class của attacker hoặc từ việc có dùng mana hay không.
- Dùng một luồng: kiểm tra hit hợp lệ → tính damage thô → crit → chọn giáp/kháng theo type → giảm damage → trừ HP một lần. Công thức vẫn là mục 6.2; `DamageCalculator` tính kết quả, `CombatEntity.receiveDamage` mới sửa HP.
- Giữ một `attackPower` cho mỗi entity và modifier vũ khí hiện có. Chưa tách thêm một cặp chỉ số công vật lý/công phép, chưa thêm xuyên giáp, xuyên kháng, kháng nguyên tố hoặc một hit chứa hai loại damage.
- Không tạo thêm cây `PhysicalEntity`/`MagicalEntity`, không nhân đôi hàm gây damage cho Fighter và Mage. Melee/ranged chỉ khác cách tạo và kiểm tra hit; cả hai gọi cùng bước xử lý damage.
- Với cùng damage thô 18 và target có giáp 20, kháng phép 50: đòn vật lý gây 15, đòn phép gây 12. Test phải kiểm tra cả hai trên cùng target để phát hiện nhầm chỉ số.

Nếu nhóm cần giảm cả việc cân bằng trang bị, phương án tối giản hơn là một loại damage và một chỉ số phòng thủ chung; khác biệt nhân vật vẫn có thể đến từ tầm đánh và skill. Phương án đó chưa áp dụng: bản hiện tại giữ vật lý/phép theo thiết kế nhân vật đã có, đồng thời giới hạn logic như trên.

Để giữ yêu cầu chia entity theo cách tấn công, có hai abstract class `MeleeEntity` và `RangedEntity`, phân loại theo **đánh thường**. Skill được gắn bằng composition, nên boss có thể có bộ chiêu hỗn hợp mà không cần đa kế thừa.

```mermaid
classDiagram
    class Entity {
        <<abstract>>
        -long id
        -Position position
        -Bounds hitbox
    }
    class CombatEntity {
        <<abstract>>
        -Stats baseStats
        -Vitals vitals
        -Team team
        +tryBasicAttack(context, target)
        +receiveDamage(result)
    }
    class MeleeEntity {
        <<abstract>>
        +tryBasicAttack(context, target)
    }
    class RangedEntity {
        <<abstract>>
        +tryBasicAttack(context, target)
    }
    class Skill {
        <<interface>>
        +getPreview(context, aim)
        +tryCast(context, aim)
    }
    class EntityController {
        <<interface>>
        +update(context, delta)
    }
    Entity <|-- CombatEntity
    Entity <|-- Projectile
    Entity <|-- Portal
    CombatEntity <|-- MeleeEntity
    CombatEntity <|-- RangedEntity
    MeleeEntity <|-- Fighter
    MeleeEntity <|-- MeleeMob
    MeleeEntity <|-- WardenBoss
    RangedEntity <|-- Mage
    RangedEntity <|-- RangedMob
    RangedEntity <|-- PriestBoss
    RangedEntity <|-- OldKingBoss
    CombatEntity *-- Vitals
    CombatEntity *-- Equipment
    CombatEntity o-- Skill
    CombatEntity *-- EntityController
    EntityController <|.. PlayerController
    EntityController <|.. MobController
    EntityController <|.. BossController
    Skill <|.. ConeSlashSkill
    Skill <|.. ProjectileSkill
```

`Cung Thủ Tàn` và `Tu Sĩ Lạc Hồn` có thể cùng là `RangedMob` với definition khác nhau. Không cần tạo subclass mới chỉ vì đổi tên, màu hoặc chỉ số.

`BossController` dùng chung cơ chế phase/lịch chiêu. Vai trò boss nằm trong dữ liệu `role=BOSS`; không cần thêm một superclass `Boss` khiến cây kế thừa xung đột với gần/xa. `PlayerSession` giữ entity đang điều khiển cùng trạng thái chơi; không tạo thêm một cây `Player → Fighter/Mage` trùng trách nhiệm.

`CampaignSession` sở hữu `PlayerSession`; `RoomSession` chỉ mượn người chơi để cập nhật và sở hữu các địch của phòng. Đổi phòng giữ entity người chơi cùng trang bị/tài nguyên; retry chapter tạo trạng thái người chơi mới từ DTO checkpoint. Không dispose người chơi cùng với địch khi chỉ chuyển phòng.

### 13.2. Trách nhiệm chính

| Class / nhóm | Sở hữu và thực hiện | Không phụ trách |
|---|---|---|
| `GameApp` | Asset dùng chung, screen hiện tại, các service cấp ứng dụng | Từng công thức chiến đấu |
| `CombatEntity` | Vitals, team, chỉ số, nhận damage, phát chuyển sống → chết một lần | Bàn phím, shop, JSON |
| `MeleeEntity`, `RangedEntity` | Cách tạo đòn đánh thường gần/xa | Quyết định người chơi có click hay AI muốn đánh |
| `PlayerController` | Đổi input đã lọc thành lệnh di chuyển/đánh/skill | Tự sửa tiền hoặc tiến trình phòng |
| `MobController`, `BossController` | Quyết định AI và lịch hành động | Load texture hoặc chuyển Screen |
| `Skill` | Điều kiện dùng, dữ liệu preview, tạo hiệu ứng khi cast | Vẽ bằng SpriteBatch trực tiếp |
| `DamageCalculator` | Tính kết quả từ stats, loại damage và giá trị random được truyền vào | Tự gọi random toàn cục hoặc sửa HP |
| `CombatSystem` | Xử lý đòn, cooldown, hit và thứ tự damage | Quyết định phòng tiếp theo |
| `RoomSession` | Danh sách địch, tập ID đã hạ, state, thưởng đã cấp | Chính sách lưu tiến trình toàn chiến dịch |
| `PortalService` | Pool, tạo/hủy cổng, tách dữ liệu đích khỏi object cổng | Tăng chapter khi người chơi chỉ mở hộp thoại |
| `CampaignSession` | Chapter/room hiện tại, wallet, checkpoint, tập phòng thường đã clear và tồn kho; suy ra shop unlock | Hiển thị UI |
| `ShopService` | Kiểm tra và thực hiện mua nguyên vẹn | Trực tiếp đọc click hoặc ghi save mỗi frame |
| `SaveRepository` | Đọc/ghi DTO có version và kiểm tra hợp lệ | Giữ reference entity, texture hoặc pool |
| `GameRenderer`, HUD, Screens | Vẽ trạng thái và hiển thị lựa chọn | Là nguồn quyết định có được mua hay đã clear phòng |

Các thành phần có thể bắt đầu gọn; không cần tạo một file service cho mỗi dòng logic. Bảng xác định ranh giới trách nhiệm để 5 người không cùng nhồi mọi thứ vào `GameScreen`.

### 13.3. Minh chứng OOP và pattern dùng thực tế

| Nội dung | Ví dụ để trình bày khi bảo vệ |
|---|---|
| Đóng gói | HP private; sửa qua `receiveDamage/heal`; không cho UI gán HP âm |
| Trừu tượng | `CombatEntity` mô tả sinh vật chiến đấu; `Skill` mô tả hợp đồng dùng chiêu |
| Kế thừa | Fighter là MeleeEntity; Mage là RangedEntity |
| Đa hình | Cùng gọi `tryBasicAttack`, địch/người chơi tạo chém hoặc đạn tùy subtype |
| Composition | Entity có Equipment, Skill và Controller; boss thay pattern mà không nhân bản cây class |
| Object Pool | Portal và Projectile có vòng đời obtain → dùng → free/reset |
| Factory | `EntityFactory` đọc definition để tạo đúng entity/controller; switch tạo object tập trung một chỗ |
| Strategy | PlayerController/MobController/BossController thay cách ra quyết định |
| State machine | Room và boss có trạng thái chuyển rõ; có thể bắt đầu bằng enum + logic tập trung |

Không bắt buộc viết class riêng cho từng trạng thái hoặc dùng Singleton toàn cục. Với đồ án này, code dễ giải thích và kiểm thử có giá trị hơn số lượng design pattern.

### 13.4. Hợp đồng giữa các phần việc

Chốt ý nghĩa các thao tác dưới đây cuối tuần 1; chữ ký Java cụ thể do nhóm thống nhất khi tạo model:

```text
EntityFactory.create(definitionId, spawnContext) -> CombatEntity
CombatSystem.tryBasicAttack(attackerId, targetId) -> ActionResult
Skill.tryCast(casterId, aimDirection, worldContext) -> ActionResult
CollisionWorld.castSegment(start, end, radius) -> FirstHit hoặc None
RoomSession.onEnemyDied(roomInstanceId, enemyId) -> có ghi nhận mới hay không
PortalService.prepare(roomId, destination) -> PortalHandle
CampaignSession.retryChapter() -> trạng thái khôi phục từ checkpoint
ShopService.tryBuy(itemId) -> PurchaseResult
SaveRepository.saveCheckpoint(checkpointDto) -> SaveResult
```

Kết quả lỗi dùng lý do cụ thể như `OUT_OF_RANGE`, `BLOCKED`, `ON_COOLDOWN`, `NOT_ENOUGH_MANA`, `OUT_OF_STOCK`, `INVENTORY_FULL`; UI ánh xạ sang thông báo tiếng Việt. Không dùng exception cho tình huống gameplay bình thường như thiếu tiền.

## 14. Game loop, sự kiện và quản lý tài nguyên

### 14.1. Mô phỏng

**[ĐX]** Dùng fixed timestep `1/60` giây, render theo tốc độ màn hình. Giới hạn tối đa 8 bước bù mỗi frame; khi máy quá chậm thì bỏ phần thời gian tích lũy dư, không để một frame chạy vòng lặp vô hạn. Khi pause/resume, xóa accumulator cũ.

Thứ tự một bước ACTIVE:

1. Cập nhật đồng hồ, cooldown và hồi tài nguyên; lấy trạng thái phím giữ và các sự kiện nhấn chưa tiêu thụ.
2. Controller tính ý định di chuyển; giải quyết vị trí và va chạm tường.
3. Cập nhật camera; đổi tọa độ chuột bằng viewport đó; xác định target và ý định dùng skill.
4. Kiểm tra hành động, xử lý wind-up, tạo attack/projectile hợp lệ.
5. Di chuyển đạn và tìm hit; xếp các damage event theo thứ tự xác định.
6. Áp dụng damage, đánh dấu chết một lần; cập nhật bộ đếm địch.
7. Xét người chơi chết trước, sau đó mới xét clear, thưởng, truyện/cổng.
8. Dỡ các object đã đánh dấu và trả pool; xử lý chuyển cảnh ngoài vòng lặp duyệt entity.

Không sửa trực tiếp danh sách entity trong lúc đang lặp. Dùng hàng đợi thêm/xóa nhỏ hoặc collection trì hoãn; các sự kiện đều xử lý trên game thread, không cần một hệ thống message broker.

Input UI được xử lý trước input gameplay; overlay phải tiêu thụ các click của nó. libGDX hỗ trợ chuỗi `InputProcessor` bằng `InputMultiplexer`; xem [Event handling](https://libgdx.com/wiki/input/event-handling).

### 14.2. ID, pool và asset

- Mỗi lần spawn có ID mới; một lần vào phòng có `roomInstanceId` mới. Sự kiện từ lần thử cũ không được áp lên lần thử mới.
- Damage event chứa dữ liệu cần dùng, không giữ một projectile có thể đã bị trả pool rồi tái sử dụng.
- `Projectile.reset()` xóa owner, team, damage, velocity, distance, TTL và danh sách hit; không để đạn tái sử dụng gây damage của lần trước.
- Texture, atlas, font và sound dùng chung do lớp ứng dụng quản lý. Entity chỉ giữ ID hoặc reference được cấp; không load lại ảnh trong update/render.
- Room owns các trạng thái chạy của phòng, không owns asset dùng chung. Khi đổi phòng, dọn controller/event tạm và renderer riêng; asset chung chỉ hủy ở đúng chủ sở hữu.
- Theo dõi `created/active/free` của pool trong chế độ debug; active portal phải về 0 sau khi rời phòng.

`AssetManager` quản lý tải và vòng đời asset dùng chung; nhóm cần tránh dispose thủ công một texture vẫn do manager quản lý. Tham khảo [Managing your assets](https://libgdx.com/wiki/managing-your-assets).

Ở `PORTAL_READY`, người chơi vẫn được đi tới cổng và camera vẫn cập nhật; chỉ chiến đấu, hồi tài nguyên và cooldown dừng. Animation cổng, UI và chữ cuộn dùng đồng hồ trình bày riêng. Ở `LOADING`, chỉ cập nhật tải dữ liệu/đếm ngược; ở SHOP/STORY/PAUSE chỉ cập nhật UI tương ứng.

## 15. Dữ liệu cấu hình và lưu game

### 15.1. Dữ liệu tĩnh

Giữ số liệu ngoài code để người chỉnh cân bằng không phải sửa class chiến đấu:

| File/nhóm dữ liệu | Trường chính |
|---|---|
| `characters.json` | ID, stats cơ bản, đánh thường, skill ID, vũ khí ban đầu |
| `enemies.json` | ID, melee/ranged, HP, damage type, range, tốc độ, controller type |
| `bosses.json` | ID, stats, pattern/phase, story ID, phần thưởng |
| `items.json` | ID, loại, giá, modifier hoặc giá trị hồi, class được dùng |
| `chapters.json` | Thứ tự các room ID và chapter tiếp theo |
| `rooms/*.json` | Map template, spawn, phần thưởng và đích chuyển tiếp |
| `stories/*.json` | ID, tiêu đề, các đoạn văn UTF-8 |

Definition là dữ liệu dùng chung, không bị sửa khi chơi. `RoomSession`, entity và shop stock là các bản trạng thái chạy riêng. Khởi động kiểm tra ID trùng, tham chiếu thiếu, cycle tiến trình, số quái và đường đi trên map.

Ví dụ hợp đồng của một phòng 6 quái; các file asset được nhắc ở đây sẽ được tạo khi triển khai:

```json
{
  "id": "c1_r1",
  "chapterId": "chapter_1",
  "type": "NORMAL",
  "map": "maps/outer_ruins.tmx",
  "playerSpawn": "player_spawn",
  "portalSpawn": "portal_spawn",
  "enemies": [
    {"definitionId": "ash_soldier", "spawnId": "e1"},
    {"definitionId": "ash_soldier", "spawnId": "e2"},
    {"definitionId": "ash_soldier", "spawnId": "e3"},
    {"definitionId": "ash_soldier", "spawnId": "e4"},
    {"definitionId": "cinder_archer", "spawnId": "e5"},
    {"definitionId": "cinder_archer", "spawnId": "e6"}
  ],
  "enemyDeathReward": {"gold": 8, "soulShards": 1},
  "clearReward": {"gold": 10},
  "nextRoomId": "c1_r2"
}
```

Không nhập lại `expectedEnemyCount` bằng tay: lấy từ danh sách `enemies` đã kiểm tra. Phòng NORMAL chỉ chấp nhận 6 hoặc 7 entries; BOSS chấp nhận đúng 1 entry có role BOSS.

### 15.2. Save

**[ĐX]** Một file save có version chứa profile và checkpoint; settings có thể lưu riêng. Vị trí desktop Windows đề xuất là `%LOCALAPPDATA%/Pyralis/`, không ghi vào thư mục assets hoặc bên trong JAR.

Ví dụ schema lưu đề xuất phiên bản 2 ở đầu chapter 3: chưa mua/nâng/dùng bình, nên có 540 vàng, 60 Mảnh Hồn đã lưu, đồ Đồng và hai bình mỗi loại. Tập phòng chapter 3 rỗng nên shop khóa. Đây là hợp đồng cần D triển khai/di trú, chưa phải SaveDtos hiện tại:

```json
{
  "schemaVersion": 2,
  "profile": {
    "unlockedStoryIds": ["memory_01", "memory_02"],
    "completedGame": false,
    "soulBalance": 60,
    "upgrades": {
      "fighter": {"hp": 0, "attack": 0, "mana": 0, "skillDamage": 0},
      "mage": {"hp": 0, "attack": 0, "mana": 0, "skillDamage": 0}
    }
  },
  "checkpoint": {
    "campaignId": "demo-campaign-001",
    "characterId": "fighter",
    "chapterId": "chapter_3",
    "entryRoomId": "c3_r1",
    "gold": 540,
    "weaponId": "sword_bronze",
    "armorId": "armor_bronze",
    "hpPotions": 2,
    "manaPotions": 2,
    "startVitals": {"hp": 120, "mana": 40, "stamina": 100},
    "clearedNormalRoomIds": [],
    "shopStock": {
      "sword_silver": 1,
      "sword_gold": 1,
      "sword_diamond": 1,
      "armor_silver": 1,
      "armor_gold": 1,
      "armor_diamond": 1,
      "hp_potion": 4,
      "mana_potion": 4
    }
  }
}
```

- Save bằng DTO chứa ID và giá trị; không serialize `Screen`, texture, pool hay toàn bộ object graph.
- Checkpoint phải là bản sao độc lập. Chơi và mua hàng không được làm đổi collection/Equipment bên trong checkpoint do dùng chung reference.
- Ghi khi tạo chiến dịch, bắt đầu chapter, mở khóa truyện, mua nâng cấp ở menu và hoàn thành game. Ghi truyện chỉ cập nhật profile, không chụp trạng thái chơi hoặc chốt Mảnh Hồn giữa chapter. Luôn giữ nguyên các trường profile khác khi lưu truyện.
- Ghi ranh giới chapter là một payload gồm profile đã cộng Mảnh Hồn và checkpoint mới; lỗi lưu không được để RAM/đĩa ở hai trạng thái khác nhau. Chỉ đánh dấu phần Mảnh Hồn tạm đã chuyển sau khi commit thành công, không chuyển lại khi mở UI/truyện/cổng.
- Nâng cấp menu lưu nguyên tử ví đã trừ + bậc nâng; cập nhật `startVitals` nếu checkpoint thuộc class được nâng, không thay room/vàng/đồ/stock của checkpoint. Retry không lấy lại bản profile cũ để hoàn phí hoặc xóa nâng cấp.
- Khi thắng cuối: cộng Mảnh Hồn tạm một lần, đặt `completedGame=true`, bỏ checkpoint trong cùng payload. Menu vẫn có nhật ký, bảng nâng cấp và Chơi mới.
- Khi thoát giữa chapter hoặc sau boss nhưng chưa đi tiếp, lần Tiếp tục quay về checkpoint cũ. Truyện đã mở vẫn giữ. Menu cần nêu rõ “Tiếp tục từ đầu chapter …”.
- Ghi file tạm, kiểm tra đọc lại, rồi thay file chính; giữ một bản backup hợp lệ. Nếu ghi thất bại, giữ save cũ và thông báo rõ, không báo đã lưu thành công.
- File thiếu có thể tạo profile mới. File hỏng/khác schema không được âm thầm ghi đè: thử backup; nếu không dùng được, báo lỗi và cho người chơi chọn tạo chiến dịch mới.
- Không lưu thêm boolean `shopUnlocked` độc lập có thể mâu thuẫn với tiến trình phòng. Suy ra nó từ số ID phòng thường đã clear trong chapter hiện tại; checkpoint đầu chapter luôn có tập rỗng. Không lấy truyện đã mở, boss đã hạ hoặc trạng thái shop của chapter trước để mở shop của chapter mới.
- Tăng version save khi thêm Soul/Upgrade; D cần đặc tả di trú schema 1 và item ID cũ sang mới. Chưa có ánh xạ an toàn thì báo không tương thích và giữ file/backup, không tự xóa hay cấp đồ/tiền tùy ý. Schema save này độc lập với version `items.json`/atlas.

## 16. UI/UX và bàn giao hình ảnh

Bảng dưới chốt thông tin/hành vi. Bộ HUD, shop, icon, font và Skin mẫu đã có tại mục 16.5; các màn hình còn lại triển khai theo bảng, dùng lại phong cách này.

| Màn hình/overlay | Thông tin và thao tác bắt buộc |
|---|---|
| Menu | Chơi mới, Tiếp tục từ đầu chapter đã lưu, Chỉ số & Kỹ năng, Nhật ký, Thiết lập, Thoát |
| Chỉ số & Kỹ năng | Chọn class để xem/nâng, ví Mảnh Hồn đã lưu chung, 4 mục × 3 bậc riêng/class, giá trị trước/sau và lý do khóa; chỉ ở menu chính |
| Chọn nhân vật | Đấu sĩ/pháp sư, chỉ số chính, kiểu đánh, mô tả skill |
| HUD chiến đấu | HP, mana, stamina; cooldown skill/lướt; số bình; vàng; Mảnh Hồn tổng/phần chưa lưu; hiệu ứng tài nguyên về HUD; chapter/phòng; số địch |
| Target/skill | Dấu chọn target, tầm chiêu, đường bị chặn, thông báo không đủ điều kiện |
| Boss | Tên, thanh HP, dấu hiệu chuyển phase và báo đòn |
| Cổng | Đi phòng/chapter tiếp, Cửa hàng hoặc lý do còn khóa, Hủy |
| Shop | 8 món phù hợp class cùng màn hình 4×2, vàng/giá/tồn, so sánh đồ, lý do khóa, Tiếp tục; không nâng Mảnh Hồn |
| Truyện/nhật ký | Tiêu đề, đoạn văn, tĩnh/cuộn, bỏ qua/xem lại |
| Pause | Tiếp tục, điều chỉnh âm thanh, về menu; cảnh báo chỉ giữ checkpoint đầu chapter |
| Thua | Dừng gameplay ngay, world xám dần khoảng 0,4 giây; bảng/nút giữ màu, tên chapter và thông báo khôi phục; Thử lại chapter/Về menu |
| Thắng | Kết thúc truyện, thông báo hoàn thành, về menu/chơi mới |

Khi đang có chiến dịch, Chơi mới cần xác nhận sẽ thay checkpoint hiện tại. Mất focus cửa sổ tự pause; quay lại không tự tiếp tục combat trước khi người chơi sẵn sàng.

Nếu chưa có checkpoint hợp lệ, vô hiệu hóa Tiếp tục và hiển thị lý do; không cố tải một chapter không tồn tại.

Âm thanh tối thiểu: đánh, trúng, dùng skill, quái chết, cổng mở, mua hàng và nhạc nền có chỉnh âm lượng. Một lần chết/clear chỉ phát âm thanh tương ứng một lần.

Ưu tiên bàn giao hiện tại theo yêu cầu người dùng: hoàn thiện font tiêu đề và SFX trước; nhạc nền triển khai sau, chưa nằm trong gói font/SFX tại mục 16.6.

### 16.1. Spritesheet người chơi — đã chốt

- Đấu sĩ và pháp sư dùng PNG trong suốt 256×128 pixel, chia 4 cột × 2 hàng, mỗi ô 64×64 pixel.
- Frame đánh số theo hàng từ góc trên trái: 0–3 di chuyển; 4–7 đánh/niệm phép. Idle dùng frame 0; skill dùng lại animation đánh.
- Điểm neo chân (32,60) tính từ góc trên trái, tương đương origin (32,4) tính từ góc dưới trái. Hướng gốc sang phải; hướng trái lật ngang. Không cần bộ 8 hướng hình riêng cho di chuyển WASD.
- Walk lặp ở 0,12 giây/frame. Action một lượt: đấu sĩ 0,05 giây/frame, pháp sư 0,06 giây/frame. Kết thúc action trở lại walk/idle; thời điểm hit, skill và cooldown vẫn do CombatSystem quyết định theo mục 5–7.
- Lướt và nhấp nháy nhận sát thương dùng pose hiện có/renderer; chưa yêu cầu sheet riêng cho hit, lướt, chết. Đạn phép được tách thành texture độc lập.
- A chuẩn bị ảnh đã chuẩn hóa theo phần đồ họa nhận hỗ trợ; B nối animation vào hành vi nhân vật; E dùng cùng asset cho giao diện/chọn nhân vật và tích hợp tải asset.

File, frame/timing, preview và hướng dẫn bàn giao nằm trong [Pyralis/docs/character-assets.md](Pyralis/docs/character-assets.md). Đây là hợp đồng asset đã chốt; mục này không đồng nghĩa renderer nhân vật đã tích hợp vào prototype.

### 16.2. Hiệu ứng chiến đấu — đã chốt

| Hiệu ứng | Thiết kế | Ô ảnh / số frame | Phát |
|---|---|---|---|
| Chém thường đấu sĩ | Vệt ngắn trắng ngà, viền xám | 32×32 / 3 | 0,04 giây/frame, một lượt |
| Trảm Tro | Cung vàng/cam trong quạt 90°, tan thành tro xám | 64×64 / 4 | 0,05 giây/frame, một lượt |
| Đạn thường pháp sư | Cầu cyan lõi trắng, đuôi xanh ngắn | 16×16 / 2 | 0,08 giây/frame, lặp khi bay |
| Mũi Lửa Khởi Nguyên | Mũi lửa xanh thuôn dài, lõi trắng | 32×32 / 3 | 0,06 giây/frame, lặp khi bay |
| Trúng đòn chung | Lóe trắng/xám; tint cyan cho phép | 16×16 / 3 | 0,04 giây/frame, một lượt |

Các sheet nằm ngang, hướng gốc sang phải, nền trong suốt và dùng Nearest. Đạn xoay quanh tâm đầu đạn; vệt chém xoay quanh điểm neo đã ghi trong JSON. Skill phát ngay sau xác nhận hợp lệ; VFX không trì hoãn hoặc tự gây damage. Giữ loại sát thương, tầm chiêu, wind-up và va chạm như mục 5–7, không thêm trạng thái cháy/nổ diện rộng.

Vùng ngắm Trảm Tro dùng quạt vàng 90°/2,2 tile; Mũi Lửa dùng tia cyan tối đa 9 tile và dừng ở tường đầu tiên. Thiếu mana/cooldown hiển thị xám cùng lý do. Renderer vẽ vùng ngắm từ combat definition; JSON chỉ mô tả phần hình ảnh.

File, điểm neo, thời gian và bản xem thử: [Pyralis/docs/combat-effects.md](Pyralis/docs/combat-effects.md). A bàn giao bộ asset; B nối vào combat/renderer, E dùng chung khi tích hợp UI/asset.

### 16.3. Spritesheet quái thường — bộ hình bàn giao

| Quái | Asset ID | Thiết kế |
|---|---|---|
| Lính Tro | `ash-soldier` | Giáp sắt xám có vết gỉ, mặt tối/mắt than hồng, kiếm ngắn mẻ |
| Cung Thủ Tàn | `cinder-archer` | Mũ trùm xanh rêu, áo da nâu, mắt vàng, cung gỗ/bao tên |
| Tu Sĩ Lạc Hồn | `lost-priest` | Áo đỏ rượu viền tro, mặt nạ ngà, trượng than đỏ cam |

Mỗi quái dùng PNG trong suốt 256×128, lưới 4×2, ô 64×64; neo chân (32,60) từ trên trái, hướng gốc phải và lật ngang cho trái. Frame 0–3 di chuyển, 4–5 chuẩn bị/báo đòn, 6 ra đòn, 7 hồi thế. Walk lặp 0,14 giây/frame; idle dùng frame 0.

MobController điều khiển thời gian báo đòn/hồi như mục 4.2: Lính Tro 0,40/0,70 giây, Cung Thủ Tàn 0,55/0,90 giây, Tu Sĩ Lạc Hồn 0,65/1,00 giây. Hai pose 4/5 theo hai nửa tiến trình báo đòn. Hit/phát đạn khi AI vào ATTACK cùng pose 6; pose 7 giữ trong phần hồi còn lại. Không cộng thêm wind-up của người chơi hay thời gian animation vào timer AI.

Sprite/animation không thay đổi hitbox, sát thương, tầm bắn, spawn hoặc AI. C nối bộ hình với entity factory/renderer, E dùng chung khi ghép asset. File và hướng dẫn: [Pyralis/docs/enemy-assets.md](Pyralis/docs/enemy-assets.md).

### 16.4. Spritesheet boss — bộ hình bàn giao

| Boss | Asset ID | Hướng thiết kế |
|---|---|---|
| Vệ Binh Cổng Tro | `ash-gate-warden` | Skeleton Knight: giáp tro nặng, sọ ngà/mắt hồng cam, đại kiếm, áo choàng cháy |
| Tư Tế Giam Hồn | `soulbound-hierophant` | Lich đội miện xương/đồng, áo lễ đen tím và trượng giam hồn |
| Ý Thức Vua Cũ | `old-king-spirit` | Linh hồn xanh ngọc nhạt, vương miện vỡ, hạt lửa ngực và đuôi linh hồn |

Mỗi sheet PNG 384×288, lưới 4×3, ô 96×96. Frame 0–3 move/hover; 4–7 chuẩn bị/báo đòn, thi triển, hồi của nhóm primary; 8–11 tương ứng cho secondary. Ground anchor (48,90) từ trên trái, origin (48,6) từ dưới trái. Vua Cũ căn thêm hạt lửa ngực (48,54), đuôi ở trên y=84. Hướng gốc phải, trái lật ngang, lọc Nearest.

Vệ Binh dùng primary chém/secondary lao; Tư Tế primary quạt 3/secondary vòng 8; Vua Cũ dùng chung primary cho quạt 5 và vòng 8, secondary lao. Phần hình không thay đổi số đạn/pattern hay cơ chế ở mục 4.3.

BossController là nguồn timing: phase 1 báo 0,70/nghỉ 0,90 giây; phase 2 báo 0,55/nghỉ 0,70 giây. Hai pose báo đòn theo hai nửa tiến trình; chém/cast dùng pose 6 hoặc 10 ở sự kiện ATTACK. Lao giữ pose 10 tới khi kết thúc, tối đa 0,40 giây và dừng sớm ở tường; hồi pose 7 hoặc 11. Phase 2 dùng chung sheet và giữ dấu hiệu báo đòn.

C nối asset/pattern/AI; E dùng chung khi ghép asset và HUD. Dạng linh hồn giữ collision, hitbox và luật sát thương theo definition. File, điểm neo và preview: [Pyralis/docs/boss-assets.md](Pyralis/docs/boss-assets.md).

### 16.5. UI, icon và bốn bậc trang bị

- `Pyralis/assets/ui/`: atlas PNG 512×256, 36 regions; 21 icon PNG 32×32 trong suốt, Scene2D Skin JSON/atlas, hai BitmapFont 16/20 hỗ trợ dấu Việt và giấy phép OFL Noto Sans.
- 12 icon trang bị = kiếm/trượng/giáp × 4 bậc. Đồng nâu, Bạc xám sáng, Vàng vàng kim, Kim cương xanh băng có mặt tinh thể. Đồng là đồ khởi đầu, không hiển thị trong danh sách bán.
- 9 icon còn lại: HP/MP potion, vàng, Trảm Tro, Mũi Lửa Khởi Nguyên, lướt, HP, MP, stamina. Thanh tài nguyên đỏ/xanh/gold, panel tối viền đồng, nút thường/rê chuột/nhấn/khóa và ô bốn bậc. Không chỉ dựa vào màu: hiển thị tên/bậc và số tài nguyên.
- HUD mẫu có tài nguyên, vàng, phòng/chapter, số địch, boss HP, phím tắt, bình và trang bị. Shop mẫu có 8 ô (3 vũ khí phù hợp + 3 giáp + 2 bình), tồn kho, giá, lý do khóa và xác nhận đổi đồ. Dialog hiển thị món cũ/mới trước giao dịch.
- Bộ này là asset và chương trình Scene2D preview riêng, chưa nối vào GameScreen, ShopService hoặc cooldown chiến đấu. E nối dữ liệu sống từ B/D và bổ sung các menu/overlay còn thiếu; không dùng ví/timer giả làm luật game. Menu nâng cấp, icon Mảnh Hồn, hiệu ứng tài nguyên, tileset/layout và chuyển xám khi chết thuộc backlog mới, chưa có trong bộ preview/ZIP cũ.
- Hướng dẫn, lệnh preview và ảnh: `Pyralis/docs/ui-assets.md`; giá/chỉ số/thưởng **[ĐX]**: `Pyralis/docs/item-balance.md`. Dùng NFC cho chữ Việt và lọc Nearest cho icon.

### 16.6. Font tiêu đề và SFX — bộ bàn giao

- Pyralis Ember là font pixel tiêu đề vẽ riêng: `assets/ui/fonts/title32.fnt/.png` và `title48.fnt/.png`, 240 codepoint/cỡ, hỗ trợ chữ Việt dựng sẵn. Chữ thường hiển thị hình chữ hoa. Lọc Nearest; text NFC. Dùng cho tên game/màn/boss; Noto Sans 16/20 giữ vai trò font nội dung.
- Skin thêm BitmapFont `title-font`, `hero-font` và LabelStyle `title`, `hero`. Nguồn mẫu lưới và công thức dấu ở `tools/TitleGlyphs.java`; không có TTF/OTF.
- 20 SFX WAV mono PCM 16-bit/22.050 Hz, tổng khoảng 488 KiB trong `assets/audio/sfx/`; manifest `assets/data/audio.json`. Bao gồm đánh/skill hai lớp nhân vật, trúng/bị thương/chết, lướt, bình, shop/UI, cổng/thua/thắng, tên bắn và boss báo đòn. Chưa có nhạc nền.
- AudioService do E nối với sự kiện hợp lệ từ B/C/D; tải một lần bằng Sound, không phát theo mỗi frame animation. Áp gain, throttle và maxVoices trong manifest; giới hạn tổng voice, ưu tiên âm báo nguy hiểm. Pause/mất focus dừng combat SFX, không chạy bù sự kiện cũ; UI/shop vẫn phát khi được thao tác.
- Các cue/mix là điểm khởi đầu để nghe/playtest trong game. Bộ tiếng tổng hợp bằng Java Sound, không dùng sample ngoài hoặc dịch vụ tạo nhạc. Chưa nối vào gameplay production.
- Font specimen, soundboard và bản nghe thử: `tools/preview-title-audio.ps1`, `art/previews/title-audio-preview.png`, `sfx-reel.wav`; thứ tự/timestamp đi kèm reel. Hướng dẫn tại `docs/title-font.md`, `docs/sound-effects.md` trong Pyralis.

## 17. Kế hoạch 6 tuần cho nhóm 5 người

### 17.1. Phân công theo phần sở hữu

Ký hiệu A–E để nhóm tự thay bằng tên. Mỗi người viết test cho phần của mình và review ít nhất một phần của người khác.

| Thành viên | Phụ trách chính | Bàn giao cho các phần khác |
|---|---|---|
| A | Khởi tạo Gradle, desktop build, input adapter, di chuyển, camera, map/collision | InputFrame, CollisionWorld, loader/renderer map, gói chạy |
| B | Model dùng chung, stats/vitals, damage/skill/projectile, áp bonus nâng cấp từng class và hitbox | CombatSystem, Skill API, EffectiveStats, trạng thái cho HUD |
| C | Quái, AI/boss, navigation, hai template thường/phòng boss và độ khó | EntityFactory/controller dùng model B, NavigationMap nối collision A, room/layout definitions |
| D | Room/chapter/spawn/cổng, thưởng tiền/Soul một lần, profile/checkpoint/save và lưu giao dịch | RoomSession, CampaignSession, PortalService, SaveRepository, ví/Soul/Upgrade storage |
| E | HUD/menu/nâng cấp, shop, truyện/nhật ký, âm thanh, ghép asset, màn chết | ShopService, UpgradeService điều phối với D/B, UI screens/overlays, story definitions |

E không phải tự vẽ toàn bộ đồ họa. A/C cùng chuẩn bị môi trường và quái; B chuẩn bị nhân vật/hiệu ứng; E thống nhất cách tích hợp UI/âm thanh. Dùng placeholder trong những tuần đầu; asset cuối có thể là đồ tự làm hoặc bộ có giấy phép phù hợp, ghi nguồn trong credits.

### 17.2. Mốc từng tuần

| Tuần | Công việc chính | Điều kiện kết thúc tuần |
|---|---|---|
| 1 | Cả nhóm thống nhất model, unit và API. A tạo project/map test/input/camera; B stats/damage; C một quái; D tiến trình phòng giả lập; E UI placeholder | Cả 5 máy build được; nhân vật đi và bị tường chặn; cấu trúc dữ liệu/API được ghi lại; thử đóng gói desktop |
| 2 | Đấu sĩ đánh theo từng click, quái chết, đủ 6–7 spawn, đếm kill, portal pool và chuyển phòng; thêm mana/stamina/skill/lướt | Chơi qua 3 phòng thường; không spawn cổng lặp; unit test damage/cooldown/room passing |
| 3 | Boss 1, truyện, checkpoint/thử lại; shop cơ bản mở sau R2; B thêm pháp sư/skillshot; A hoàn thiện raycast/resize | Chơi xuyên suốt chapter 1 bằng hai nhân vật; mua sau R2; thử lại hoàn nguyên cả shop và đồ |
| 4 | C thêm boss 2/3; A/C làm layout dùng lại; D nối 3 chapter và reset tiến trình shop theo chapter; E hoàn thiện mua hàng/stock | Toàn bộ chiến dịch tới thắng bằng placeholder; shop mở sau R2 của từng chapter; ghé shop sau boss rồi lưu chapter mới đúng thứ tự |
| 5 | Playtest, cân bằng, thay asset, font Việt, âm thanh; sửa AI kẹt, collision, input; chuẩn bị UML/báo cáo | Hai nhân vật thắng được, test biên quan trọng pass; gói desktop chạy trên máy thứ hai ngoài IDE |
| 6 | Chỉ sửa lỗi, hoàn thiện tài liệu/credits, quay demo, tập bảo vệ và kiểm tra bản nộp | Bản đóng băng chạy xuyên suốt; đủ mã nguồn, build, spec, UML, test và video |

Tích hợp ít nhất 2 lần/tuần; cuối mỗi tuần cả nhóm chạy cùng một build. Không để 5 nhánh độc lập tới tuần 5 mới ghép. Khi thay hợp đồng dữ liệu/API, thông báo ngay cho người dùng hợp đồng đó và cập nhật ví dụ/test cùng thay đổi.

### 17.3. Thứ tự ưu tiên khi chậm tiến độ

1. Giữ mọi yêu cầu đã chốt: hai nhân vật, mỗi click một đòn, nhiều phòng/chapter, 6–7 quái, boss, truyện, shop sau hai phòng đầu của mỗi chapter, thử lại chapter, portal pool.
2. Giảm độ phong phú: dùng lại layout, ít animation, chỉ một phase boss trước khi thêm phase 2, dùng đúng một skill mỗi nhân vật.
3. Bỏ phần mở rộng: random map, fog of war, cây nâng cấp phân nhánh, thêm skill/đồ. Mảnh Hồn và 4 mục nâng × 3 bậc là yêu cầu đã chốt, không tự cắt khỏi phạm vi.
4. Nếu cuối tuần 4 chưa đi được trọn campaign, tuần 5 dành ưu tiên cho lỗi vòng chơi thay vì tự vẽ thêm asset.

Nếu cần giảm số chapter, nhóm cần thống nhất lại phạm vi truyện và số boss. Mốc shop theo phòng vẫn áp dụng trong mỗi chapter; cần có nội dung chiến đấu sau R2 để việc mua hàng có tác dụng.

### 17.4. Backlog bàn giao

| ID | Gói việc | Phụ thuộc | Người chính | Được xem là xong khi |
|---|---|---|---|---|
| B01 | Project, Wrapper, launcher, lệnh test/build | Không | A | Máy khác clone và chạy được theo README |
| B02 | Model, stats, damage, dữ liệu character | B01 | B | Công thức có test, HP bị chặn đúng |
| B03 | Map, movement, camera, input mỗi click | B01 | A | Không đi xuyên tường, resize không lệch target |
| B04 | Đánh thường, skill và projectile | B02, B03 | B | Hai nhân vật có hành vi đúng, không xuyên tường |
| B05 | Mob, navigation, spawn definitions | B02, B03 | C | 6–7 quái cùng xuất hiện, không kẹt vĩnh viễn |
| B06 | Room clear, portal pool, transition | B04, B05 | D | Clear mở đúng một cổng, không nhận thưởng lặp |
| B07 | Checkpoint, retry, save/load | B02, B06 | D | Toàn bộ trạng thái đầu chapter được phục hồi |
| B08 | Boss và chapter content | B04, B05, B06 | C | 3 boss đúng một enemy/phòng, có báo đòn |
| B09 | Shop, đồ, stock và rollback | B02, B06, B07 | E | Mở sau R2 mỗi chapter; đổi chapter/retry reset đúng; giao dịch nguyên vẹn |
| B10 | Truyện, nhật ký, UI chức năng | B06, B07, B08 | E | Truyện mở/lưu/xem lại, tĩnh/cuộn đúng |
| B11 | Tích hợp, cân bằng, test hồi quy | B01–B10, B13 | Cả nhóm | Đạt ma trận nghiệm thu bên dưới |
| B12 | Đóng gói, UML, báo cáo, video demo | B11 | A + cả nhóm | Chạy bản nộp ngoài IDE, tài liệu khớp mã |
| B13 | Mảnh Hồn, nâng cấp menu riêng/class, lưu và áp bonus | B02, B06, B07 | E + B/D | Không XP; 4 mục × 3 bậc, trừ phí/lưu đúng, rollback phần Soul tạm không hoàn phí |

Phụ thuộc là mốc để nghiệm thu/tích hợp; từng người có thể dựng UI, fake dữ liệu và unit test trước khi phần phụ thuộc hoàn thiện.

### 17.5. Các phase còn lại của phần E

Asset UI/icon, font và 20 SFX đã có ở mục 16.5/16.6; đó là bộ bàn giao và preview, chưa hoàn tất chức năng E trong game. Triển khai tiếp theo năm phase sau:

| Phase | Phạm vi | Hoàn thành khi |
|---|---|---|
| E1 | Chốt hợp đồng/tích hợp B/C/D trên nền A; menu, chọn class, khung bảng chỉ số/skill | Một model chung; code vào core/Gradle, hợp đồng ví/checkpoint/upgrade rõ; menu dùng được |
| E2 | Hai layout/tile với A/C, hitbox/scale với B, HUD/Soul, cổng, pause và màn chết xám | Phòng nối được, hitbox đúng tỉ lệ; UI không đánh xuyên; chết dừng gameplay và bảng giữ màu |
| E3 | Loot tiền/Soul, shop 8 món, nâng cấp ở menu, profile/checkpoint nguyên tử | Không đồ thưởng; không nhân tiền/Soul, mua/nâng và rollback đúng, bậc riêng/class |
| E4 | Lời văn story definitions, trình bày tĩnh/cuộn, nhật ký, luồng sau boss | Bỏ qua vẫn lưu truyện; xem lại không thưởng; boss cuối dẫn tới kết thúc đúng |
| E5 | Nối SFX, thiết lập âm lượng, nhạc nền sau SFX, hoàn thiện bản tích hợp | UI/audio chạy trong game thật, settings có hiệu lực, kiểm tra luồng hoàn chỉnh và bản desktop |

Thứ tự mặc định E1 → E2 → E3 → E4 → E5. Có thể dựng UI fixture khi chờ, chưa đóng phase trước khi nối API thật. Checklist, nguồn nhánh đã đọc, cách tích hợp và hợp đồng nằm tại [Pyralis/docs/part-e-phases.md](Pyralis/docs/part-e-phases.md) và [Pyralis/docs/integration-decisions.md](Pyralis/docs/integration-decisions.md). B/C/D giữ model/combat, AI/map và persistence; E điều phối UI/shop/upgrade/audio. Chưa được hiểu tài liệu kế hoạch là code đã triển khai.

Nhạc nền vẫn nằm trong yêu cầu âm thanh tối thiểu của bản SPEC hiện tại; ưu tiên làm sau SFX. Mốc tích hợp ít nhất hai lần/tuần và tuần 6 chỉ sửa lỗi/tài liệu theo mục 17.2 vẫn áp dụng.

## 18. Tiêu chí nghiệm thu và kế hoạch kiểm thử

Các hàng dưới là test cần thực hiện khi build game, chưa phải kết quả đã chạy. Ưu tiên unit test cho luật thuần và integration/manual test cho input, hình ảnh, collision và luồng màn hình.

| ID | Tình huống | Kết quả phải đạt | Cách kiểm tra |
|---|---|---|---|
| AC01 | Đi thẳng/chéo cùng thời gian, đụng tường | Quãng đường không tăng do chéo; không xuyên tường | Logic + chơi thử |
| AC02 | Click một lần, giữ chuột, nhiều fixed tick/frame | Tối đa một đòn; giữ chuột không tự đánh | Input integration |
| AC03 | Click khi cooldown, ngoài tầm hoặc bị tường che | Không đánh, không xếp hàng đánh về sau; không tự chạy theo | Chơi thử |
| AC04 | Damage thô 18; cùng target giáp 20/kháng phép 50; đổi type, crit ×1,5 và bất tử | Vật lý: 15, crit 23; phép: 12, crit 18; bất tử: 0 với cả hai loại | Unit test |
| AC05 | Ngắm skill, hủy, thiếu mana, dùng hợp lệ | Preview đúng; hủy/thất bại không tiêu; thành công trừ đúng một lần | Logic + chơi thử |
| AC06 | Skillshot bay qua tường mỏng ở tốc render 15 FPS; địch sau tường | Dừng đúng vật cản đầu, không damage địch sau tường | Collision integration |
| AC07 | Chém quạt với nhiều target, một target bị tường che | Mỗi target hợp lệ trúng tối đa một lần; target bị che không trúng | Logic + map test |
| AC08 | Dùng lướt khi đủ/thiếu stamina, lướt vào tường | Chi phí/cooldown đúng; bất tử đúng khoảng; không xuyên tường | Logic + chơi thử |
| AC09 | Vào phòng thường/boss | Spawn một lượt đúng 6–7 hoặc một boss; không cổng trước spawn | Room integration |
| AC10 | Một địch cuối chết; phát trùng death event và update thêm 300 tick | Thưởng đúng một lần, chỉ một portal active | Unit/integration |
| AC11 | Địch biến mất do unload hoặc event từ lần thử cũ | Không tính là một kill của phòng mới | Unit test |
| AC12 | Qua nhiều phòng, lặp thử lại 50 lần bằng công cụ debug | Pool trả đúng, không double-free; cổng/đạn cũ không giữ đích/damage | Integration + debug counters |
| AC13 | Nhấn chuyển cảnh hai lần; đi thẳng/ghé shop sau R2 và sau boss không phải cuối | Đến đúng `nextRoomId`; shop sau boss vẫn dùng tồn kho chapter cũ; mua xong mới tạo checkpoint chapter mới | Integration |
| AC14 | Clear R1 rồi R2; phát lặp clear R1; sang chapter mới và clear R1/R2 lần nữa | Shop khóa sau R1, mở ngay cổng R2; sự kiện lặp không tăng đếm; chapter mới khóa tới R2, không phụ thuộc boss | Progression test |
| AC15 | Thiếu vàng, hết stock, túi bình đầy; click mua liên tiếp | Không vàng âm; không thay đổi một phần giao dịch; đúng tồn kho | Unit + UI integration |
| AC16 | Mở/đóng shop, sang chapter mới, đổi vũ khí/giáp, hạ boss | Tồn kho theo chapter, modifier không cộng dồn; boss không cấp đồ/bình hoặc +40 bù; retry hoàn nguyên đúng | Unit test |
| AC17 | Mua sau R2 rồi chết; mua sau boss rồi sang chapter tiếp và chết | Cùng chapter: hoàn nguyên ví/đồ/bình/stock và khóa shop; chapter tiếp: giữ đồ mua từ chapter trước theo checkpoint mới, vẫn cần clear lại R1/R2 để mở shop | Snapshot integration |
| AC18 | Người chơi và boss chết cùng tick | Thua, không mở truyện/thưởng/chapter mới | Integration |
| AC19 | Pause/shop/truyện lâu rồi trở lại | Không hồi mana/stamina hay cooldown nhờ thời gian ngoài combat; không bắn bù | Clock test |
| AC20 | Đóng/mở game; save hỏng; save version lạ | Tiếp tục từ đầu chapter; thử backup/báo lỗi, không ghi đè im lặng | Persistence integration |
| AC21 | Boss bị hạ, bỏ qua truyện, mở lại game, vào nhật ký | Truyện vẫn mở; xem lại không nhận thưởng | Integration |
| AC22 | Đoạn truyện vừa/không vừa vùng đọc; tên tiếng Việt | Tĩnh/cuộn đúng, không mất dấu hoặc cắt nội dung | Kiểm tra hình ảnh |
| AC23 | Camera ở góc map, resize, click UI/viền đen | Không lệch target; UI không gây tấn công; khung nhìn không vượt biên sai | Chơi thử |
| AC24 | Địch cuối khuất camera hoặc ở sau vật cản | Vẫn được cập nhật, tìm đường hợp lệ, phòng không kẹt vô hạn | Map integration |
| AC25 | Chơi xuyên suốt bằng cả hai nhân vật | Đủ 3 chapter, cửa hàng có tác dụng, có thắng/thua và retry đúng | End-to-end manual |
| AC26 | Mob chết hợp lệ, event/callback hiệu ứng lặp, chuyển cảnh trước hiệu ứng kết thúc | Vàng/Soul tự cộng một lần sau tick; không cần nhặt; clear không cộng lại; không vật phẩm rơi | Logic + UI integration |
| AC27 | Kiếm Soul rồi chết/về menu, chuyển chapter, thắng cuối; lỗi lưu và thử lại thao tác | Phần tạm mất theo checkpoint; chỉ chốt ở ranh giới/thắng một lần, không bank nhờ lưu truyện; không chốt nửa giao dịch | Snapshot/persistence |
| AC28 | Dùng ví Soul chung nâng đấu sĩ rồi xem pháp sư; nâng bậc 3, thiếu tiền; tìm nút trong pause/shop | Bậc riêng/class, tối đa 3; không XP/level; chỉ menu chính; UI và service cùng kiểm tra | Logic + UI |
| AC29 | Mua nâng cấp menu rồi Continue/retry/Chơi mới; lỗi lưu khi mua | Giữ nâng, không hoàn phí; không tăng tiến trình checkpoint; vitals theo max mới, class khác không bị đổi | Persistence + stats |
| AC30 | Hai layout thường và boss; đi qua lối hẹp, spawn/cổng, đạn vào biên | Tường 1 tile, lối chính ≥2, liên thông, không spawn kẹt; boss không tường trong, biên kín; hitbox không theo kiếm/mũ | Map/AI/visual |
| AC31 | Người chơi chết khi còn đạn/AI, fade đang chạy, click Retry/menu | Combat dừng ngay, cảnh xám khoảng 0,4 giây, UI giữ màu, không tự hồi sinh/đánh lọt/voice cũ | Chơi thử |
| AC32 | Đổi đồ/nâng/reset renderer nhiều lần; skill bậc 0/3 | Base + meta + gear áp một lần; skill tối đa +30% hệ số gốc theo số đề xuất, không lũy thừa; chung damage pipeline | Stats/damage |
| AC33 | Save schema 1/ID cũ, schema 2 hợp lệ, version tương lai | Di trú có quy tắc hoặc báo không tương thích/giữ backup; không ghi đè im lặng, không mất ví/bậc/truyện | Migration/persistence |

### 18.1. Hiệu năng và độ ổn định

Mục tiêu là 60 FPS ở 1280×720 trên máy yếu nhất mà nhóm dùng để demo. Ghi CPU/GPU/RAM và số đo thực trong `test-results.md`; đây là mục tiêu, không phải một cam kết hiệu năng đã kiểm chứng.

Chạy ít nhất 20 phút có chuyển phòng, shop, truyện và thử lại. Theo dõi frame time, số entity, projectile/portal active và bộ nhớ sau các chu kỳ lặp. Không có exception, tăng object không giới hạn hoặc âm thanh/trạng thái từ phòng cũ còn hoạt động. Nếu chưa đạt, đo chỗ chậm trước khi tối ưu.

### 18.2. Definition of Done của bản nộp

- Các yêu cầu đã xác nhận ở mục 1 được thực hiện; AC01–AC33 được ghi kết quả và lỗi còn lại. Đây là bộ tiêu chí tương lai, không phải kết quả đã chạy.
- Hai nhân vật đều hoàn tất được chiến dịch; không còn lỗi chặn tiến trình, nhân đồ/vàng, hoặc mất checkpoint khi thao tác bình thường.
- Gói desktop chạy ngoài IDE trên ít nhất hai máy; README có lệnh build/test và cách chạy.
- UML khớp mã cuối cùng; báo cáo giải thích được OOP, Object Pool, raycast, checkpoint và trade-off phạm vi.
- Asset có credits/giấy phép hoặc ghi rõ tự tạo; font Việt hoạt động; không để nút placeholder không có tác dụng trong bản nộp.
- Có video demo khoảng 5–7 phút và kịch bản bảo vệ; dùng công cụ debug để trình bày mốc xa nếu cần, ghi rõ là chế độ demo.

## 19. Những đề xuất cần nhóm thống nhất thêm

Những câu hỏi về số người/thời gian, mốc mở shop, chết, click-to-target và camera đã có câu trả lời và đã được áp dụng. Bảng dưới ghi các quyết định thiết kế còn là đề xuất; có phương án mặc định để nhóm không phải dừng toàn bộ công việc.

| Điểm còn mở | Mặc định trong spec | Phương án khác và ảnh hưởng |
|---|---|---|
| Số lượng chapter/phòng | 3 chapter × (3 thường + 1 boss) | Thêm chapter tăng map, boss, truyện và kiểm thử; cửa hàng được sử dụng lâu hơn |
| Nền tảng | Windows desktop, offline một người | Android cần đổi điều khiển, UI và quy trình build; không nằm trong lịch này |
| Phần lưu sau chết | Vàng/đồ/bình/stock về checkpoint, Soul tạm bị bỏ; giữ profile/nâng cấp đã mua, không hoàn phí | Không thay luật này khi cân số; chỉ điều chỉnh nguồn thu/giá |
| Hồi phục đầu chapter | Đầy HP/mana/stamina, cooldown bằng 0 | Giữ HP còn lại tăng độ khó, dễ tạo checkpoint khó vượt |
| Skill và stamina | 1 skill bằng mana mỗi nhân vật; stamina dùng lướt | Thêm chạy nhanh/đỡ đòn hoặc skill thứ hai cần thêm state, animation và cân bằng |
| Đạn đánh thường pháp sư | Nhắm target lúc bắn, bay thẳng và có thể hụt | Đạn bám mục tiêu dễ trúng hơn nhưng cần quy tắc quay hướng/va chạm và cân bằng lại |
| Cân Mảnh Hồn | Đề xuất 1/mob, 10/boss; giá/tăng theo mục 9.5 | Playtest trước khi đóng băng; cơ chế tiền chung/nâng riêng/menu-only/3 bậc đã chốt |
| Mỹ thuật nền/tường | Hai template và quy tắc tường/hitbox đã chốt; tọa độ/phối màu/biến thể tile còn dựng thử | Dùng bộ tile gọn, không tăng loại collision theo trang trí |

**Ưu tiên thử sớm:** cảm giác mỗi click một đòn, tốc độ di chuyển/né, khả năng đọc báo đòn boss, mức hồi phục trước khi clear R2 và sức mua ở lần mở shop đầu với 124 vàng. Những con số này nên thay đổi theo playtest, không cần giữ nguyên chỉ vì đã xuất hiện trong spec.
