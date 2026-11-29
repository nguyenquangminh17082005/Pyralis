# Phase 3 — Quái và boss chiến đấu thật

Ngày 13/11/2026. Nhánh local `codex/bcd-local-playtest` trong `Pyralis-BCD-Playtest`, nối tiếp Phase 2 `d9e57eb`. Đã triển khai và kiểm tra Phase 3. Chưa push/merge nhánh thử hoặc sửa nhánh riêng của B/C/D. Chưa coi đây là nghiệm thu chiến dịch hay cân bằng.

## Đã nối vào game

- Desktop GameScreen luôn tạo CollisionNavigationAdapter từ collision/dimensions của map thật và truyền vào RoomPlaySession. RoomCombatRuntime kết nối EnemyCombatRuntime; mỗi tick ACTIVE cập nhật toàn bộ địch, độc lập camera.
- Constructor RoomPlaySession không có NavigationMap vẫn phục vụ các unit test B/D cô lập. Trong game không có tùy chọn tắt AI, phím kill/win hoặc đổi damage. Các kiểm tra Phase 3 sử dụng constructor có NavigationMap hoặc scene desktop thật.
- Lính Tro phát hiện trong 8 tile hoặc khi bị đánh, giữ truy đuổi, dừng báo đòn 0,40 giây rồi chém, nghỉ 0,70 giây. Tại impact kiểm tra lại tầm/LOS nên đi ra xa hoặc nấp tường có thể né được.
- Cung Thủ Tàn và Tu Sĩ Lạc Hồn giữ khoảng cách, tìm ô bắn có đường ngắm, lùi nếu bị áp sát. Ô lùi được chọn trong miền BFS thực sự đi tới được; bị dồn góc không có ô lùi thì vẫn đứng bắn khi có LOS.
- Đường đi 4 hướng có xét hitbox, tính lại tối đa mỗi 0,25 giây; đi từng bước nhỏ để không xuyên tường. Lực tách nhẹ xử lý cả hai địch có tâm trùng nhau bằng hướng tách vuông góc ổn định theo ID.
- Quái/boss chuyển DEAD khi chết; unload/dispose không phát death hoặc cộng kill. Controller/phòng cũ dừng, đạn trả pool đúng khi close/clear/Retry.

## Sát thương và đạn của C qua B

- EnemyAttackBridge triển khai EnemyAttackSink: melee, cone, projectile và dash impact. Hit vào người chơi qua DamageEvent.fixed → CombatSystem → rule miễn sát thương → DamageCalculator → receiveDamage, dùng lại bảo vệ Phase 2.
- Quái thường dùng raw đã scale một lần từ EntityFactory; các pattern boss có raw cố định trong BossPattern. Không đổi raw thành coefficient rồi nhân thêm attack power hoặc hệ số chapter.
- Offset thời điểm attack trong controller tick được đưa vào timestamp để sắp xếp hit và kiểm tra i-frame. Nhiều hit cùng lúc vẫn tuân thủ bảo vệ 0,25 giây; không friendly fire.
- Cung Thủ: radius 0,10, tốc 8, range theo definition, vật lý. Tu Sĩ: radius 0,18, tốc 6,5, phép. Hướng theo player trong telegraph, chốt lúc bắn, không homing.
- Đạn địch dùng cùng RoomProjectiles/Object Pool/swept collision với đạn người chơi, dừng tại mục tiêu đầu hoặc tường, tường thắng khi hòa. Đạn đã phóng có thể tiếp tục sau khi chủ chết nếu phòng vẫn ACTIVE; khi clear/death/unload thì dọn theo vòng đời phòng.
- ENEMY_SHOT phát sau spawn hợp lệ; một volley cùng attacker/timestamp phát một lần. BOSS_WARNING phát một lần mỗi lần vào telegraph, không theo frame. HIT/death/portal tiếp tục dùng các owner đã có.

## Ba boss

- Vệ Binh: chém quạt 90°/2,2 tile/raw16 vật lý → lao tối đa 5 tile/raw20 vật lý.
- Tư Tế: quạt 3 viên/raw12 phép → vòng 8 viên/raw10 phép.
- Vua Cũ: quạt 5 viên/raw12 phép → lao/raw22 vật lý → vòng 8 viên/raw10 phép.
- Đạn boss tốc 5, tầm 10, radius 0,16; quạt cách 15°, vòng chia đều 360°. Boss không triệu hồi thêm entity.
- Boss bắt đầu chuỗi sau countdown; telegraph 0,70 giây, recover 0,90 giây, hướng khóa cuối telegraph. Dash tối đa 0,40 giây ở 12,5 tile/giây, dừng ở tường và mỗi cast gây impact tối đa một lần; xét hitbox AABB của hai actor.
- HP ≤50% chuyển phase một lần, HUD đổi ngay. Telegraph/recover tiếp theo dùng 0,55/0,70 giây. Timer đã bắt đầu được giữ để tránh đột ngột rút ngắn cảnh báo đang chạy; progress animation dùng độ dài thật của lượt đó.

