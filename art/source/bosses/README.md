# Ảnh nguồn boss

Ba ảnh gốc tạo bằng image_gen tích hợp trong Codex theo đề xuất của người dùng:

- `ash-gate-warden.png`: Vệ Binh Cổng Tro, Skeleton Knight.
- `soulbound-hierophant.png`: Tư Tế Giam Hồn, lich đội miện xương/đồng.
- `old-king-spirit.png`: Ý Thức Vua Cũ, linh hồn có vương miện vỡ và hạt lửa ở ngực.

Mỗi nguồn có 12 pose, lưới 4×3. Đây là các file nguyên vẹn từ công cụ; texture runtime đã căn ô 96×96 ở `assets/textures/bosses/`.

Hai ảnh tham khảo phong cách là `art/source/enemies/ash-soldier.png` và `art/source/enemies/lost-priest.png`. Prompt đầy đủ trong `prompts.json`.

Tạo lại bằng `tools/build-boss-sprites.ps1`; chi tiết điểm neo, phase và ánh xạ chiêu tại `docs/boss-assets.md`.
