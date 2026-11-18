# Cải tiến Phase 1 phần A

18/11/2026. Nhánh riêng `codex/improve-p1-a`, tách từ `origin/codex/bcd-local-playtest` tại `848fab2a97c3a70ce5f204b0bc7d514176fd26fe`. Đã fetch và đối chiếu remote trước khi tách; không lấy các nhánh B/C/D cũ làm nền. Bản nền có bộ kiểm tra 132 JUnit và build desktop thành công.

Phạm vi: A1.1 xác nhận nền và ca tái hiện FIX-01/FIX-02/RULE-01; A1.2 sửa hướng hiển thị sau clear. Không coi đây là toàn bộ Phase 1 của nhóm. Lần triển khai này chưa push/tạo PR.

## A1.1 Các ca đã kiểm tra

| ID | Bước và điều kiện | Quan sát trên nền 848fab2 | Bàn giao |
|---|---|---|---|
| FIX-01 | Đấu sĩ clear R1 bằng combat/AI thật; giữ D sau clear | Vị trí sang phải và camera vẫn theo, nhưng sprite giữ hướng trái từ combat. Công cụ thất bại ở `step=0 class=fighter` trước khi sửa | A sửa luồng truyền hướng; E review phần renderer nhỏ; B biết combat facing không bị sửa |
| FIX-02 | Pháp sư dùng skill thật vào Lính Tro còn sống, không chọn target bằng click | HP mob giảm; target ID null và label HP mục tiêu rỗng. Renderer nền chưa có thanh HP trên đầu mob | B cung cấp hit hợp lệ, E làm thanh HP. Chưa sửa trong nhánh A |
| RULE-01 | Khi đang ở GameScreen, gọi UpgradeService với điều kiện cho phép dựa trên màn ClassStatsScreen | Trả `MENU_ONLY`, save trước/sau khớp byte. Source UI mua nâng dùng điều kiện màn hiện tại phải là chính ClassStatsScreen | D/E tiếp tục rà toàn bộ đường UI theo việc được giao. Không kết luận chỉ từ phép thử service rằng mọi tình huống UI đã được nghiệm thu |

Ca FIX-02 đặt vị trí caster cách quái 3 tile để quan sát; HP mất từ projectile skill thật, không trừ HP trực tiếp. Các phòng R1/R2 dùng CampaignPilot đánh/né/dùng bình với AI và chỉ số mặc định, không tăng damage hoặc cấp tiền để clear. Công cụ tăng tốc phần clear bằng 30 tick mô phỏng thường mỗi frame; sau clear kiểm tra bằng keyDown/keyUp qua input thật ở 60 Hz. Đặt người chơi vào vùng trống sau clear để tách lỗi hướng khỏi chạm tường, và đặt gần cổng để kiểm tra modal; đó là fixture trong tools, không phải chức năng game.

## A1.2 Nguyên nhân và bản sửa

RoomPlaySession xử lý đi bộ `PORTAL_READY` bằng PlayerMovement, vì combat đã dừng. World renderer trước đây luôn đọc `session.combat().facing().x`, nên hướng hình giữ ở lần combat cuối dù vị trí người chơi vẫn thay đổi.

GameScreen nay chọn hướng truyền cho renderer: trong `PORTAL_READY` lấy `movement.x`; các trạng thái khác giữ nguồn hướng combat như cũ. Renderer dùng tham số đó thay vì tự đọc combat. Khi giá trị ngang bằng 0, renderer giữ hướng ngang gần nhất, nên đi dọc/đứng yên/overlay không làm hình tự quay lại.

Chỉ hai file production thay đổi: `presentation/GameScreen.java` và `presentation/RoomWorldRenderer.java`. GameScreen thuộc A; phần renderer thuộc E chỉ đổi cách nhận hướng trong cùng lời gọi đã có. Đây là patch tích hợp tối thiểu để FIX-01 chạy được độc lập; không thực hiện thay phần HP/menu của E. Không đổi timer, cơ chế di chuyển, camera, giá/chỉ số, combat runtime, save hoặc reward.

## Hợp đồng bàn giao cho B và E

