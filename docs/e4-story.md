# E4 — ký ức, nhật ký và kết thúc chiến dịch

12/11/2026. Nhánh `codex/part-e4-story`, từ E3 `02c7273`. Người dùng đã đồng ý viết theo outline SPEC vì file cốt truyện gốc ở Downloads không còn đọc được. Lời văn mới là bản chuyển thể của outline đã chốt, không được ghi là trích nguyên văn file gốc.

[PR E4 #11](https://github.com/nguyenquangminh17082005/Pyralis/pull/11) đang mở vào `codex/part-e3-economy`, đã yêu cầu B/C/D review. Chưa merge. [Đọc lời văn ba ký ức](story-content.md); bản runtime vẫn lấy từ JSON.

## Nội dung và dữ liệu

Nguồn chỉnh sửa: `assets/data/stories.json`, schema1 độc lập save schema2. StoryCatalog kiểm tra đủ ba ID/chapter/boss đúng thứ tự, title/paragraph không rỗng:

| ID | Boss | Tiêu đề | Nội dung |
|---|---|---|---|
| memory_01 | warden | Lời thề bên Cổng Tro | Người lính canh hạ khiên khi không còn ai cần được bảo vệ |
| memory_02 | priest | Những người không được ra đi | Nhà vua níu linh hồn bằng Ngọn Lửa; tư tế biến cứu rỗi thành giam cầm |
| memory_03 | old_king | Ngọn lửa cho ngày mai | Buông xiềng xích/vòng lặp, để Pyralis yên nghỉ và mở đường cho người sống |

Không thêm level/XP, phần thưởng hay cơ chế mới trong lời văn. Nhóm có thể sửa paragraphs trong JSON; giữ nguyên ID/mapping. Đã kiểm tra font nội dung có glyph của toàn bộ tiêu đề và lời văn.

## Reader và nhật ký

- StoryReader đo GlyphLayout bằng font ui20 và chiều rộng đọc thực tế; nếu vừa vùng400px UI thì hiển thị tĩnh. Nếu vượt thì có khoảng trống đầu/cuối và chạy từ dưới lên24px UI/giây trong ScrollPane có clipping. Ký ức1 thực tế vừa tĩnh; đoạn kết thực tế cuộn. Không chọn kiểu bằng số ký tự/story ID.
- Lần đọc sau boss có Tiếp tục/Bỏ qua; cả hai cùng gọi một service hoàn tất, không tự tăng phòng hoặc cấp thưởng. Bản dài có Tạm dừng chữ/Chạy tiếp chữ. Mất focus dừng cuộn, quay lại chờ người chơi bấm tiếp; gameplay không chạy trong reader/save gate.
- Menu bật Nhật ký. Danh sách ba chương ghi mở/khóa từ profile trên đĩa; tên/nội dung chưa mở không đưa vào UI. JournalService kiểm tra lại unlock khi yêu cầu replay, chỉ đọc file, không có API thưởng/lưu/bank. Xem lại dùng cuộn chuột/kéo thủ công, không tự chạy chữ.
- Dùng Stage/FitViewport/Skin và cơ chế navigate hiện có; không thêm scene manager thứ hai. Resize1000×800 giữ đủ nút, chữ Việt và vùng clipping. Click bỏ qua được kiểm tra qua touchDown/touchUp thật; input/aim/time debt được xóa trước khi trở lại cổng.

## Lưu và luồng sau boss

BossStoryService chỉ nhận room ở STORY đúng chapter/boss/story ID. BossStoryController gọi prepare một lần: lưu unlock thành công mới mở lời văn. Save lỗi hiện bảng Thử lưu lại/Về menu; không lặp IO mỗi frame hoặc giả báo mở khóa đã lưu.

CampaignTransactions.saveStory hợp nhất story với profile mới nhất, kiểm tra campaign/chapter checkpoint đang lưu còn khớp; không ghi đè phí/ranks mới, không chốt vàng/Soul tạm hoặc checkpoint giữa chapter. Bỏ qua vẫn giữ unlock đã lưu. Retry/Chơi mới giữ profile/nhật ký. Journal sau mở lại app đọc trực tiếp dữ liệu đó.

Boss1/2: đọc/bỏ qua → PORTAL_READY → cổng/shop chapter nguồn → chỉ khi Đi tiếp mới bank và chuyển chapter theo E3. Boss cuối: đọc/bỏ qua → giao dịch bank Soul +completedGame +checkpoint null thành công → màn Thắng. Save thắng lỗi giữ STORY/reader và Soul tạm để thử lại; không hiện Thắng sớm. Thắng có Chơi mới/Nhật ký/Về menu; Continue khóa khi checkpoint rỗng. Đọc lại không viết file và không nhận lại thưởng.

Player/boss chết cùng tick vẫn đi FAILED theo RoomSession đã kiểm tra ở E2/E3; không có reader hoặc story unlock/reward trong tick thất bại.

## Nghiệm thu

**57 JUnit tests, 0 failures/errors:** 47 nền E3 +10 E4. E4 kiểm tra mapping/nội dung; measured-height/24px/pause/manual replay; unlock trước display; skip giữ story/source shop; replay khóa/không ghi save; IO failure/retry không thưởng lặp; stale room/campaign không ghi đè; final bank đúng một lần, giữ rank/journal qua Chơi mới; journal đọc lỗi không thay file.

`tools/preview-e4.ps1` đã qua native hidden-window check bằng save ngẫu nhiên riêng, asset distribution và cwd ngoài repo. Kiểm tra thực tế: journal khóa → boss1 unlock save lỗi → thử lại → reader tĩnh → bỏ qua bằng click input thật → source portal/chapter2 → journal reload/read-only → boss2 → boss3 credits/pause/focus → final bank lỗi → thử lại → Thắng/all journal → manual wheel/resize → Chơi mới giữ Soul/story. Đã xem ảnh và kiểm tra glyph.

Native tool chủ động cấp damage và duyệt các phòng thường bằng fixture để đi tới boss. Nó chứng minh reader/UI/state/save thật hoạt động, **không chứng minh combat/AI hoặc độ khó**, vì các TODO B/C vẫn còn. Save người chơi mặc định không bị sửa.

```powershell
.\gradlew.bat :core:test :lwjgl3:installDist
.\tools\preview-e4.ps1
```

Ảnh review ở `docs/screenshots/e4/`; lần chạy mới xuất tại `build/e4-smoke/screenshots`. E4.1–5 đã triển khai/kiểm tra theo phạm vi trên; vẫn chờ B/C/D review và nghiệm thu trong trận có combat thật. E5 còn settings/audio/credits và lượt chơi hoàn chỉnh.

![Ký ức đầu hiển thị tĩnh](screenshots/e4/e4-memory01-static.png)
![Đoạn kết cuộn](screenshots/e4/e4-memory03-scrolling.png)
![Nhật ký đã mở](screenshots/e4/e4-journal-all-unlocked.png)
