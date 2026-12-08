# Font tiêu đề — Pyralis Ember

Bản 1, 12/11/2026. Bộ chữ pixel vẽ riêng bằng mẫu lưới trong `tools/TitleGlyphs.java`, không phái sinh từ Noto Sans. Chữ hoa vuông đơn giản, màu trắng trong texture để tint vàng/đỏ/kem khi vẽ. Chữ thường hiển thị bằng hình chữ hoa cùng dấu; dành cho tiêu đề, tên boss, menu lớn, không dùng cho đoạn truyện dài.

## File và kích thước

| File | Texture | Lưới pixel | Dùng cho |
|---|---|---|---|
| `assets/ui/fonts/title32.fnt` + `.png` | 512×512 | Mỗi pixel gốc phóng 3× | Tên màn, boss, tiêu đề phụ |
| `assets/ui/fonts/title48.fnt` + `.png` | 512×1024 | Mỗi pixel gốc phóng 4× | Tên game, màn thắng/thua |

240 codepoint/cỡ: ASCII, chữ Việt dựng sẵn hoa/thường và các dấu câu UI phổ biến. “32/48” là tên cỡ style, không phải chiều cao riêng chữ A: thân chữ 7 pixel gốc, ô 7×14 dành thêm chỗ cho dấu; lineHeight 48/64 pixel. Pixel trong texture có alpha 0 hoặc 255. Lọc Nearest, tránh scale lẻ; chữ PYRALIS trong preview dùng title48 phóng 2×. Đây là BitmapFont `.fnt/.png`, chưa có bản TTF/OTF để cài vào Windows.

Đủ Ă/Â/Ê/Ô/Ơ/Ư/Đ và sáu thanh; chữ có hai tầng dấu như Ắ/Ấ/Ễ/Ẩ dùng cả vùng phía trên. Chuẩn hóa text về NFC trước khi đưa vào Label, ví dụ `Normalizer.normalize(text, Normalizer.Form.NFC)`. Không xử lý layout dấu tổ hợp NFD trực tiếp ở runtime.

## Scene2D Skin

Skin `assets/ui/pyralis-ui.json` đã có BitmapFont `title-font`, `hero-font` và hai LabelStyle `title`, `hero`. Font Noto Sans 16/20 tiếp tục phục vụ mô tả, chỉ số và truyện.

```java
Skin skin = new Skin(Gdx.files.internal("ui/pyralis-ui.json"));
Label title = new Label("CỬA HÀNG", skin, "title");
Label logo = new Label("PYRALIS", skin, "hero");
logo.setFontScale(2);
```

Copy cả Skin và thư mục font đi cùng nhau; Skin mới tham chiếu thêm title32/title48. Skin sở hữu font được nó tải, dispose một lần theo vòng đời UI. Tên boss giữ nguyên chính tả trong dữ liệu, font tự thể hiện chữ hoa.

## Nguồn và tái tạo

Nguồn hình chữ và dấu là `tools/TitleGlyphs.java`; BMFont packing là `tools/TitleFontBuilder.java`. Mẫu chữ cơ sở xuất kèm ở `art/source/fonts/pyralis-title-glyphs.json`. Tài liệu này mô tả các vị trí dấu; mã nguồn là nguồn quyết định khi tái tạo.

Chạy `tools/build-title-audio.ps1` để tạo lại font/SFX/Skin; hoặc `tools/build-ui-kit.ps1` để tạo toàn bộ UI/icon/font/item. Không cần dịch vụ tạo ảnh hay font ngoài để tạo Pyralis Ember. Font được vẽ bằng mã Java và xuất PNG xác định, không tạo bằng image_gen.

Xem `art/previews/title-audio-preview.png`, hoặc chạy `tools/preview-title-audio.ps1`. Bản chạy có bảng nghe thử 20 SFX. `-Capture` chạy ẩn, kiểm tra glyph Việt/format WAV và xuất ảnh, không phát tiếng. Hướng dẫn SFX: [sound-effects.md](sound-effects.md).

Kiểm tra đã thực hiện: libGDX đọc hai BMFont qua Skin; glyph Việt tồn tại và các biến thể thanh trong cùng họ nguyên âm có mẫu pixel khác nhau. Ảnh preview được xem lại ở 1280×900. Cần chọn cỡ đủ lớn khi ghép vào game; body text vẫn dùng font Noto Sans.