- Tham số ngang trong `RoomWorldRenderer.render` nay có nghĩa là **hướng để vẽ** (`facingX`), do GameScreen chọn, không mặc định luôn là hướng combat hoặc luôn là WASD.
- Ngang âm quay trái, dương quay phải, 0 giữ hướng ngang trước. Walking/idle vẫn đọc cờ walking hiện có.
- Trong combat, hướng ngắm/đòn/lướt tiếp tục lấy từ B. Khi clear, renderer dùng WASD và giữ hướng khi mở/đóng modal; không gọi combat để xoay hình.
- Snapshot combat sau clear giữ nguyên, kể cả combat facing. Qua phòng kế tiếp vẫn dùng cơ chế carryover hiện tại. B1.2 nếu muốn mở rộng hợp đồng hướng qua phòng phải phối hợp A/E, không gọi update combat chỉ để cập nhật hình.
- E làm FIX-02 riêng, dùng hit hợp lệ và room instance. Khi thêm người nghe hit, giữ audio/reward hiện có; không thay callback khiến phần đang chạy bị mất.

## Kiểm tra sau sửa

**132 JUnit test qua, 0 failure/error.** Không thêm JUnit chỉ để lặp lại phép chọn tham số; có công cụ hồi quy desktop kiểm tra hành vi thật từng hướng.

`tools/preview-improve-p1-a.ps1` kết thúc bằng **IMPROVE_P1_A_NATIVE_PASS**:

- Cả đấu sĩ và pháp sư clear R1/R2 với AI thật.
- D/A/W/S di chuyển đúng vị trí; hướng sprite đã cập nhật sang phải/trái; đi dọc giữ hướng ngang gần nhất.
- Camera theo vị trí thật trong vùng giữa phòng; dừng input thì về idle và không còn hướng di chuyển đang giữ.
- Pause/resume, hộp thoại cổng mở/đóng và shop R2 mở/đóng không reset hướng hoặc làm combat chạy lại.
- Mana/stamina/HP, simulation time và toàn bộ CombatCarryover giữ nguyên sau clear; pool không còn projectile. Space sau clear không tạo dash.
- Hai class sang R2 qua nút Đi tiếp thật, mở shop bằng nút Cửa hàng, thoát bằng Esc qua từng overlay.

Phản chiếu private field `facingLeft`/label trong tools chỉ để quan sát renderer/UI; không thêm API test hoặc phím gian lận vào runtime. Công cụ có bước chẩn đoán FIX-02 của bản nền; sau khi E đổi HUD, cần cập nhật hoặc bỏ kiểm tra baseline label tương ứng, giữ phần hồi quy FIX-01.

Ảnh:

- [Trước sửa đi phải nhưng hình quay trái](screenshots/improve-p1-a/before-fighter-move-right.png).
- [Đấu sĩ đi phải sau sửa](screenshots/improve-p1-a/fighter-c1_r1-clear-direction-0.png), [đi trái](screenshots/improve-p1-a/fighter-c1_r1-clear-direction-1.png).
- [Pháp sư đi phải R2](screenshots/improve-p1-a/mage-c1_r2-clear-direction-0.png), [đi trái R2](screenshots/improve-p1-a/mage-c1_r2-clear-direction-1.png).
- [Ca skill chưa có thanh HP](screenshots/improve-p1-a/fix02-skill-hit-no-target-hp.png).
- [Shop đấu sĩ](screenshots/improve-p1-a/fighter-shop-frozen.png), [shop pháp sư](screenshots/improve-p1-a/mage-shop-frozen.png).

Đã xem ảnh đấu sĩ đi phải và pháp sư đi trái sau sửa. Các flight vàng/Soul dày trong ảnh là do công cụ tăng tốc clear rồi đồng bộ các RewardEvent lên HUD cùng frame; không dùng các ảnh này để kết luận mật độ hiệu ứng của lượt chơi bằng tay.

Chạy lại từ repo:

```powershell
.\tools\preview-improve-p1-a.ps1 -GradleUserHome ..\.gradle-home
```

Save kiểm tra ở thư mục GUID riêng dưới `build/improve-p1-a`, không dùng save cá nhân. Audio tắt trong ca tự động này; không đánh dấu đã nghe mix hoặc đo FPS.

## Chơi thử thủ công và phần còn lại

Mở bản installDist hiện tại bằng `lwjgl3/build/install/pyralis/bin/pyralis-review.bat` với Java 21+. Clear phòng bằng từng class rồi đi trái/phải/lên/xuống, dừng, pause/resume, tới cổng và mở/đóng shop sau R2. Hình phải quay theo hướng ngang mới; khi đi dọc hoặc đứng yên phải giữ hướng trước, cooldown và tài nguyên không hồi sau clear.

Phần A đã có bản sửa và bằng chứng kiểm tra để review. Phase 1 của nhóm còn FIX-02 của B/E, rà quyền nâng/UI và lưu của D/E, ca quái C và ghép các nhánh thành viên. Chưa tự chuyển sang Phase 2 hoặc sửa boss/tăng độ khó.
