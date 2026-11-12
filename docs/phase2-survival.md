# Phase 2 — Tài nguyên, lướt và đồng hồ combat

> Bản ghi ở mốc phase tương ứng. Trạng thái AI hiện tại và kết quả mới xem [Phase 3](phase3-enemies.md).

Ngày 13/11/2026. Nhánh local `codex/bcd-local-playtest`, trong `Pyralis-BCD-Playtest`, nối tiếp Phase 1 `ae22355`. Đã triển khai và kiểm tra Phase 2; chưa push/merge nhánh thử. AI/controller chưa được nối vào runtime, thuộc Phase 3.

## Hành vi đã hoàn thiện

- Hồi mana theo chỉ số từng class; stamina 20/giây, chỉ hồi sau 1 giây kể từ lần tiêu stamina gần nhất. Dùng phần lẻ tích lũy, không làm tròn từng fixed tick. Không hồi HP. Thanh đầy không tích trữ hồi dư để dùng sau; bình hồi đầy cũng xóa phần lẻ của thanh đó.
- Space theo WASD; đứng yên theo hướng nhìn gần nhất. Tiêu 25 stamina, cooldown 0,80 giây, lướt 0,18 giây ở tốc 9 tile/giây. Hướng khóa khi bắt đầu, chuẩn hóa chéo; không va chạm thân quái và không tự gây damage.
- Sweep hitbox đến vật cản đầu tiên để dừng lướt, không trượt chéo dọc tường. Nếu gặp tường sớm, lượt lướt và khoảng miễn sát thương của nó kết thúc sớm; cooldown/chi phí vẫn giữ. Đây là quy tắc cụ thể hóa trường hợp dừng sớm trong SPEC.
- 0,12 giây đầu lướt miễn sát thương. Sau một hit hợp lệ, có 0,25 giây bảo vệ với cả vật lý/phép. Rule đặt trước phép tính damage/crit trong CombatSystem; hit bị từ chối không roll crit, không sửa HP, không phát HIT. Dùng timestamp của hit và thứ tự queue ổn định để xử lý nhiều hit cùng tick.
- Lướt hủy pending wind-up và ngắm, giữ cooldown đòn đã bắt đầu. Trong lúc lướt chặn basic attack, skill, bình và bật ngắm mới. Đạn đã phóng trước khi lướt vẫn theo vòng đời bình thường.
- Nháy sprite khi được bảo vệ; HUD có trạng thái/cooldown lướt, thiếu stamina và cooldown bình. Hiệu ứng lướt đầy đủ còn ở Phase 5.
- Bình chỉ dùng khi ACTIVE, nhân vật sống, không lướt và thanh tương ứng thiếu. HP/MP dùng chung cooldown 1 giây. Thất bại không tiêu bình hoặc đặt cooldown. Sửa hành vi cũ cho dùng bình ở PORTAL_READY và hai bình liền nhau cho đúng mục 9.2 SPEC.

## Đồng hồ và chuyển phòng

- RoomPlaySession.simulationTime chỉ tăng trong ACTIVE. Countdown vào phòng chỉ tiêu thời gian loading; nếu một tick vượt countdown thì chỉ phần thời gian còn lại được tính combat.
- Pause, shop, truyện, modal cổng và mất focus đóng gate của session/executor; không chỉ chặn bàn phím trong UI. Không di chuyển, hồi tài nguyên, xử lý đạn, wind-up hoặc giảm cooldown trong lúc bị chặn.
- Sau clear, nhân vật còn đi tới cổng được nhưng clock combat đứng yên. Đạn/pending action được dọn; tài nguyên/cooldown không hồi miễn phí. Animation đi bộ có thời gian trình bày riêng để không bị đứng hình khi đi tới cổng.
- `CombatCarryover` là snapshot chỉ trong bộ nhớ, không thêm vào save schema: cooldown đánh thường/skill/lướt/bình, phần lẻ mana/stamina, độ trễ hồi stamina, thời gian bảo vệ sau hit còn lại và hướng nhìn. Không chuyển đạn, target, wind-up hoặc lượt lướt đang diễn ra.
- Khi Đi tiếp trong cùng chapter, GameScreen → PyralisGame.openRoom → RoomPlaySession nhận currentVitals + carryover. Loading của phòng mới không làm giảm các timer. Kiểm tra class khi khôi phục.
- Sang chapter mới/Retry/Continue từ checkpoint dùng vitals checkpoint đầy và timer mới bằng 0. Mở shop/lưu truyện không reset timer; lỗi chuyển cảnh không bỏ cooldown. Không thay schema save hoặc luật bank Soul.
- Khi chết, session dọn đạn và dừng combat trước fade; retry tạo session mới.

