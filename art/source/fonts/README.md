# Pyralis Ember — nguồn bộ chữ

Thiết kế gốc bằng lưới pixel. Chữ A–Z và số dùng ô thân 5×7; ô hoàn chỉnh 7×14 dành chỗ cho dấu Việt, horn và gạch Đ. Bộ chữ thường ánh xạ về hình chữ hoa tương ứng. Font xuất 240 codepoint, gồm chữ Việt dựng sẵn.

`pyralis-title-glyphs.json` lưu mẫu thân chữ/số/dấu câu theo mã Unicode thập phân. `tools/TitleGlyphs.java` lưu mẫu chuẩn và công thức đặt dấu NFD; `TitleFontBuilder.java` xuất BMFont. Dùng `tools/build-title-audio.ps1` để tái tạo. Không phái sinh từ Noto Sans, không cần công cụ AI tạo ảnh, không có TTF/OTF.

Nguồn/credits: Codex hỗ trợ vẽ và viết công cụ theo yêu cầu thiết kế của nhóm Pyralis, 12/11/2026. Đọc `docs/title-font.md` để ghép vào UI. Noto Sans trong cùng bộ UI có nguồn/giấy phép riêng, không áp cho font này.
