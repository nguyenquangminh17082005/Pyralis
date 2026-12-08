# Ảnh nguồn quái thường

Ba file PNG được tạo bằng công cụ image_gen tích hợp trong Codex cho Pyralis, tham khảo phong cách của `art/source/fighter-source.png` và `art/source/mage-source.png`.

- `ash-soldier.png`: Lính Tro, giáp tro xám, kiếm ngắn.
- `cinder-archer.png`: Cung Thủ Tàn, mũ rêu, cung gỗ.
- `lost-priest.png`: Tu Sĩ Lạc Hồn, áo đỏ rượu, mặt nạ ngà.

Mỗi ảnh nguồn có lưới 4×2 và 8 pose. File giữ nguyên ảnh đầu ra; PNG chạy game đã căn 64×64/ô nằm trong `assets/textures/enemies/`.

Prompt và vai trò ảnh tham khảo được lưu trong `prompts.json`. Chạy `tools/build-enemy-sprites.ps1` từ gốc repo để tạo lại texture, metadata và preview.