## Code/API

- `PlayerResources`: tích lũy phần lẻ và trì hoãn hồi stamina.
- `PlayerDash`: hướng nhìn, hướng lướt khóa, swept body movement, cooldown và khoảng bảo vệ của lượt lướt.
- `PlayerProtection`: thời hạn 0,25 giây sau hit.
- `PlayerSurvival`: phối hợp trạng thái người chơi, bình và snapshot.
- `CombatSystem.allowHit`: rule nhận hit trước RNG/damage. B/C phải gửi hit qua queue của room, không trừ trực tiếp HP để bỏ qua bảo vệ.
- `RoomCombatRuntime.requestDash`, `move`, `queueDamage`, `canAct`, `canUsePotion`, `isDashing`, `isInvulnerable`, `snapshot/restore`.
- `RoomPlaySession.setGameplayBlocked`: gate dùng cho modal/focus, được GameScreen cập nhật khi đổi overlay.
- `PyralisGame.openRoom(campaign, entryVitals, entryCombat)` chỉ dùng carryover khi đi cùng chapter. Overload cũ vẫn nhận null cho trường hợp mới/checkpoint.

## Kết quả kiểm tra

- **102 JUnit test, 0 failure/error**: 85 trước đó +17 Phase2SurvivalTest. E5AudioTest được cập nhật để kiểm tra việc từ chối MP ngay sau HP và chấp nhận sau 1 giây theo SPEC.
- Kiểm tra mới: hồi tài nguyên ở 30/60/120 bước mỗi giây, không bank ở max, khoảng lướt 1,62 tile/đường chéo/hướng nhìn/tường, không dash damage, cooldown/thiếu stamina, hủy wind-up, mốc 0,12/0,25 giây, nhiều loại damage cùng tick, không roll crit khi bị bảo vệ, loading/modal/clear freeze, bình, dọn đạn khi chết và carryover/Retry/Continue/checkpoint chapter mới.
- `tools/preview-phase2.ps1`: **PHASE2_NATIVE_PASS** từ installDist, working directory/save riêng ngoài IDE. Phím WASD/Space/Q/1/2/E/Esc và nút Đi tiếp/Thử lại đi qua input/UI thực.
- Native kiểm tra pause giữa lượt lướt (gồm render pause 10 giây), tổng khoảng đi không đổi, ngắm bị hủy, bình bị chặn lúc lướt, shared cooldown, giữ cả bốn cooldown/vitals qua cổng R1→R2, loading không ăn cooldown, Retry đầy tài nguyên/timer 0 và pháp sư lao vào tường.
- **Fixture được ghi rõ:** AI chưa bật, nên native bơm hai hit để đo miễn sát thương và đặt HP/MP/vị trí/crit; clear địch trực tiếp để chuẩn bị chuyển phòng. Nó kiểm tra phòng/cổng/Retry thật nhưng chưa chứng minh combat chiến dịch đầy đủ.
- Hồi quy `preview-phase1.ps1`: **PHASE1_NATIVE_PASS**. Cập nhật assertion mana sau skill để tính cả hồi mana thực; vẫn kiểm tra chi phí ngay lúc cast.
- Hồi quy `preview-e5.ps1`: **E5 REAL-AUDIO native smoke PASSED**, settings/mute/focus, menu/pause, bình/shop/cổng/Retry/truyện/bank. Tool tách thời điểm uống HP và MP để tuân thủ shared cooldown; không bỏ rule để giữ fixture cũ. Cần người nghe mix ở Phase 5.
- Đã xem `phase2-dash`, `phase2-room-carryover`, `phase2-wall-stop` trong `screenshots/phase2/`. Có thêm ảnh pause, bình, bảo vệ sau hit, cổng đóng băng, chết và Retry.

## Mở bản thử

Có thể mở `lwjgl3/build/install/pyralis/bin/pyralis-review.bat` bằng Java 21+. Save review tách khỏi save thường. Các công cụ native dùng profile ngẫu nhiên riêng, không sửa profile review hoặc save chính.

WASD di chuyển, Space lướt, click địch đánh, Q ngắm/click dùng skill, 1/2 uống bình, E dùng cổng, Esc hủy ngắm/pause. Quái vẫn đứng yên cho tới Phase 3, nên đây chưa phải lượt chơi cân bằng hay nghiệm thu cả chiến dịch.
