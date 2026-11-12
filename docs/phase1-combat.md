# Phase 1 — Combat người chơi trên bản sao local

> Bản ghi ở mốc phase tương ứng. Trạng thái AI hiện tại và kết quả mới xem [Phase 3](phase3-enemies.md).

Ngày 13/11/2026. Nhánh `codex/bcd-local-playtest`, trong `Pyralis-BCD-Playtest`, nền E5 `1051750`. Triển khai và kiểm tra Phase 1 đã hoàn thành; nhánh chưa push hoặc merge. Đây chưa phải chiến dịch có AI hoạt động.

## Chức năng đã nối

- Click một lần chọn và yêu cầu một đòn; giữ chuột không lặp, click cooldown/ngoài tầm/tường chắn không xếp hàng. Targeting và renderer dùng chung thứ tự Y/ID, target chết được xóa.
- MeleeEntity/RangedEntity gọi CombatContext.Actions do phòng cung cấp, không trả null và không đặt luật damage vào GameScreen. Context chỉ để preview không thể báo cast SUCCESS giả hoặc tiêu mana.
- Đấu sĩ wind-up 0,10 giây, đánh đúng target và kiểm tra lại tầm/đường nhìn tại impact. Pháp sư wind-up 0,12 giây, chốt hướng tới vị trí target lúc phóng; target đã chết hủy viên đạn nhưng giữ cooldown. Basic attack không tiêu mana/stamina.
- Hai facade Skill dùng chung SkillDefinition với executor: Trảm Tro 90°/2,2 tile/1,8×/12 MP/5s; Mũi Lửa 0,18 radius/12 speed/9 range/2×/20 MP/4s. Hủy/ngắm/thiếu MP/cooldown không tiêu tài nguyên; bắn vào tường vẫn là cast hợp lệ. Meta skill dùng hệ số tuyến tính hiện có.
- Runtime preview typed dùng cùng definition thực thi và giữ hướng ngắm hợp lệ gần nhất khi chuột ở đúng tâm; UI đọc cooldown thật, báo lý do thất bại và đổi màu preview khi chưa đủ điều kiện.
- Đạn basic pháp sư 0,10 radius/10 speed/7 range/1×. Mọi đạn đi qua RoomProjectiles và Pool; swept segment so sánh tiếp xúc đầu tiên của hitbox với tường, tường thắng khi hòa. Tầm bay được chặn trước khi tìm hit, không xuyên mục tiêu hoặc tường. Snapshot dạng record không lộ reference pool cho renderer.
- Projectile sao chép tọa độ chủ bắn, snapshot raw damage/crit lúc phóng; cấu hình lại hitbox theo radius và reset dữ liệu khi free. Clear phòng/đổi phòng/Retry/dispose dọn projectile và pending action.
- CombatSystem xử lý queue theo thời gian rồi ID ổn định; mỗi attack/target được nhận một hit, không friendly fire. Cùng DamageCalculator cho vật lý/phép, coefficient và raw damage cố định. Random truyền vào calculator; test dùng nguồn xác định. Caster chết trong cùng tick không tự xóa hit đã được chấp nhận.
- Hình tối thiểu: vòng tròn đạn và cung chém; VFX/sprite animation đầy đủ thuộc Phase 5. SWORD_SWING, MAGE_BOLT, ASH_CLEAVE, PRIMORDIAL_FLAME và HIT phát từ hành động/hit được chấp nhận qua RoomAudioBridge.

## Kiểm tra

