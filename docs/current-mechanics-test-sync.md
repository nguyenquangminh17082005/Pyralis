# Đồng bộ 31 test lỗi theo cơ chế hiện tại

Ngày 04/12/2026. Nhánh local `codex/sync-current-mechanics-tests`, nền tích hợp `c633ddd3ebdff9a64c1283ced49ea1f9698f41d1`. **Không ghép PR #34**; các lớp bẫy mới của PR không nằm trong bản build này.

## Kết quả

- Trước sửa: 168 test, 31 failure, 0 error.
- Sau sửa: **168 test pass, 0 failure, 0 error, 0 skipped**.
- `:lwjgl3:installDist` và `:lwjgl3:distZip`: thành công.
- Chạy native bằng JAR/assets từ ZIP vừa giải nén: **INTEGRATION_NATIVE_PASS**.
- Chỉ sửa 11 file test/test-helper và tài liệu này. Không sửa `core/src/main`, assets, chỉ số, loot, giá shop, AI hoặc save schema runtime.

## Nội dung đồng bộ

| Nhóm | Điều chỉnh | Kiểm tra vẫn giữ |
|---|---|---|
| Combat/visual/survival | Mob C1 có HP hiệu lực mới; so HP còn lại bằng maxHP trừ damage kỳ vọng cố định, không dùng HP cũ 45 | Damage chính xác, wind-up, cooldown, tường/LOS, no friendly fire, crit roll một lần, không hit lặp, pool reset/return, dash/iframe/pause |
| Target chết | Dùng damage bằng HP tối đa để fixture thật sự hạ mob, xác nhận đã chết trước update | Wind-up bị hủy, không bắn vào target đã chết, giữ attack cooldown |
| Mage kill/reward | Sau skill kiểm tra damage 24, bắn các đòn được chấp nhận trong giới hạn 4 lần tới khi mob chết thay vì giả định 2 viên luôn đủ | Mob phải chết thật qua combat; chỉ thưởng 8 vàng/1 Soul và không nhận death callback lần hai |
| Roster/clear | Bảng độc lập C1=7/7/8/1, C2=7/8/8/1, C3=8/8/9/1; số ID fixture khớp catalog | Đủ spawn/death mới clear, một boss, cổng/pool, không thưởng phiên/campaign sai |
| Economy/checkpoint | C1 286 vàng/32 Soul; C2 294/33; C3 310/35; Soul đã bank lần lượt 32/65/100 | Save trước khi publish, lưu lỗi không trừ nửa giao dịch, thưởng/bank một lần, Retry/Continue rollback đúng, nâng từ ví đã bank |
| Shop sau boss | C1 mua kiếm Bạc giá 180 từ 286 còn 106 vàng; R1+R2 có 132 vàng, mua giáp 120 còn 12 và có 14 Soul tạm | Đồ mua trước chuyển chapter đi vào checkpoint, đồ mua sau checkpoint mất khi Retry/menu, không refund nâng đã bank |
| Migration/story | Schema 1 đi tới schema 3, seen của hai class khởi tạo rỗng; C1 Soul tạm 32; hồ sơ có sẵn 20 Soul hoàn tất chiến dịch thành 120 | File gốc/backup không bị ghi khi chỉ load, future schema bị từ chối, Journal chỉ đọc, finish/skip lưu seen fighter và không đánh dấu mage |

Không xóa test, đánh dấu disabled/skipped, bắt assertion để bỏ qua, hoặc đổi gameplay để làm test xanh. Kiểm tra HP không đổi dùng maxHP; các kiểm tra lượng damage vẫn giữ con số độc lập (16/29/31/24...). Bảng HP và roster cụ thể tiếp tục được kiểm tra bởi các test C/B hiện có.

## Hai ca chiến dịch chạy sâu hơn sau khi sửa dữ liệu

`Phase4CampaignTest` trước đây dừng sớm ở assert thưởng cũ. Khi cập nhật, hai vấn đề của fixture/bot được lộ ra và sửa trong `src/test`:

