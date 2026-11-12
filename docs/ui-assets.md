# UI và icon — bàn giao E

Bản 1, 12/11/2026. Phong cách pixel đơn giản: nền than/xám, viền đồng, hover vàng, khóa xám; HP đỏ, MP cyan, stamina vàng. Đồ Đồng là mặc định; cửa hàng chỉ bán Bạc, Vàng, Kim cương. Giá/chỉ số là đề xuất tại [item-balance.md](item-balance.md).

**Cập nhật kế hoạch theo SPEC v1.0:** gói này là asset/preview có trước quyết định Soul và menu nâng. Chưa có icon Soul, hiệu ứng tiền về HUD, bảng nâng4×3/class, tiles/map mới và world grayscale khi chết. Phải làm ở E2/E3, xem [part-e-phases.md](part-e-phases.md). JSON/catalog demo còn trường thưởng boss cũ, chưa di trú trong đợt chỉ sửa tài liệu; luật mới không có đồ/bình thưởng.

## File dùng trong game

| File/thư mục | Nội dung |
|---|---|
| `assets/ui/pyralis-ui.png` | Một atlas 512×256, RGBA, 36 regions |
| `assets/ui/pyralis-ui.atlas` | Tên region, vị trí và thông số NinePatch |
| `assets/ui/pyralis-ui.json` | Scene2D Skin, màu, font và widget styles |
| `assets/ui/regions.json` | Vị trí region cho công cụ ngoài libGDX |
| `assets/ui/icons/` | 21 PNG rời 32×32, trong suốt |
| `assets/ui/fonts/` | Noto Sans 16/20 và OFL; thêm font tiêu đề Pyralis Ember 32/48, 240 glyph/cỡ |
| `assets/data/items.json` | Snapshot12 trang bị +2 bình; giá/stock tham khảo; bossRewards cũ phải bỏ/di trú theo SPEC v1.0 |

Không tải ảnh nguồn, TTF, preview hoặc ZIP trong runtime. Font đã raster hóa, không cần thêm FreeType. Giữ nguyên đường dẫn tương đối giữa Skin/atlas/font. Mặc định dùng Nearest; đổi kích thước bằng số nguyên khi có thể. Chữ Việt cần ở dạng Unicode NFC, không phải chuỗi dấu tổ hợp.

## Tên region và style

- Trang bị: `icon-{sword|staff|armor}-{bronze|silver|gold|diamond}` (12 icon).
- Vật phẩm/tài nguyên: `icon-hp-potion`, `icon-mp-potion`, `icon-gold`, `icon-hp`, `icon-mp`, `icon-stamina`.
- Skill: `icon-skill-ash-cleave`, `icon-skill-primordial-flame`, `icon-dash`.
- Nút: `button-up`, `button-over`, `button-down`, `button-disabled`, NinePatch split 8/8/8/8, padding 12/12/6/6 (left/right/top/bottom).
- Panel: `panel`, split/pad 8. Thanh: `bar-back`, split/pad 6; `fill-hp`, `fill-mp`, `fill-stamina`.
- Slot: `slot`, `slot-bronze`, `slot-silver`, `slot-gold`, `slot-diamond`, split/pad 4. `white`: pixel để tint overlay.
- `Label`: `default`, `small`, `gold`, `title`, `hero`. `TextButton`: `default`, `small`, `toggle`. `Button`: `default`.
- `ProgressBar`: `hp`, `mp`, `stamina`, `boss`. `Window/Dialog`: `default`, có lớp nền tối modal.

Ví dụ trong `core`, khi assets là thư mục gốc:

```java
Skin skin = new Skin(Gdx.files.internal("ui/pyralis-ui.json"));
Stage stage = new Stage(new FitViewport(1280, 720));
Gdx.input.setInputProcessor(stage);
ProgressBar hp = new ProgressBar(0, maxHp, 1, false, skin, "hp");
hp.setValue(currentHp);
TextButton buy = new TextButton("Mua", skin, "small");
Image sword = new Image(skin.getDrawable("icon-sword-diamond"));
```

Skin sở hữu atlas/font do nó tải; dispose Skin một lần khi không dùng nữa. Nếu dùng AssetManager, thống nhất một chủ sở hữu để tránh dispose hai lần.

## Bản mẫu có thể chạy

Tại root repository, JDK 21 trở lên:

