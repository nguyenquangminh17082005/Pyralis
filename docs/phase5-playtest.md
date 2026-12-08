# Phase 5 — Animation, hiệu ứng, hiệu năng và bản chơi thử

13/11/2026. Nhánh local `codex/bcd-local-playtest`, bản sao `Pyralis-BCD-Playtest`, nối tiếp Phase 4 `7d5e6ad`. Đã triển khai và kiểm tra tự động; bản ZIP sẵn sàng để người dùng chơi. Chưa đóng nghiệm thu thủ công, chưa push/merge hoặc sửa nhánh riêng B/C/D.

## Đã hoàn thiện

- Nhân vật dùng pose attack/skill từ spritesheet đã chuẩn hóa. Pose bắt đầu khi action được chấp nhận, kéo dài 0,20 giây với đấu sĩ và 0,24 giây với pháp sư; skill dùng lại animation đánh. Pose không quyết định wind-up, cooldown hoặc damage. Click sai/cooldown không khởi động lại pose; lướt hủy pose đòn đang chuẩn bị.
- Nối năm strip có sẵn: chém thường 0,12 giây, Trảm Tro 0,20 giây, đạn thường pháp sư, Mũi Lửa Khởi Nguyên và lóe trúng đòn 0,12 giây. Dùng metadata frame/anchor và lọc Nearest; không tạo ảnh mới hoặc đổi nguồn credits.
- Vệt chém xoay theo hướng đòn, Trảm Tro scale theo tầm 2,2 tile. Đạn xoay theo vận tốc, điểm neo là đầu đạn và scale theo bán kính đã chốt; snapshot có hướng và thời điểm sinh để renderer không giữ đối tượng pool. Đạn địch giữ màu vật lý/phép khác nhau, báo đòn boss vẫn rõ.
- Hit-flash chỉ tạo sau damage thực sự được áp dụng; đòn trùng/miễn sát thương không tạo thêm flash. Danh sách impact giới hạn 64, chỉ là dữ liệu hình ảnh. Visual dùng đồng hồ simulation nên pause/shop/truyện không chạy tiếp; stop/clear/death/unload dọn toàn bộ.
- Năm texture hiệu ứng tải một lần cho mỗi renderer phòng và dispose theo phòng; không tải theo đòn/frame. Audio tiếp tục tải 20 Sound một lần cho toàn game, combat voice theo action/hit hợp lệ từ Phase 1–3. Không đổi damage, giá, loot, chỉ số hoặc AI để làm test qua.
- README trong ZIP đã cập nhật luật, nút điều khiển và việc người chơi cần kiểm tra; bản `pyralis-review.bat` dùng save thử riêng. Các ghi chú E1–E5 là mốc lịch sử, trạng thái bản local hiện tại nằm trong tài liệu Phase 1–5.

## Kiểm tra đã qua

**132 JUnit test, 0 failure/error.** Năm test mới xác nhận pose không bị click bị từ chối kéo dài, pause đóng băng visual, dash hủy wind-up không sinh hit, flash theo applied damage/i-frame/dedupe, snapshot đạn không giữ pool member, danh sách bounded và stop dọn sạch.

`tools/preview-phase5.ps1 -FromZip`: **PHASE5_NATIVE_PASS**. Chạy từ ZIP giải nén, working directory/save riêng ngoài thư mục runtime, cửa sổ thật và audio bật. Kiểm tra pose/strip bằng đòn input thật, pause/focus, resize 1000×800, 20 vòng mở/đóng phòng, pool cân bằng và sound không tải lại; sau cùng để AI thật hạ người chơi và xác nhận grayscale đạt 1, bảng thua giữ màu. Phần kiểm tra hình có đặt vị trí người chơi để quan sát đòn; phần đo hiệu năng vào trực tiếp phòng thử với chỉ số mặc định. Đây không phải lượt chơi chiến dịch do người thật hoàn thành.

Hồi quy sau ghép hiệu ứng:

- `preview-phase1.ps1`: **PHASE1_NATIVE_PASS** — input, đòn từng click, giữ chuột, hai skill, mana, reward, HUD/resize/letterbox với AI bật.
- `preview-e5.ps1 -FromZip`: **E5 REAL-AUDIO native smoke PASSED** — thiết bị audio, 20 Sound/Music, settings, mute/focus, shop, potion, story/bank. Fixture traversal cũ của công cụ này không dùng làm chứng minh chiến dịch.
- `preview-phase4.ps1`: **PHASE4_NATIVE_PASS** — cả hai class hoàn thành 24 phòng phân biệt bằng combat/AI thật, không tăng chỉ số; 27 lượt gồm hai lượt clear chơi lại và một lượt cố ý đứng yên để AI hạ người chơi, sau đó Retry. Rollback, lỗi lưu/thử lại, source shop, truyện, bank cuối, Nhật ký và nâng cấp bằng Soul kiếm được tiếp tục đúng.