1. **Ca chờ AI hạ player:** điểm spawn cụm mới cách entry khoảng 8,06 tile, ngoài bán kính phát hiện 8. Player đứng ở entry có thể an toàn mãi. Fixture nay đặt player cạnh một mob thật, kiểm tra vị trí không bị tường chặn rồi đứng yên để AI gây damage bình thường. Không ép HP về 0.
2. **Bot chiến dịch:** dự đoán di chuyển dùng effective run speed hiện tại thay vì 3,5; ngưỡng dùng bình mana đọc `SkillDefinition` (14/24). Mua bổ sung HP khi còn dưới 2 bình trước khi nâng vũ khí; lướt né đạn sắp trúng từ quạt/vòng qua API combat. Bot vẫn phải có stamina/cooldown, trả vàng thật, dùng kho bình thật, không chỉnh HP/damage/AI để thắng.

Với seed damage/crit cố định trong test, cả Fighter và Mage đã hoàn thành 12 phòng/class qua AI/combat và transaction thật. Fighter tới boss cuối bằng kiếm Bạc và giáp Đồng; Mage bằng trượng Vàng và giáp Đồng. Log từng phòng nằm trong XML của Phase4CampaignTest. Assertion vẫn yêu cầu thắng phòng, đủ thưởng, lưu/thắng cuối, Journal không ghi file, mua nâng và Retry/Continue đúng.

## Lệnh và bằng chứng build

Từ root checkout:

```powershell
.\gradlew.bat -g ..\.gradle-p2-a :core:test :lwjgl3:installDist :lwjgl3:distZip
```

Cache `..\.gradle-p2-a` đã có của workspace; có thể bỏ `-g` để dùng cache mặc định trên máy khác. Báo cáo test: `core/build/reports/tests/test/index.html`; XML: `core/build/test-results/test/`.

Gói cài tại `lwjgl3/build/install/pyralis`, ZIP `lwjgl3/build/distributions/pyralis-0.1.0.zip` (19.000.025 byte tại lượt xác minh). Cần Java 21+; không kèm JRE.

## Chạy desktop từ ZIP

Lượt native được chạy sau full suite/build xanh, dùng save mới riêng và ZIP giải nén ở:

`build/test-sync-native-7e5c8e00ae7d49adab8977e74e2bd31e/`

Log `output/native-result.txt`, `output/console.log`, ảnh và `graphics.txt` nằm trong thư mục trên. Harness ngoài repo ở `../Pyralis-Review-2026-12-04/IntegrationSmoke.java` (đã tạo trong lượt review trước), compile bằng javac `--release 21` với `lib/*` từ ZIP, chạy `IntegrationSmoke` với `pyralis.assets`, `pyralis.saveDir`, `review.output` trỏ vào thư mục riêng. Không sửa/override class production. Nhãn c633ddd trong log là nền runtime không đổi của lượt đồng bộ test này.

Đã xác nhận menu/audio thật, đánh thường/skill hai class, WASD, pause 30 frame, pause khi bẫy warning, bẫy c2_r2 gây đúng một accepted hit/lượt (Mage nhận 12 sau kháng phép), clear tắt bẫy, mở portal/shop, quái gây chết thật, màn xám/Thất bại, click Retry đầu chapter hồi đầy HP và dọn state cũ. Đã load/render 24 tổ hợp class–phòng, kiểm tra roster/boss không bẫy, projectile/pool/hazard khi dispose và không reload 20 Sound qua mỗi phòng.

**Giới hạn:** native có fixture đặt vị trí và chuyển thẳng phòng; hạ mob trực tiếp chỉ để kiểm tra clear/portal/shop. 24 phòng native là load/render, không phải thắng liên tục. Test chiến dịch core dùng RoomGeometry từ template, không inject bẫy TMX; ca bẫy riêng được xác minh native qua map thật. Chưa nghiệm thu cân bằng con người, nghe mix hoặc chạy máy thứ hai. Các tool legacy Phase4DesktopSmoke còn gắn số thưởng cũ; không dùng/chưa tuyên bố chúng đã được đồng bộ trong lượt sửa 31 test này.

## Bàn giao

Nhánh sửa sẵn sàng để review vào `codex/bcd-local-playtest`; hiện chỉ commit local, chưa push/tạo PR hoặc merge. PR #34 vẫn chưa ghép. Có thể dùng launcher local `../Pyralis-Review-2026-12-04/run-integration-review.bat` để mở installDist này với save manual riêng.
