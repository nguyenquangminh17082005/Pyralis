# Kế hoạch hoàn thiện B/C/D để chơi thử trên máy

Ngày 13/11/2026. Phase 1–4 đã triển khai/kiểm tra. Phase 5 đã triển khai hình/tiếng, kiểm tra tự động và đóng gói; còn chờ chơi thử/nghe bằng người thật và máy thứ hai. Xem [Phase 5](phase5-playtest.md). Kết quả tại [phase1-combat.md](phase1-combat.md), [phase2-survival.md](phase2-survival.md), [phase3-enemies.md](phase3-enemies.md) và [phase4-campaign.md](phase4-campaign.md).

## Bản làm việc và trạng thái xuất phát

- Thư mục riêng: `Pyralis-BCD-Playtest`, nhánh local `codex/bcd-local-playtest`, bắt đầu từ E5 `1051750`.
- E5 trong `Pyralis` giữ làm mốc đối chiếu. Chưa push hoặc merge nhánh thử này.
- Lúc lập kế hoạch có ba file sửa dở từ lượt bị ngắt: `Projectile.java`, `ProjectileSkill.java`, `RoomCombatRuntime.java`. Các draft đã được rà và thay bằng triển khai Phase 1 có kiểm tra; không sử dụng AI/hồi tài nguyên dở trong draft.
- B: MeleeEntity/RangedEntity còn trả null; ConeSlashSkill mới có pseudo-code; runtime chưa thực thi đánh thường/cast/đạn.
- C: đã có MobController/BossController/pathfinding và definitions; chưa nối tick và EnemyAttackSink vào vòng chơi thật.
- D/E3/E4: đã có reward, shop, Soul, checkpoint, migration và truyện. Cần nghiệm thu lại bằng sự kiện combat thật; chỉ sửa nơi kiểm tra phát hiện lỗi.
- Bộ test bản E5 đã chạy thành công từ cache trước khi sửa draft. Đây không phải kết quả kiểm tra bản sửa B/C/D.

## Phase 1 — Đã triển khai và kiểm tra: combat người chơi và projectile thật (B, phối hợp A/E)

**Đầu ra:** cả hai class có thể tiêu diệt mục tiêu trong phòng bằng đòn thường và skill đúng luật.

- Rà draft, thống nhất một chủ sở hữu xử lý đòn, wind-up, cooldown và damage; giữ model entity và DamageCalculator chung, không đặt luật chiến đấu vào UI.
- Click chọn địch đồng thời yêu cầu đúng một đòn; giữ chuột không lặp; click cooldown/ngoài tầm/bị che bị bỏ qua. Target theo thứ tự vẽ và ID ổn định; target chết được xóa.
- Đấu sĩ wind-up 0,10 giây, chỉ đánh target đã chọn; kiểm tra lại sống/tầm/đường nhìn lúc chạm đòn.
- Pháp sư wind-up 0,12 giây, bắn theo vị trí target lúc phóng; đạn không tự đuổi mục tiêu.
- Hoàn thiện Trảm Tro và Mũi Lửa Khởi Nguyên; Q/ngắm/xác nhận/hủy, kiểm tra chi phí/cooldown trước khi tiêu. Hướng không hợp lệ không được mất mana.
- Dùng một bộ va chạm đạn và Object Pool: tìm vật cản đầu tiên, dừng tại tường/địch đầu/tầm tối đa, trả pool/reset khi đổi phòng hoặc Retry. Không giữ chung Position của đạn và chủ bắn.
- Một pipeline nhận cả damage theo hệ số và raw damage cố định của boss, roll crit được truyền vào để kiểm tra có thể lặp lại, thứ tự hit ổn định. Hit mỗi target tối đa một lần, không friendly fire.
- Hiển thị đạn/vùng chém tối thiểu để chơi thử và trả kết quả thất bại ngắn trên HUD.

**Điều kiện qua:** AC02–07 và phần damage của AC32 đạt; có thể hạ mục tiêu bằng cả hai class, không gọi trực tiếp trừ HP để thay thao tác chiến đấu trong game.

## Phase 2 — Đã triển khai và kiểm tra: tài nguyên, lướt và đồng hồ combat (B, phối hợp A/D)

**Đầu ra:** bộ điều khiển người chơi đầy đủ, không hồi hoặc bỏ qua cooldown sai thời điểm.

- Hồi mana/stamina theo tích lũy thời gian, không làm tròn từng fixed tick khiến hồi tài nguyên bằng 0. Không tự hồi HP.
- Space: trừ 25 stamina, cooldown 0,80 giây, lướt 0,18 giây ở tốc 9 tile/giây; dừng ở tường. Lướt không tự gây damage.
- Bất tử 0,12 giây đầu lướt và 0,25 giây sau một hit hợp lệ; dùng cùng kiểm tra nhận damage, có nháy hình báo hiệu.
- Lướt hủy wind-up/ngắm, không hoàn cooldown; chặn đánh/skill/bình khi lướt.
- Chỉ combat ACTIVE chạy hồi tài nguyên/cooldown/đạn/AI. Pause, shop, truyện, cổng đã mở và mất focus không cho hồi miễn phí hoặc chạy bù.
- Sang phòng cùng chapter giữ tài nguyên và cooldown còn lại; sang chapter mới/Retry bắt đầu đầy tài nguyên và cooldown bằng 0. Dọn pending input/đạn cũ đúng vòng đời.

**Điều kiện qua:** AC08, AC19, phần pool của AC12 và các mốc thời gian nêu trên đạt; HUD hiển thị cooldown thật.

## Phase 3 — Đã triển khai và kiểm tra: quái thường và ba boss hoạt động (C, phối hợp B/A/E)