- Gradle `:core:test :lwjgl3:installDist`: **85 test, 0 failure, 0 error**; gồm 69 test trước đó và 16 test Phase1CombatTest.
- Unit/integration mới: công thức damage/crit/fixed raw, wind-up/miss/dead target, không auto attack, cone nhiều target/tường, preview/chi phí, skill meta và snapshot trang bị, first-contact AABB, sweep 15 FPS, max range khi tick lớn, pool 50 lần, reset/ownership, unload/reject, dedupe và thứ tự target.
- Integration đi qua phòng template thật bằng cả hai class. Công cụ đặt vị trí người chơi cạnh từng quái để chạy nhanh, nhưng mọi damage và kill đều từ đòn thường; không gọi trừ HP để clear. Cả hai đều tới PORTAL_READY, chỉ một portal, 58 vàng và 6 Soul tạm.
- Native `tools/preview-phase1.ps1`: **PHASE1_NATIVE_PASS**, chạy ứng dụng desktop với thư viện/assets từ installDist và working directory/save riêng ngoài IDE. Kiểm tra touchDown/touchUp/giữ chuột, Q/xác nhận/Esc, mana, accepted death reward, HUD, resize 1280×720→1000×800 và letterbox. Không thay save chính.
- Native fixture chỉ bố trí vị trí người chơi và tắt crit để đo damage chính xác; damage thực sự từ input, wind-up, collision và queue. Không có phím gian lận mới trong runtime. Âm thanh được tắt ở native smoke này; chưa coi nghe mix là đạt.
- Lần native đầu có cảnh báo AccessDenied của javac khi đóng JAR trong môi trường hạn chế dù test desktop chạy qua; đã chạy lại toàn bộ script với quyền đọc thư viện phù hợp và yêu cầu cả build/native pass.
- Đã xem ảnh fighter-cleave, mage-flame và resize trong `screenshots/phase1/`; các ảnh còn lại ghi lại hit/basic/preview.

## API cho phase tiếp theo

- `RoomPlaySession.combat()` là chủ sở hữu combat và được tick trước `RoomSession.finishCombatTick` để death/reward/cổng dùng kết quả damage thật.
- `RoomCombatRuntime.requestBasicAttack(id)`, `requestSkill(worldAim)`, `preview(worldAim)`, `context()`, `basicRemaining()`, `skillRemaining()`, `poolStats()`.
- `RoomCombatRuntime.stop()/close()` dọn transient state. Phase 2 bổ sung snapshot cooldown còn lại qua phòng cùng chapter, dash và i-frame; không reset chúng tùy tiện theo screen.
- `DamageEvent.fixed(...)` nhận raw damage cùng crit đã snapshot; C không chuyển số raw thành coefficient rồi nhân power lần nữa.
- `DamageCalculator.calculateFinalDamage` nhận thêm randomValue; nguồn cũ B/C cần dùng chữ ký này khi review. Skill tryCast phải nhận context của runtime để có execution; constructor context chỉ có time phục vụ preview/kiểm tra không tạo combat.

## Phạm vi còn lại

- Phase 2: hồi tài nguyên theo phần lẻ, dash, i-frame sau hit, trạng thái không thể hành động và giữ cooldown qua phòng. Vì vậy phần bất tử của AC04 và các AC08/19 chưa được đánh dấu hoàn thành.
- Phase 3: nối AI/controller/EnemyAttackSink. Hiện quái/boss chưa tự di chuyển hoặc gây damage.
- Phase 4: nghiệm thu chiến dịch, checkpoint, source shop và lỗi lưu bằng đối thủ thực sự hoạt động.
- Phase 5: ghép animation/VFX, nghe mix, chơi cả chiến dịch, cân bằng/đo FPS và ZIP nghiệm thu. 85 test và native fixture không thay thế lượt chơi này.

## Cách mở bản local

Cần Java 21 trở lên. Từ thư mục bản sao chạy:

```powershell
.\gradlew.bat :lwjgl3:installDist
```

Mở `lwjgl3/build/install/pyralis/bin/pyralis-review.bat`. Save review dùng `%LOCALAPPDATA%/Pyralis-Review`, khác save thường; nếu từng dùng review E5 thì có thể thấy profile review cũ. Native smoke dùng save ngẫu nhiên riêng và không sửa cả hai profile đó.

WASD di chuyển; click địch để đánh một lần; Q ngắm rồi click để dùng skill; phải/Q/Esc hủy ngắm; 1/2 dùng bình; E mở lựa chọn khi đứng gần cổng. Space được nối ở Phase 2. Hiện muốn đánh phải tự đến gần quái vì AI chưa được bật.
