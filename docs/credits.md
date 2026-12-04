# Credits và nguồn asset

Bẫy gai (04/12/2026): `art/source/hazards/spike-trap-source.png` tạo bằng công cụ OpenAI image_gen tích hợp. Prompt ở `art/source/hazards/PROMPT.md`; crop/thu nhỏ Nearest bằng `tools/NormalizeSpikeSheet.java`, runtime sheet `assets/sprites/hazards/spike-trap.png`. Tiếng bật gai là SFX thứ 21, tổng hợp nguyên bản bằng RetroSynth/SfxCatalog (không sample ngoài); xuất riêng bằng `tools/SpikeTrapSound.java`.

| Asset | Nguồn đã biết | Thông tin cần nhóm hoàn thiện |
|---|---|---|
| Đấu sĩ — `art/source/fighter-source.png` | Người dùng cung cấp file `gladiator_spritesheet_cutout.png` trong chat | Người dùng xác nhận tự tạo bằng Meta AI ngày12/11/2026; ghi nhận nguồn này trong credits game |
| Pháp sư — `art/source/mage-source.png` | Người dùng cung cấp file `mage_spritesheet_cutout`, mũ tím/trượng ngọc xanh | Người dùng xác nhận tự tạo bằng Meta AI ngày12/11/2026; ghi nhận nguồn này trong credits game |
| Sheet nhân vật, đạn phép và preview chuẩn hóa | Xử lý từ hai file nguồn trên bằng `tools/NormalizeCharacterSprites.java` | Kế thừa thông tin nguồn của ảnh gốc |
| 5 hiệu ứng chiến đấu trong `assets/textures/effects/` (`slash-basic`, `ash-cleave`, `mage-bolt`, `primordial-flame`, `hit-flash`) | Tạo bằng công cụ image_gen tích hợp trong Codex theo thiết kế người dùng đã chốt; prompt/ảnh nguồn tại `art/source/effects/`, đóng gói bằng `tools/build-combat-effects.ps1` | Ghi nhận sử dụng công cụ tạo ảnh trong báo cáo đồ án |
| 3 quái thường trong `assets/textures/enemies/` (`ash-soldier`, `cinder-archer`, `lost-priest`) | Tạo bằng image_gen tích hợp trong Codex theo yêu cầu thiết kế, dùng hai hình người chơi làm tham khảo phong cách; nguồn/prompt ở `art/source/enemies/`, đóng gói bằng `tools/build-enemy-sprites.ps1` | Ghi nhận công cụ tạo ảnh và nguồn ảnh tham khảo trong báo cáo |
| 3 boss trong `assets/textures/bosses/` (`ash-gate-warden`, `soulbound-hierophant`, `old-king-spirit`) | Tạo bằng image_gen tích hợp trong Codex theo hướng Skeleton Knight / lich đội miện / linh hồn do người dùng đề xuất; nguồn/prompt ở `art/source/bosses/`, đóng gói bằng `tools/build-boss-sprites.ps1` | Ghi nhận sử dụng công cụ tạo ảnh trong báo cáo |

Các bản trong `art/concepts/` là tài liệu tham khảo, không phải texture runtime. Bản `mage-spritesheet-draft.png` tóc vàng/trượng lửa cam được tạo bằng công cụ tạo ảnh trong Codex; thiết kế được chọn cho runtime là bản pháp sư mũ tím do người dùng gửi sau đó.

UI/icon: bốn ảnh nguồn `art/source/ui/{gear-icons,utility-icons,ui-plates,diamond-icons}.png` tạo bằng image_gen tích hợp trong Codex; prompt tại `prompts.json` và `diamond-prompts.json`. `UiAtlasBuilder.java` chuẩn hóa/cắt icon, pack atlas, tạo slot/fill/NinePatch; bố cục Scene2D bằng Java tại tools. Ghi nhận công cụ tạo ảnh trong báo cáo.

Font: Noto Sans của Noto Project, nguồn chính thức Google Fonts `ofl/notosans`, SIL Open Font License 1.1. Nguồn/URL ở `art/source/ui/fonts/SOURCES.md`, license gốc `art/source/ui/fonts/OFL.txt`; bản phân phối `assets/ui/fonts/OFL-NotoSans.txt`. Hai BitmapFont được raster hóa từ font nguồn, không sửa TTF.

Font tiêu đề Pyralis Ember: thiết kế gốc bằng mẫu lưới pixel trong `tools/TitleGlyphs.java`, xuất bởi `TitleFontBuilder.java`, Codex hỗ trợ thiết kế theo yêu cầu nhóm ngày 12/11/2026. Không phái sinh từ Noto Sans; không dùng image_gen. Nguồn và công thức dấu được bàn giao cùng font.

20 SFX ở `assets/audio/sfx/`: tổng hợp nguyên bản bằng sóng/noise/chuỗi nốt trong `RetroSynth.java` và `SfxCatalog.java`, Codex hỗ trợ thiết kế theo yêu cầu nhóm ngày 12/11/2026. Không dùng sample thu âm/nhạc bên ngoài hoặc model tạo âm thanh. Reel chỉ ghép các tiếng cùng bộ, không phải nhạc nền. Ghi nhận hỗ trợ tạo asset/công cụ trong báo cáo đồ án.

Hai ảnh `art/source/rooms/reference-layout-01.png` và `reference-layout-02.png`: người dùng cung cấp12/11/2026, đường đỏ gợi ý layout. Chưa rõ tác giả/quyền của nền ảnh; chỉ dùng tham khảo bố cục, không phải texture runtime.

Tile sheet `assets/textures/rooms/ash-stone.png`, Soul icon `assets/ui/icons/soul.png`,3 TMX map và ảnh lưới layout: thiết kế gốc bằng Java pixel primitives trong `BuildRoomTiles.java`, hình học ở RoomTemplates, Codex hỗ trợ ngày12/11/2026. Không cắt/chỉnh nền ảnh tham khảo và không dùng model tạo ảnh cho bộ tile/icon này.

E5: hai ảnh đấu sĩ/pháp sư ban đầu do người dùng tạo với Meta AI (xác nhận trong chat). Runtime credits tại assets/data/credits.txt. Nhạc Embers Loop 16giây là nhạc tổng hợp gốc trong tools/BuildAmbientMusic.java, không dùng melody/sample bên ngoài. Mã nguồn generator đi kèm; tham khảo giấy phép thư viện tại https://github.com/libgdx/libgdx/blob/master/LICENSE và https://github.com/LWJGL/lwjgl3/blob/master/LICENSE.md.
