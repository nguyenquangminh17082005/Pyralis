# E5 — âm thanh, thiết lập và gói review

12/11/2026. Nhánh `codex/part-e5-audio`, dựa trên E4 `a9b1f8e`. Phần audio/UI đã nối service thật; E5 chưa đóng vì B/C combat/AI, nghe trên loa/tai nghe, cân bằng và chạy máy thứ hai còn chờ. Không coi fixture là bản chơi chiến dịch hoàn chỉnh.

[PR E5 #12](https://github.com/nguyenquangminh17082005/Pyralis/pull/12) đang mở vào `codex/part-e4-story`; đã yêu cầu B/C/D review và cập nhật request #2/#3/#4. Chưa merge.

## Đã triển khai

- AudioCatalog đọc manifest `assets/data/audio.json`; LibGdxAudioOutput tải đúng20 Sound một lần, stream một Music loop. PyralisGame sở hữu và dispose audio; screen không tạo Sound theo đòn/frame. Nếu thiết bị/asset audio lỗi, báo trạng thái trong Thiết lập và cho game chạy tiếp; không giả báo đã nghe được.
- AudioService áp `master × sfx × gain cue`, nhạc `master × music × gain track`. Dùng đồng hồ monotonic thực cho throttle UI khi gameplay pause. Có minInterval/maxVoices từng cue, ngân sách8 combat/16 tổng, dedupe event có ID trong scene (lịch sử tối đa4096), ưu tiên player-hurt/boss-warning hơn hit. Không giữ hàng đợi để phát bù.
- Pause/shop/truyện/thua khóa combat audio và dừng combat voice cũ; UI vẫn có tiếng. Mất focus dừng voice và pause nhạc; quay lại nhạc resume nhưng gameplay vẫn chờ Chơi tiếp. Chuyển screen/Retry dừng voice cũ và reset lịch sử scene; đóng game dispose một lần.
- UI hover phát khi vào nút khả dụng, không theo frame. Generic click phát sau điều hướng để không bị cắt ngay bởi scene cleanup. Nút giao dịch mua/nâng/confirm bỏ generic click để không chồng shop-buy; transaction thành công/lỗi phát cue riêng.
- Shop/nâng dùng kết quả service thật; portal dùng handle D thật; enemy/boss death dùng RewardEvent sau tick đã được D xác thực; player-hurt đọc HP giảm; defeat/victory phát một lần khi vào flow thật (victory sau commit lưu). Animation/click chọn mục tiêu/Q preview không tự phát tiếng đòn.
- Phím1/2 gọi PotionService, chỉ tiêu khi player sống, room ACTIVE/PORTAL_READY và HP/MP chưa đầy; hồi40 theo EconomyCatalog, không tiêu bình ở pause/full/dead. Chỉ khi thành công mới phát potion cue. Nối này dùng CampaignSession/B Vitals hiện có, cần B/D review.
- CombatAudioEvent + RoomAudioBridge là đầu vào cho B/C: chỉ phát sau attack/projectile spawn/hit/dash/telegraph đã được chấp nhận; kiểm tra roomInstanceId/current ACTIVE/overlay, dedupe event ID. Tám cue này chưa được phát tự động trong runtime vì basic attack/cast/projectile/AI còn TODO B/C. Native chỉ bơm event được đánh dấu fixture, không giả có combat thật.
- Menu bật Thiết lập và Credits. Pause có Âm lượng; mở settings vẫn pause, Esc không bật lại gameplay phía sau. Sliders tổng/SFX/nhạc preview ngay, Thử hiệu ứng, Lưu/Hủy. Hủy trả mix lúc mở; lưu chỉ settings.json riêng (có backup/temp/atomic replace), không sửa save chiến dịch; save lỗi giữ file cũ và cho thử lại. Schema tương lai không bị ghi đè.
- Credits ghi hai ảnh nhân vật gốc do người dùng tạo bằng **Meta AI** (xác nhận trong chat); các nguồn image_gen, Java primitives, Noto Sans/OFL và công cụ tổng hợp âm thanh tách riêng. `assets/data/credits.txt` dùng trong game; nguồn chi tiết tại [credits.md](credits.md).

## Nhạc nền tối thiểu

`assets/audio/music/embers-loop.wav`: **Embers Loop**,16giây, mono PCM16/22050Hz,705644byte. Hòa âm Am–F–C–G và chuỗi bell/sine gốc bằng RetroSynth; không dùng sample thu âm hoặc melody bên ngoài. Hai đầu waveform về0 để tránh click seam; vẫn cần nghe cảm giác nối vòng thực tế. Gain track0,25; music bus mặc định0,35, tổng0,8. Đây là mức nghe thử, chưa tuyên bố mix cuối.

Generator `tools/BuildAmbientMusic.java`; chạy `tools/build-ambient-music.ps1`. `BuildSfx.java` đã giữ cấu hình music mới khi tái tạo manifest, và `build-title-audio.ps1` tạo cả track. Không có tải nhạc/mạng/key trong game.

## Đầu vào B/C cần nối

```java
screen.acceptCombatAudio(new CombatAudioEvent(
    roomInstanceId, uniqueAcceptedActionId, CombatAudioEvent.Kind.BOSS_WARNING));
```

Nối callback `Consumer<CombatAudioEvent>` tại nơi ghép scene, ví dụ `screen::acceptCombatAudio`; B/C không cần giữ/import GameScreen trong domain/controller.

Kinds: SWORD_SWING, ASH_CLEAVE, MAGE_BOLT, PRIMORDIAL_FLAME, HIT, DASH, ENEMY_SHOT, BOSS_WARNING. Event ID ổn định, riêng từng action/spawn/hit; không gửi theo frame pose hoặc click chưa qua điều kiện. Room sai/overlay/delivery trùng bị bỏ, không phát lại sau resume. Player-hurt/death/portal/outcome đã nối bởi adapter E, tránh gửi lần hai từ B/C.

## Nghiệm thu đã chạy

**69 JUnit tests,0 failures/errors**:57 nền E4 +12 E5. E5 kiểm tra manifest/asset, gain product, dedupe/throttle không queue, pause UI/combat, mute/focus/music state, voice budget/priority/preemption, scene cleanup/dispose một lần, settings reload/IO failure/backup/future schema và không đụng save, potion không tiêu sai và room/audio scope.

`tools/preview-e5.ps1`: desktop native với **audio thật bật**, hồ sơ riêng, cwd ngoài repo và distribution assets. Đã tải20 Sound đúng một lần, Music thực sự playing/pause/resume; kiểm tra settings slider/save/cancel/mute/IO failure/retry, pause settings/Esc/focus không tick, Credits/resize, potion HP/MP, hai class audio hooks, portal/shop/defeat/Retry và story bank. Fixture damage/extra gold/traversal chỉ nằm trong tool, không có phím cheat runtime. Đây là xác nhận API/device phát/dừng, không phải đánh giá tai nghe.

Đã kiểm tra21 WAV mono PCM16/22050Hz, đầu/cuối0, peak/RMS hợp lệ từng file, track16giây. Generator tái tạo20SFX khớp byte; manifest JSON khớp dữ liệu (khác xuống dòng không đổi nghĩa).

Chạy lại `preview-e4.ps1` sau ghép audio: toàn bộ ba reader, journal, skip, IO retry, final bank/victory và Chơi mới vẫn qua. `:lwjgl3:distZip` tạo gói có bin/lib/assets; native E5 có tùy chọn kiểm tra từ ZIP giải nén thật:

```powershell
.\gradlew.bat :core:test :lwjgl3:distZip
.\tools\preview-e5.ps1 -FromZip
```

Ảnh review ở `docs/screenshots/e5/`, ảnh mới khi chạy tool tại `build/e5-smoke/screenshots`.

## Giao gói cho thành viên

Giải nén **toàn bộ** `lwjgl3/build/distributions/pyralis-0.1.0.zip`, giữ bin/lib/assets cạnh nhau; cần Java21 trở lên. Windows mở `bin/pyralis-review.bat`: dùng hồ sơ `%LOCALAPPDATA%/Pyralis-Review`, tách với save chơi thường. Launcher `pyralis.bat` vẫn là cách chạy hồ sơ bình thường. Gói ghi rõ enemy còn idle/click chỉ target, không gọi là bản chơi hoàn chỉnh.

## Còn cần người/owner thực hiện

- Người dùng/nhóm nghe SFX và loop trên loa/tai nghe: đòn thường/skill phân biệt được, nhạc không che báo đòn/bị thương, không chói khi nhiều tiếng; thử mute và chuyển focus. Bản này chưa có số đo mix thực tế hoặc xác nhận nghe của người dùng.
- Một thành viên chạy ZIP trên máy thứ hai ngoài IDE; ghi OS/Java/kết quả. Chưa có bằng chứng máy thứ hai.
- B/C nối event vào combat/AI thật, review PotionService/voice ownership; D review death/outcome/reward event. Sau đó cả nhóm đi hết chiến dịch với hai class để chốt E3.8/E5.2/E5.5. Các TODO vẫn được giữ rõ, không tự đánh dấu đạt AC25–33 từ smoke fixture.