## Hiển thị

- EnemyStateView là snapshot read-only: state, phase, pattern, hướng, animation/progress và geometry telegraph. Vẽ cảnh báo không gây damage hoặc quyết định AI.
- Cảnh báo thường màu cam, phase 2 màu đỏ: vòng melee, hành lang đạn/lao, cone, fan và ring; ray hình ảnh được clip theo tường.
- Sprite đọc đúng telegraph/attack/recover/walk hoặc pattern bindings primary/secondary của boss. Progress controller chọn frame telegraph; không thêm wind-up từ animation.
- Đạn vật lý địch màu salmon, phép màu tím để phân biệt đạn người chơi. VFX đồ họa đầy đủ còn ở Phase 5.
- HUD boss hiển thị HP số, phase, tên chiêu và trạng thái báo đòn. Ẩn dòng target trùng lặp khi có thanh boss để không đè chữ; đã xem ở 1280×720 và 1000×800.

## Kết quả kiểm tra

- **119 JUnit test, 0 failure/error**: 102 trước đó và 17 Phase3EnemyTest.
- Kiểm tra mới gồm: phát hiện/provoke/giữ chase, đúng wind-up/né melee, hai loại ranged/type/raw/radius, khóa đường đạn, lùi có đường tới/cornered, tách quái trùng vị trí, đúng chuỗi/đếm/góc/raw của ba boss, dash một hit/dừng tường, phase 2 một lần và fixed boss damage khi attack power bị đổi lên 1000.
- **42 tình huống spawn/layout/type**: ba loại mob × bảy spawn × hai layout, đều tìm được đường/bắn hoặc chém người chơi, không đi vào tường. Quái được provoke và dùng sink chỉ đếm đòn để cô lập tìm đường; đây không phải thử cân bằng HP.
- Kiểm tra loading/modal đóng băng AI và projectile, đạn sau khi chủ chết, friendly fire, death reward thực từ đòn người chơi không bị cộng lặp và **50 vòng tạo/close phòng**: pool obtain/return cân bằng, không tự tạo kill/gold/Soul, event phòng cũ bị từ chối.
- `tools/preview-phase3.ps1`: **PHASE3_NATIVE_PASS** từ installDist, working directory/save riêng, audio thật được bật với mix nhỏ. Có mob gây damage thực, người chơi click/skill hạ mob và nhận đúng reward; C2 có cả ba loại, quạt/lao/vòng của ba boss, phase 2/telegraph, pause 10 giây, dọn controller cũ, resize/chọn target boss và audio event được chấp nhận. Không reload 20 Sound qua các phòng.
- Fixture native được ghi rõ trong tool: vào sẵn phòng cần kiểm tra, đặt vị trí/crit và giảm boss xuống nửa HP để xem phase 2; không bơm damage vào người chơi để chứng minh AI. Chuỗi trước boss được bỏ qua bằng điều phối session của tool, không tính là người chơi đã vượt chapter hoặc thắng boss.
- Hồi quy `preview-phase1.ps1`: **PHASE1_NATIVE_PASS** với AI đang bật.
- Hồi quy `preview-phase2.ps1`: **PHASE2_NATIVE_PASS**. Đây là fixture cô lập lướt/bình/bảo vệ: tool đặt attack power quái thường về 0 mỗi frame để các số đo HP không bị đòn AI mới làm nhiễu; movement AI vẫn bật. Các hit đo i-frame có ID riêng. Không có cơ chế này trong game.
- Hồi quy `preview-e5.ps1`: **E5 REAL-AUDIO native smoke PASSED** với AI bật trong game; phần clear/traversal của tool vẫn dùng fixture như tài liệu E5, chưa phải bằng chứng cân bằng/chiến dịch.
- Đã xem ảnh warden-cone-warning, priest-ring, mixed-mob-warning và boss-resize trong `screenshots/phase3/`. Có 15 ảnh ghi lại các mob, kill/reward, pause và ba boss.

## Phần tiếp theo

Phase 4 kiểm tra luồng chiến dịch thật với AI: loot/cổng/shop R2, boss→truyện→shop chapter nguồn→bank/checkpoint, Retry/Continue và lỗi lưu. Phase 5 dành cho VFX/player animation, nghe mix, cân bằng, đo FPS và bản ZIP nghiệm thu. Việc chạy với foreground FPS 60 trong tool chưa phải số đo hiệu năng; chưa tuyên bố cả hai class đã thắng đủ ba chapter hoặc có review accept của B/C/D.

Có thể mở bản local hiện tại tại `lwjgl3/build/install/pyralis/bin/pyralis-review.bat`, Java 21+. WASD, click từng đòn, Q/click skill, Space lướt, 1/2 bình, E cổng, Esc pause. AI hiện đã hoạt động nên nhân vật có thể thực sự bị hạ. Save review và save smoke tách khỏi save thường.
