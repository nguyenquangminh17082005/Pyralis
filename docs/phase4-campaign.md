# Phase 4 — Chiến dịch, phần thưởng và checkpoint

Ngày 13/11/2026. Đã triển khai và kiểm tra tại bản sao `Pyralis-BCD-Playtest`, nhánh local `codex/bcd-local-playtest`. Chưa push/merge. Không thay giá, chỉ số, loot hoặc độ khó trong phase này.

## Kết quả

- 127 JUnit test qua, không lỗi. Tám test mới kiểm tra chiến dịch và chặn giao dịch sai nguồn; bốn trường hợp đã tái hiện lỗi trước khi sửa.
- Kiểm tra core: cả đấu sĩ và pháp sư mặc định hoàn thành đủ 12 phòng mỗi class, AI và damage thật. Không tăng chỉ số, gọi kill hoặc thưởng tiền để vượt phòng. Pilot dùng đánh thường, skill, di chuyển, lướt, bình và mua bằng vàng kiếm được. Giá trị random 0,9 cố định tránh phụ thuộc crit may mắn.
- Kiểm tra desktop: mở game thật, dùng input UI cho menu/shop/cổng/truyện/Retry; pilot gửi thao tác combat thông thường. Hai class hoàn thành 24 phòng phân biệt. CSV có 27 lượt: thêm hai phòng chơi lại sau rollback và một lượt chủ động đứng yên để AI hạ nhân vật, sau đó bấm Retry thật.
- Desktop dùng profile thử riêng: đấu sĩ kiếm 90 Mảnh Hồn, pháp sư kiếm thêm 90; nâng HP đấu sĩ tốn 10, còn 170. Nâng riêng class, không đổi rank pháp sư. Nhật ký không thay nội dung save.
- Các kiểm tra desktop Phase 2, Phase 3 và E5 âm thanh thật cũng qua sau sửa đổi. Fixture cô lập của Phase 2 có chỉnh sát thương mob để kiểm tra tài nguyên; không dùng kết quả đó làm bằng chứng vượt chiến dịch.

## Những lỗi đã sửa

1. Phòng phải thuộc đúng campaign, chapter và room hiện tại trước khi thưởng, mở truyện, chuyển phòng hoặc thắng. Runtime ràng buộc chủ sở hữu ngay lúc tạo phòng; constructor độc lập vẫn hỗ trợ test cũ và ràng buộc ở lần hoàn tất hợp lệ đầu tiên.
2. Mọi chuyển phòng kiểm tra checkpoint trên đĩa, kể cả trong cùng chapter. Lệnh cũ sau khi bắt đầu campaign khác không được ghi đè phiên mới. Nguồn null/sai bị từ chối an toàn. Phòng boss cũ không được kết thúc campaign khác hoặc phòng hiện tại đã rollback.
3. Shop đóng được đánh dấu không còn hợp lệ. Callback UI chậm không mở lại shop hoặc mua tiếp; Esc đóng xác nhận trước rồi mới đóng shop. Dispose cũng đóng shop.
4. Sau truyện boss, bỏ lớp chặn trước khi chuẩn bị cổng, để cổng sẵn sàng ngay thay vì chờ thêm tick gameplay.

Giữ nguyên nguyên tắc lưu thành công rồi mới công bố trạng thái. Lưu truyện không bank Mảnh Hồn; chuyển chapter/thắng cuối bank đúng một lần. Shop sau boss vẫn là shop chapter nguồn.

## Các tình huống được kiểm tra

- Mob/boss chỉ thưởng vàng và Mảnh Hồn một lần; không tặng trang bị. Đợi thêm sau clear không tăng ví hay tạo thêm cổng.
- R2 mở shop từng chapter; chapter mới khóa lại. Đồ mua, vàng, bình và Mảnh Hồn tạm rollback đúng checkpoint khi chết hoặc về menu/Continue; nâng cấp đã lưu được giữ.
- Mua giáp bạc bằng vàng hai phòng đầu, về menu/Continue rồi kiểm tra trở lại giáp đồng và tài nguyên đầu chapter.
- Sau checkpoint chapter mới, kiếm phần thưởng rồi để AI hạ nhân vật; Retry giữ phần đã bank, bỏ phần tạm và khôi phục đồ/tài nguyên checkpoint.
- Chặn file lưu thật bằng đường dẫn tạm không ghi được: mở truyện, chuyển chapter, thắng cuối đều cho thử lại, không đổi save cũ hoặc bank một phần. Bỏ chặn và thử lại thành công, không thưởng lặp.
- Boss/người chơi cùng nhận hit chí tử trong một tick, kiểm tra cả hai thứ tự: FAILED, không thưởng boss/truyện/cổng. Test này có thiết lập HP thấp để tái hiện cạnh tranh sự kiện, không dùng để đánh giá độ khó.
- Hủy xác nhận mua bằng Esc, đóng shop, callback refresh sau mua và mở lại: không mua ngầm, không mở lại shop cũ.

## Bằng chứng và chạy lại

- [CSV core: 24 phòng](phase4-core-playthrough.csv).
- [CSV desktop: 27 lượt](phase4-native-playthrough.csv). `STORY` là trạng thái ngay sau boss, trước khi bank tại chuyển chapter/thắng cuối; `saved` là ví dùng chung của profile thử.
- [Đấu sĩ thắng](screenshots/phase4/fighter-victory.png), [pháp sư thắng](screenshots/phase4/mage-victory.png), [AI hạ người chơi](screenshots/phase4/fighter-actual-death.png).
- [Lỗi lưu truyện](screenshots/phase4/story-save-failed.png), [lỗi lưu chuyển chapter](screenshots/phase4/chapter-save-failed.png), [lỗi lưu cuối](screenshots/phase4/final-save-failed.png).
- [Giáp mua trước rollback](screenshots/phase4/r2-armor-before-rollback.png), [shop đã đóng](screenshots/phase4/shop-refresh-closed.png), [nâng cấp bằng Soul kiếm được](screenshots/phase4/earned-soul-upgrade.png).

Tại thư mục repo, dùng PowerShell:

```powershell
.\gradlew.bat -g ..\.gradle-home :core:test :lwjgl3:installDist
.\tools\preview-phase4.ps1 -GradleUserHome ..\.gradle-home
```

Công cụ nằm trong `tools/Phase4DesktopSmoke.java`; pilot nằm trong nguồn test `CampaignPilot.java`, không thêm chế độ tự chơi/god mode vào game. Constructor nhận nguồn random phục vụ kiểm tra; constructor gameplay vẫn dùng `Math::random`.

Desktop chạy 40 tick mô phỏng thông thường trên mỗi frame hiển thị để rút ngắn kiểm tra và tắt audio cho lượt tăng tốc này. Đây là kiểm tra tích hợp tự động, không phải trải nghiệm do người chơi xác nhận, phép đo FPS hoặc bằng chứng cân bằng. Âm thanh thật được kiểm tra riêng bằng E5/Phase 3.

## Còn lại Phase 5

Hoàn thiện hình/tiếng theo sự kiện, kiểm tra bằng người chơi, cân bằng nếu cần, đo hiệu năng trên cấu hình thật và đóng gói ZIP nghiệm thu. Chưa đánh dấu 60 FPS, máy thứ hai hay đánh giá cảm giác chơi là đạt.
