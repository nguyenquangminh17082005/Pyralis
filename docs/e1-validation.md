# E1 — kết quả kiểm tra bản gửi review

Ngày 12/11/2026, nhánh `codex/integration-abcd`. E1 còn mở vì combat API B/C và profile contract D chưa đủ; bộ kiểm tra này xác nhận nền tích hợp/menu, không chứng minh campaign/combat hoàn chỉnh.

- `:core:test`: 15 test, 0 failed, 0 errors. Có test A (8), C (3), và 4 test mới: roundtrip New/Continue giữa D/B; giữ story/class/gear/potions và checkpoint độc lập; save failure; model enemy/death/position; adapter AI/collision/raycast.
- `:lwjgl3:installDist`: build thành công.
- `tools/preview-e1.ps1`: hidden native desktop check thành công. Kiểm tra menu/class/stats/GameScreen, New và Continue cho mage/fighter, xem class khác không đổi checkpoint, chuyển GameScreen về menu không xóa input Stage mới, shared Skin sống qua các lần chuyển, glyph tiếng Việt/độ và resize 1280×720→960×540.
- Native smoke dùng `build/e1-smoke/save-<random>` và asset từ distribution. Save người chơi mặc định không bị đọc/ghi trong smoke. Audio tắt trong cửa sổ kiểm tra.
- Smoke gọi các command mà callback menu sử dụng; chưa thay thế playtest bằng chuột/bàn phím thực tế hoặc kiểm tra audio trên thiết bị.
- Đã xem ảnh menu, class selection, bảng chỉ số và bản resize. Giao diện nâng là preview giá/chỉ số bậc đầu; không có giao dịch hoặc ví/rank giả.

Chạy lại trên máy thành viên:

```powershell
.\gradlew.bat :core:test :lwjgl3:installDist
.\tools\preview-e1.ps1
```

Có thể truyền `-GradleUserHome <path>` cho smoke nếu máy cần thư mục cache riêng. Ảnh mới nằm trong `build/e1-smoke/screenshots`; bản dùng review nằm tại `screenshots/e1-*.png`.

![Menu](screenshots/e1-menu.png)
![Chọn class](screenshots/e1-class-select.png)
![Chỉ số và bảng nâng chỉ đọc](screenshots/e1-class-stats.png)

Giới hạn còn lại: GameScreen vẽ player placeholder và map thử A; AI/controller/portal/reward chưa vào vòng chơi; B còn attack/skill/projectile TODO; D còn schema1/reward cũ. Những phần đó được giao qua ba request trong `review-requests/`.