```powershell
.\tools\build-ui-kit.ps1
.\tools\preview-ui.ps1
# Tự kiểm tra Skin và xuất ảnh, cửa sổ ẩn:
.\tools\preview-ui.ps1 -Capture
```

Lần chạy đầu preview có thể cần Gradle tải thư viện desktop. F1 HUD, F2 shop, F3 bảng icon, F4 đổi đấu sĩ/pháp sư và reset trạng thái demo, F5 HUD boss. HUD demo dùng 1/2 để đổi số bình/tài nguyên, Q trừ mana, Space trừ stamina. Bản mẫu không điều khiển WASD/đánh quái; dòng WASD/click trên HUD minh họa điều khiển game dự kiến.

Shop demo cho mua thật trong bộ nhớ demo: xác nhận món cũ/mới, trừ vàng, giảm stock, thay đồ, giới hạn bình; nút khóa nêu thiếu vàng/đầy bình/hết hàng/đang dùng/đã có món tốt hơn. Bắt đầu demo với 190 vàng để thử vũ khí Bạc hoặc Giáp Bạc, đồ Đồng mặc sẵn. Đây là ví mẫu, không phải 0 vàng đầu chiến dịch. F4 đặt lại trạng thái; không ghi save.

Ảnh tại `art/previews/ui-hud.png`, `ui-boss-hud.png`, `ui-shop-fighter.png`, `ui-shop-mage.png`, `ui-components.png`; ảnh do chính Scene2D render ở 1280×720. Kiểm tra chạy cùng preview bao gồm tải Skin, NinePatch, glyph Việt, 21 icon, bốn bậc và giao dịch đại diện.

## Phần E nối vào game

E dùng Skin này trong repository hiện có. `PyralisUiDemo` nằm trong tools để tham khảo bố cục, không phải GameScreen hoàn chỉnh. HUD lấy HP/MP/stamina, cooldown/đủ điều kiện skill/lướt từ B; tiến trình/vàng/tồn kho/trạng thái shop từ D. Hiển thị số giây và tint xám khi cooldown/thiếu tài nguyên, dùng đúng timer game, không đếm riêng theo UI. Text và biểu tượng phải vẫn giải thích được trạng thái khi khó phân biệt màu.

Nút mua gọi `ShopService.tryBuy`, service kiểm tra lại điều kiện trước khi quyết toán; dialog không tự áp modifier production. Bậc Đồng không nằm trong danh mục bán, ba bậc sau mua trực tiếp nếu cao hơn đồ đang dùng. Shop chỉ mở sau hai phòng thường của chapter hiện tại. Đồ mới thay modifier cũ, không cộng dồn.

Layout shop mới chốt4×2: vũ khí Bạc/Vàng/Kim cương +HP ở hàng trên, giáp Bạc/Vàng/Kim cương +MP ở hàng dưới. Chỉ8 món phù hợp class; không hiện vũ khí sai class để rồi khóa. D tự cộng vàng/Soul hợp lệ một lần, E vẽ hiệu ứng về HUD; callback hình ảnh không cấp tiền. Nâng cấp chỉ trong menu chính, không trộn vào shop này. Màn chết dừng gameplay ngay, world chuyển xám khoảng0,4 giây, bảng/nút giữ màu.

Menu chính/chọn nhân vật/cổng/truyện/thiết lập/thua/thắng và các chỉ báo ngắm chiêu chưa được dựng màn hoàn chỉnh trong gói này; E dùng lại button/panel/font theo mục 16 SPEC. Âm thanh không nằm trong bộ UI/icon.

Đợt bổ sung font/SFX: [title-font.md](title-font.md) và [sound-effects.md](sound-effects.md). Skin hiện tại đã thêm style title/hero; gói `ui-items-assets-v1.zip` lưu snapshot trước lần bổ sung này, dùng gói `title-sfx-assets-v1.zip` để nhận Skin/font mới và bộ tiếng.

## Nguồn và tái tạo

Ảnh nguồn ở `art/source/ui/`; prompt gốc ở `prompts.json`, phần Kim cương ở `diamond-prompts.json`. Tạo ảnh bằng image_gen tích hợp, chuẩn hóa palette/alpha, cắt 32×32 và pack bằng Java. Các split/padding/slot/fill được tạo xác định trong `UiAtlasBuilder`. Font Noto Sans có nguồn và OFL tại `art/source/ui/fonts/SOURCES.md`, credits tại [credits.md](credits.md). Bộ tái tạo cần giữ TTF và bốn PNG nguồn.