**Đầu ra:** phòng có đối thủ thực sự di chuyển, báo đòn và gây damage qua hệ combat chung.

- Nối MobController vào fixed tick cho Lính Tro, Cung Thủ Tàn, Tu Sĩ Lạc Hồn; phát hiện/bị khiêu khích, tìm đường, giữ cự ly, tách nhẹ và va chạm tường.
- Nối EnemyAttackSink: melee, cone, projectile và dash impact; raw damage của C không bị nhân thêm attack power/chapter lần nữa.
- Nối ba BossController, đúng chuỗi đòn, telegraph/recover và phase 2 tại HP ≤50%; boss lao không xuyên tường và mỗi lượt lao chạm người chơi tối đa một lần.
- Hiện telegraph và phase từ trạng thái controller thật; báo rõ nguy hiểm trước khi damage. Quái ngoài camera vẫn cập nhật và có thể tìm đến người chơi.
- Kiểm tra thứ tự damage/death, đạn của chủ đã chết và dọn controller khi unload theo quy tắc SPEC; không phát kill từ việc dispose.

**Điều kiện qua:** cả ba mob và ba boss gây damage có thể né được; phòng không kẹt vì địch sau vật cản; AC09, AC24, AC30 và phần AI của AC12 đạt.

## Phase 4 — Đã triển khai và kiểm tra: luồng chiến dịch thật, loot và checkpoint (D, phối hợp B/C/E)

**Đầu ra:** chơi từ phòng này qua phòng khác bằng combat, giao dịch và lưu thật.

- Nối death hợp lệ → thưởng vàng/Soul một lần → đếm địch → cổng hoặc truyện. Mob/boss không rơi vật phẩm; hiệu ứng bay về HUD không cộng ví lần thứ hai.
- Kiểm tra người chơi/boss chết cùng tick: ưu tiên thua, không thưởng boss/truyện/cổng. Combat dừng ngay khi chết.
- Đi qua R1/R2 để mở shop từng chapter; đủ 8 món hợp class, kiểm tra tồn kho/vàng/cap bình và thay modifier không cộng dồn.
- Đi qua shop sau boss vẫn thuộc chapter nguồn; mua xong mới bank Soul và tạo checkpoint chapter mới.
- Chết/Retry/về menu/Continue: rollback đúng phần session, giữ nâng cấp đã mua; lưu truyện không bank Soul. Lỗi lưu cho thử lại và không commit một phần.
- Chạy luồng đủ ba chapter, ba ký ức, Nhật ký và thắng cuối. Dùng dữ liệu thực tế để sửa lỗi tích hợp nếu có; không viết lại hệ lưu đã có chỉ để đổi kiến trúc.

**Điều kiện qua:** AC10–18, AC20–21, AC26–29 và AC33 được kiểm tra cùng combat; có bản chiến dịch chạy từ menu tới thắng/thua.

## Phase 5 — Đã triển khai; chờ xác nhận người chơi: hình/tiếng, bản đóng gói và chơi thử trên máy (A/E, phối hợp B/C/D)

**Đầu ra:** ZIP chạy ngoài IDE, có danh sách kết quả và lỗi còn lại để nhóm review.

- Nối sprite/animation, hiệu ứng chém/đạn/skill và audio vào sự kiện đã được chấp nhận; không gây damage từ animation, không phát tiếng từ click thất bại hoặc phát trùng death.
- Kiểm tra input xuyên UI, ngắm/hitbox/tỉ lệ/camera/resize; màn chết xám khoảng 0,4 giây và bảng giữ màu, Retry không mang input/đạn/voice cũ.
- Chạy các test phù hợp từng thay đổi và kiểm tra desktop bằng bản đóng gói. Công cụ tự động không thêm phím gian lận vào runtime.
- Chơi xuyên chiến dịch bằng cả hai class; ghi riêng kết quả tự động và phần người chơi cần xác nhận. Cân lại độ khó/giá/thu nhập khi có dữ liệu chơi thật.
- Đo FPS trên máy này và ghi cấu hình thực; kiểm tra nhiều lần đổi phòng/Retry và vòng đời pool/tài nguyên. Mục tiêu 60 FPS chưa được coi là đạt trước khi đo.
- Đóng gói ZIP dùng thư mục save thử riêng; cung cấp hướng dẫn mở, nút điều khiển, kết quả kiểm tra và điểm còn cần B/C/D review.

**Điều kiện qua:** AC23, AC25, AC31 và toàn bộ lỗi chặn vòng chơi được xử lý; ZIP mở được ngoài IDE trên máy hiện tại. Máy thứ hai và nghe/đánh giá bằng người thật chỉ đánh dấu sau khi có người thực hiện.

## Cách thực hiện từ tin nhắn tiếp theo

Phase 1–5 đã triển khai và có kiểm tra tự động. Bước tiếp theo là người dùng chơi ZIP theo [checklist](phase5-manual-checklist.md), sau đó sửa lỗi/cân bằng dựa trên phản hồi. Mỗi phase có kiểm tra riêng, không chờ cuối mới build. Trước mỗi phase thông báo model phù hợp với chi phí và việc người dùng cần làm. Việc chọn model thực tế do người dùng thực hiện trong ứng dụng; không hứa model nào không mắc lỗi.

Trong Phase 1–4, người dùng chưa cần thao tác ngoài máy. Phase 5 cần người dùng chơi thử và nghe âm thanh; nếu có máy khác thì chạy thêm bản ZIP. B/C/D review sau khi có bản cụ thể và kết quả kiểm tra; việc họ accept vẫn tách khỏi việc code đã chạy local. Push/PR/merge được báo đúng trạng thái, không tự coi commit local là đã lên GitHub.
