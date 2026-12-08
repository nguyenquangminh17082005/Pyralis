# E3 — shop, loot, Mảnh Hồn và nâng cấp

12/11/2026. Nhánh `codex/part-e3-economy` dựa trên E2 `69bbb71`. Đây là triển khai để B/C/D review, chưa merge và chưa coi giá/độ khó là đã cân bằng. Combat/AI còn TODO của B/C từ E1/E2; không thêm phím gian lận vào game để thay chúng.

[PR E3 #10](https://github.com/nguyenquangminh17082005/Pyralis/pull/10) đang mở vào `codex/part-e2-presentation`; đã yêu cầu B/C/D review và cập nhật các issue #2/#3/#4. Không merge hoặc đóng request tự động.

## Phần đã nối

- `EconomyCatalog` đọc `assets/data/items.json`, cùng dữ liệu do `tools/UiItemCatalog.java` xuất. Đã đối chiếu JSON tái tạo với runtime. Có 14 item definitions, loot tiền/Soul và giá/bonus 4 mục nâng; không còn boss item/gold bù. `RoomDefinition.ClearReward` chỉ còn vàng, không còn trường thưởng gear/bình.
- `RoomSession` nhận và dedupe death theo room instance/entity ID; sau tick kiểm tra player sống mới cấp thưởng từng mob/boss. Mob 8 vàng +1 Soul, boss 80 vàng +10 Soul; clear thường thêm10 vàng. Đây là số thử từ SPEC. Không cộng lại mob gold ở clear, không rơi đồ/bình. `RewardEvent` được phát sau khi ví đã cập nhật; E chỉ vẽ từ vị trí địch tới HUD, animation không đổi ví.
- `CampaignSession` giữ `soulsEarnedInChapter`; `ProfileDto.soulBalance` chỉ giữ phần đã lưu. HUD ghi rõ phần tạm, menu chỉ tiêu phần đã lưu. Retry/thoát về menu/Continue bỏ tài nguyên giữa chapter theo checkpoint, giữ phí/ranks đã mua ở menu.
- `ShopService` gắn với phòng nguồn thực sự ở PORTAL_READY, cùng campaign/chapter/room/next ID và shop đã mở. UI hiện 4×2: ba vũ khí đúng class +HP, ba giáp +MP; không bán Đồng. Service kiểm tra cả class/tier/stock/gold/cap dù UI đã lọc. Được nhảy bậc, cấm cùng/hạ bậc, tối đa3 bình mỗi loại. Quote revision chặn gửi lại giao dịch cũ; trừ vàng/stock và thay đồ/bình trên detached session rồi publish cùng lúc. Đổi gear thay modifier, không cộng dồn.
- Cổng cho mở/đóng shop mà không đổi stock hoặc đi phòng. Sau boss shop vẫn thuộc chapter nguồn; bấm Đi tiếp mới sang chapter. Chuyển phòng thường giữ HP/MP hiện tại. Chapter mới reset stock/khóa shop, refill và đưa món đã mua trước chuyển vào checkpoint mới.
- `UpgradeService` kiểm tra ngữ cảnh menu, class/mục/rank/giá/Soul đã lưu. Ví chung, rank riêng fighter/mage, tối đa3; gửi rank cũ không mua lại. Một lần lưu gồm phí +rank +checkpoint vitals đúng class; không đổi class Continue, gold/gear/stock/tiến trình đầu chapter. Chọn tab chỉ đổi class đang xem.
- `MetaStats` tính fresh base +meta trước Equipment một lần. HP +5, power +1, mana +5/bậc; skill multiplier `1+0.1×rank`, tuyến tính. Hai skill có `damageCoefficient()` để B dùng cùng pipeline; ProjectileSkill dùng hệ số này lúc init. Cone damage/basic attack/projectile registration vẫn TODO B, nên chưa chứng minh damage skill ngoài trận hoàn chỉnh.
- `CampaignTransactions` chốt Soul cùng checkpoint chapter kế hoặc completedGame/checkpoint null sau boss cuối. Save lỗi giữ nguyên source room/pending Soul để thử lại; không báo thắng hay chốt nửa ví. Story save chỉ hợp nhất story ID với profile mới nhất trên đĩa, giữ checkpoint và không bank Soul/hoàn phí nâng cũ. Story overlay hiện có nút Tiếp tục tối thiểu để kiểm tra luồng; văn bản chính thức/cuộn/nhật ký thuộc E4.

## Save schema 2 và migration

Schema2 thêm Soul/ranks, vẫn giữ profile/checkpoint trong một file. Ghi temp, force dữ liệu, đọc/validate, copy main hợp lệ thành backup rồi atomic replace. Nếu ổ lưu không hỗ trợ atomic move thì báo lỗi và giữ main cũ; không fallback sang ghi đè không nguyên tử. Một app dùng một SaveRepository; chưa hỗ trợ nhiều tiến trình cùng sửa save hoặc cloud sync.

Schema1 được chuyển **trong bộ nhớ**: Soul/ranks khởi đầu0; giữ story, class, gold, bình và equipment ID đã biết; chuẩn hóa modifier theo item catalog hiện tại. Trạng thái D cũ không có giáp (`null`/`none`) ánh xạ sang giáp Đồng mặc định +3/+2 theo luật mới. Stock lọc đúng class/8 món, giữ số còn của ID đã biết và bổ sung món mới bằng stock khởi đầu. Quy tắc này cần D review; không suy đoán vũ khí lạ.

ID equipment/stock lạ, rank/resource không hợp lệ hoặc schema2 thiếu ví/ranks bị từ chối. Schema tương lai không fallback sang backup cũ để tránh ghi đè dữ liệu mới. Main hỏng/mất có thể đọc backup hợp lệ và báo phục hồi. Load/migration không ghi file; chỉ lần lưu thành công sau đó mới ghi schema2 và giữ bản main schema1 làm backup. Không xóa save khi lỗi.

## Kiểm tra

**47 JUnit test, 0 failures/errors:** 24 nền E2 +17 economy +6 migration. Kiểm tra các ca:

- Reward trùng/stale, player/boss chết cùng tick, không item miễn phí, thu nhập lý thuyết270 vàng/30 Soul/chapter.
- Shop khóa/sai class/Đồng/cùng-hạ bậc, nhảy Kim cương, quote lặp, cap bình, đóng/mở giữ stock, Retry reset, shop boss nguồn và checkpoint món đã mua.
- Profile20 → mua HP10 → kiếm5 rồi chết: còn10, giữ rank; nâng class khác không đổi Continue; rank3/thiếu Soul/ngữ cảnh trong trận bị chặn; skill bậc3 =1,3× hệ số gốc.
- Lỗi lưu nâng/chuyển chapter/thắng cuối không áp nửa giao dịch; thao tác thử lại chốt đúng một lần. Story session cũ không ghi đè phí/rank mới.
- Schema1/2, unknown IDs, rank/ví lỗi, backup khi main hỏng/mất, future schema không bị ghi đè.

`tools/preview-e3.ps1` chạy desktop native bằng save ngẫu nhiên riêng và asset distribution từ cwd khác. Dùng damage/ngân sách thử để kiểm tra giao diện, không phải playtest combat/cân bằng: nâng hai class; lỗi ghi file thật qua UI rồi mua lại; shop8 món, confirm/stock/cap/gear; RewardEvent → HUD; shop sau boss → chapter2 bank đúng30; chết/Retry giữ meta và bỏ5 Soul tạm; resize. Không sửa save mặc định của người chơi.

```powershell
.\gradlew.bat :core:test :lwjgl3:installDist
.\tools\preview-e3.ps1
```

Ảnh tại `docs/screenshots/e3/`; ảnh mới khi chạy tool ở `build/e3-smoke/screenshots`.

## Cập nhật E4

E4 đã thay overlay truyện tối thiểu bằng ba đoạn lời văn, reader và nhật ký thật; xem [e4-story.md](e4-story.md). Phần mô tả E4 còn ở trên phản ánh baseline E3. Giá/độ khó và review B/D vẫn mở.

## Còn để chốt E3

- B review MetaStats/Equipment/skill coefficient và nối damage thật; C nối AI/controller để chơi được combat.
- D review schema2/migration, transaction boundary/death rewards/source shop; không coi request đã được accept.
- E3.8 cần playtest boss1 đồ Đồng, mua giáp/bình so với dành vũ khí, và lượt có/không meta. Thu nhập270/30 được kiểm tra bằng logic, chưa chứng minh chiến dịch cân bằng. Phase còn mở vì mục này và review owner; phần giao dịch/UI đã dùng service thật.

![Shop pháp sư](screenshots/e3/e3-shop-mage.png)
![Nâng cấp dùng ví đã lưu](screenshots/e3/e3-upgrades-banked.png)