Đã xem ảnh Trảm Tro, đạn skill pháp sư và màn chết xám/UI giữ màu. Ảnh minh họa nằm trong [screenshots/phase5](screenshots/phase5/); CSV hồi quy chiến dịch ở [phase5-native-playthrough.csv](phase5-native-playthrough.csv).

## Hiệu năng đo trên máy này

Windows 10 Pro 19045; Intel Core i7-6820HQ; khoảng 32 GB RAM; Java 25.0.2. Máy có NVIDIA Quadro M1000M và Intel HD 530 nhưng OpenGL thực tế báo **Intel HD Graphics 530**, driver 30.0.101.1340. [Cấu hình](phase5-machine.json), [OpenGL](phase5-graphics.txt), [CSV đầy đủ](phase5-performance.csv).

Cửa sổ hiện, audio bật, vsync tắt, giới hạn 60 FPS. Mỗi frame một tick combat bình thường 1/60 giây cùng pilot dùng action thường, render world/HUD và `glFinish` để tính cả thời gian chờ GPU. Mỗi cảnh bỏ 120 frame làm nóng, đo 360 frame. `observedFps` tính từ khoảng thời gian thực giữa hai frame, không lấy cấu hình 60 làm kết quả. Thời gian xử lý không gồm chờ giới hạn FPS; khoảng giữa frame có gồm chờ.

| Cảnh | Kích thước thực | FPS trung bình | Xử lý trung bình | P95 xử lý | P99 xử lý |
|---|---|---:|---:|---:|---:|
| Đấu sĩ, phòng khởi đầu 7 mob | 1280×720 | 60,00 | 3,142 ms | 3,805 ms | 4,197 ms |
| Pháp sư, phòng khởi đầu 7 mob | 1280×720 | 60,00 | 2,742 ms | 3,204 ms | 3,497 ms |
| Pháp sư, Ý Thức Vua Cũ | 1280×720 | 60,00 | 2,833 ms | 3,348 ms | 3,860 ms |
| Pháp sư, cửa sổ lớn | 1920×1055 | 60,00 | 4,461 ms | 5,890 ms | 6,631 ms |

P95 nghĩa là 95% mẫu có thời gian không vượt giá trị đó. Cảnh cuối yêu cầu 1920×1080 (nhãn `mage-1080p` trong CSV) nhưng Windows giới hạn client còn 1920×1055; không coi đây là phép đo 1080p đầy đủ. Khoảng giữa frame P95 là 16,717–16,775 ms.

Kết quả hỗ trợ mục tiêu 60 FPS trong bốn đoạn đo sau warm-up trên máy này. Không suy ra toàn bộ phiên chơi luôn 60 FPS, maximum FPS, hiệu năng máy khác hoặc không có rò bộ nhớ. Java heap peak là số quan sát, tăng giữa các cảnh có thể do chưa GC; 20 vòng lifecycle xác nhận cleanup/pool, không phải phép đo leak dài hạn. Tải phòng/khởi động và resize không nằm trong cửa sổ đo.

## Bản đóng gói và chạy lại

ZIP: `lwjgl3/build/distributions/pyralis-0.1.0.zip`, có `bin/lib/assets`, hướng dẫn và tài liệu kiểm tra. Cần Java 21+; Java không nằm trong ZIP. Giải nén toàn bộ rồi mở `bin/pyralis-review.bat`, save ở `%LOCALAPPDATA%/Pyralis-Review` (fallback `%USERPROFILE%/.pyralis-review`). Không cần IDE/Gradle khi chơi. Hash SHA-256 đi cạnh ZIP ở file `.zip.sha256`.

```powershell
.\gradlew.bat -g ..\.gradle-home :core:test :lwjgl3:distZip
.\tools\preview-phase5.ps1 -GradleUserHome ..\.gradle-home -FromZip
```

Pilot, thiết lập vị trí/đi thẳng phòng thử, thao tác lỗi lưu và benchmark chỉ ở test/tools. Game không có phím kill/win/thêm tiền hoặc chế độ tự chơi. ZIP không chứa nguồn/công cụ thử hay save cá nhân. Công cụ Java test được biên dịch ngoài ZIP để chạy kiểm tra bản phát hành.

## Phần còn chờ người dùng/nhóm

Theo [checklist chơi thử](phase5-manual-checklist.md): hoàn thành cả hai class bằng tay, đánh giá độ khó/thu nhập, nghe mix trên loa/tai nghe, thử phiên 15–20 phút, và một máy thứ hai ngoài IDE. Các phần này vẫn **chưa xác nhận**; AC25 manual và nghiệm thu cuối chưa đóng. Không chỉnh giá/độ khó chỉ vì pilot thắng được. B/C/D còn cần review triển khai trước merge; các request cũ không tự được coi là accept.
