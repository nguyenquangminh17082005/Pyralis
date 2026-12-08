# Pyralis — Kẻ Thắp Lửa Vô Danh

> **Thể loại:** Hành động nhập vai Top-down Roguelite (2D)  
> **Nền tảng:** Desktop (Windows / JVM)  
> **Công nghệ:** Java 21 · libGDX 1.14.2 · LWJGL3 3.4.3 · Gradle

---

> **Ghi chú cập nhật:**
> - Nhánh `codex/improve-p1-a`: cải tiến phần A Phase 1 (sửa hướng nhân vật sau khi clear phòng). Xem [nguyên nhân, kết quả kiểm tra và bàn giao B/D/E](docs/improve-p1-a.md). Các ghi chú Phase 1–5 bên dưới là đợt hoàn thiện trước ngày 18/11/2026.
> - Nền chơi thử `codex/bcd-local-playtest`: đã triển khai đầy đủ Phase 1–5, có gói ZIP chơi thử độc lập và đồng bộ bộ kiểm thử tự động (**171/171 test đạt**). Xem [kết quả Phase 5](docs/phase5-playtest.md), [hướng dẫn chơi thử](docs/phase5-manual-checklist.md) và [kế hoạch](docs/bcd-local-playtest-plan.md).

---

## Xem trước trò chơi

| Nhân vật & Hoạt ảnh | Hiệu ứng chiến đấu | Giao diện HUD |
| :---: | :---: | :---: |
| ![Characters](art/previews/characters-animation.gif) | ![Combat VFX](art/previews/combat-effects-animation.gif) | ![HUD](art/previews/ui-hud.png) |

| Quái thường | Boss các chương | Bẫy gai môi trường |
| :---: | :---: | :---: |
| ![Enemies](art/previews/enemies-animation.gif) | ![Bosses](art/previews/bosses-animation.gif) | ![Spike Trap](art/previews/spike-trap-animation.gif) |

---

## Cốt truyện mở đầu

### Khởi đầu — Thành phố không thể tắt

Từng có một vương quốc mang tên **Pyralis**, nơi những mái nhà sáng đèn thâu đêm và tiếng người gọi nhau vang khắp những con đường lát đá. Rồi thảm họa ập xuống, phủ kín cả thành phố dưới lớp tro tàn.

Thế nhưng Pyralis không được phép yên nghỉ. Sâu trong lòng tàn tích, một **Ngọn Lửa** vẫn âm ỉ cháy, níu giữ mọi linh hồn ở lại ngay khoảnh khắc cuối cùng của họ. Bên ngoài **Cổng Tro**, những người lính vẫn nâng khiên chặn mọi bước chân; trong đại điện, những lời cầu nguyện vẫn vang lên không dứt. Mỗi khi ánh lửa bùng lên, mọi thứ lại quay về điểm xuất phát — một vòng lặp bị đóng băng không có ngày mai.

Bạn tỉnh dậy trước cánh cổng hoang tàn với danh xưng **Kẻ Thắp Lửa Vô Danh**, bước vào trận chiến dưới hình thái của một **Đấu sĩ** hoặc một **Pháp sư**. Không ai còn nhớ bạn là ai, và phía sau cánh cổng cũng chẳng còn ai đợi bạn trở về. Thứ duy nhất dẫn lối là hơi nóng vọng ra từ tâm lò vương triều.

Hãy bước qua Cổng Tro, vượt qua ba kẻ canh giữ tàn tích, ghép lại những mảnh ký ức đã mất — và khép lại vòng lặp của Pyralis.

> Trò chơi sử dụng lối **kể chuyện phân mảnh**: đánh bại Boss cuối mỗi chương (**Vệ Binh Cổng Tro**, **Tư Tế Giam Hồn**, **Ý Thức Vua Cũ**) sẽ mở khóa một mảnh ký ức (`memory_01` – `memory_03`) và lưu vĩnh viễn vào mục **Nhật ký** tại Menu chính để người chơi đọc lại bất cứ lúc nào.

---

## Tính năng nổi bật

- **Chiến đấu thời gian thực theo bước thời gian cố định (60 Hz):** Đánh thường theo mục tiêu, ngắm/thi triển kỹ năng chủ động có vùng xem trước (preview), lướt nhanh kèm khung hình bất tử (i-frame) và bảo vệ sát thương ngắn sau khi trúng đòn (0,25s).
- **2 lớp nhân vật với lối chơi tách biệt:** **Đấu sĩ** cận chiến hồi máu theo mục tiêu trúng kỹ năng và **Pháp sư** tầm xa sát thương phép bùng nổ.
- **Chiến dịch 3 Chương — 12 Phòng:** Mỗi chương gồm 3 phòng quái thường (bố cục cụm chiến thuật, độ khó tăng dần) và 1 phòng Boss 2 giai đoạn (Phase 2 kích hoạt khi Boss còn ≤ 50% HP).
- **Bẫy môi trường động:** Hệ thống bẫy gai 3×3 hoạt động theo chu kỳ cảnh báo → kích hoạt tại Chương 2 và Chương 3, tự động đóng khi dọn sạch phòng.
- **Kinh tế & Tiến trình Roguelite:**
  - **Vàng (Gold):** Mua trang bị 4 bậc (**Đồng → Bạc → Vàng → Kim cương**) và bình hồi HP/MP tại Cửa hàng trong chương.
  - **Mảnh Hồn (Soul):** Nâng cấp vĩnh viễn 4 nhánh chỉ số (*HP tối đa*, *Sức tấn công*, *Mana tối đa*, *Sát thương kỹ năng*, tối đa 3 bậc/nhánh) riêng cho từng class tại Menu chính.
- **Hệ thống Lưu trữ an toàn (Schema v3):** Ghi file nguyên tử (`save.json.tmp` → `save.json`) kèm sao lưu tự động (`save.json.bak`) và khôi phục khi gặp lỗi.
- **Âm thanh & Hiệu ứng hoàn chỉnh:** 20 hiệu ứng âm thanh retro tổng hợp (SFX), nhạc nền lặp (`embers-loop.wav`), thanh chỉnh âm lượng độc lập (Tổng / Hiệu ứng / Nhạc nền), số sát thương nổi/chí mạng, cảnh báo đòn đánh dưới sàn và hiệu ứng xám màn hình (grayscale shader) khi gục ngã.

---

## Nhân vật & Kỹ năng

| Thuộc tính | Đấu sĩ (`fighter`) | Pháp sư (`mage`) |
|---|---|---|
| **Phong cách** | Cận chiến · Sát thương vật lý | Tầm xa · Sát thương phép |
| **HP / Mana / Stamina** | 120 / 40 / 100 | 85 / 100 / 80 |
| **Sức tấn công cơ bản** | 16 | 12 |
| **Giáp / Kháng phép** | 15 / 5 | 5 / 15 |
| **Tốc chạy / Tốc đánh / Tầm đánh** | 3,65 tile/s · 1,6 lần/s · 1,75 tile | 3,25 tile/s · 1,36 lần/s · 5,8 tile |
| **Chí mạng** | 10% (×1,5 sát thương) | 10% (×1,5 sát thương) |
| **Hồi Mana / Stamina** | 1,5 /giây · 20 /giây | 3 /giây · 20 /giây |
| **Lướt (Dash)** | 18 stamina · i-frame 0,18s · hồi 0,6s | 25 stamina · i-frame 0,12s · hồi 0,8s |
| **Trang bị khởi đầu** | Kiếm Đồng · Giáp Đồng | Trượng Đồng · Giáp Đồng |
| **Kỹ năng (`Q`)** | **Trảm Tro:** Quạt 90°, tầm 2,2 tile, sát thương 1,8× vật lý, hồi 5 HP mỗi địch trúng đòn (14 MP, hồi 5s) | **Mũi Lửa Khởi Nguyên:** Đạn thẳng tầm 9 tile, sát thương 2,0× phép, dừng ở địch đầu tiên hoặc tường (30 MP, hồi 5s) |

---

## Kẻ địch, Boss & Bẫy môi trường

### Quái thường
Chỉ số HP và sát thương của quái thường tự động tăng tiến từ Chương 1 đến Chương 3. AI hỗ trợ tìm đường BFS quanh vật cản, chọn vị trí bắn tầm xa (vantage tile) và tách cụm tự nhiên.

| Quái vật | Vai trò | HP cơ bản | Sát thương | Loại sát thương | Tầm đánh |
|---|---|---:|---:|---|---:|
| **Lính Tro** (`ash_soldier`) | Cận chiến | 45 | 10 | Vật lý | 1,1 tile |
| **Cung Thủ Tàn** (`cinder_archer`) | Tầm xa | 35 | 9 | Vật lý | 6,0 tile |
| **Tu Sĩ Lạc Hồn** (`lost_acolyte`) | Tầm xa | 40 | 12 | Phép | 6,5 tile |

### Boss cuối chương
Khi HP xuống ≤ 50%, Boss bước vào **Phase 2**, rút ngắn thời gian báo đòn (0,70s → 0,55s) và thời gian hồi phục (0,90s → 0,70s).

| Chương | Boss | HP | Giáp / Kháng phép | Bộ chiêu thức | Ký ức mở khóa |
|---|---|---:|---|---|---|
| Chương 1 | **Vệ Binh Cổng Tro** (`warden`) | 450 | 10 / 5 | Chém quạt (vật lý) · Lao thẳng (vật lý) | `memory_01` |
| Chương 2 | **Tư Tế Giam Hồn** (`priest`) | 650 | 5 / 15 | Bắn quạt 3 tia (phép) · Vòng 8 đạn (phép) | `memory_02` |
| Chương 3 | **Ý Thức Vua Cũ** (`old_king`) | 900 | 15 / 15 | Bắn quạt 5 tia (phép) · Lao thẳng (vật lý) · Vòng 8 đạn (phép) | `memory_03` |

### Bẫy gai môi trường (Chương 2 & 3)
- Vận hành theo chu kỳ `WAITING → WARNING → ACTIVE → RECOVERING` với vùng ảnh hưởng 3×3 tile.
- **Chương 2:** 3 bẫy (cảnh báo 0,80s, 14 sát thương vật lý).
- **Chương 3:** 4 bẫy (cảnh báo 0,70s, 16 sát thương vật lý).
- Tự động vô hiệu hóa ngay khi tiêu diệt hết quái trong phòng.

---

## Hệ thống Kinh tế, Cửa hàng & Lưu trữ

- **Cửa hàng trong chương:** Mở tại cổng dịch chuyển sau khi hoàn thành 2 phòng đầu mỗi chương. Cung cấp 8 vật phẩm tương thích class (vũ khí và giáp bậc Bạc / Vàng / Kim cương, cùng bình hồi HP/MP, mang tối đa 3 bình mỗi loại).
- **Checkpoint & Hoàn tác khi thất bại:** Game tự động lưu checkpoint ở đầu mỗi chương. Nếu gục ngã và chọn *Thử lại chương*, nhân vật quay về đầu chương và mất phần Vàng / Mảnh Hồn chưa lưu trong chương đó; Mảnh Hồn đã ngân hàng hóa, nâng cấp vĩnh viễn và Nhật ký vẫn được giữ nguyên.
- **Vị trí lưu dữ liệu mặc định:**
  - Windows: `%LOCALAPPDATA%\Pyralis\save.json` (kèm `save.json.bak` và `settings.json`).
  - Hệ điều hành khác: `~/.pyralis/`.
  - Hỗ trợ ghi đè thư mục lưu thử nghiệm qua tham số JVM `-Dpyralis.saveDir=<đường_dẫn>`.

---

## Điều khiển & Giao diện

| Phím / Thao tác | Chức năng |
|---|---|
| `W` `A` `S` `D` | Di chuyển nhân vật trên bản đồ |
| Click chuột trái vào địch | Thực hiện 1 đòn đánh thường (giữ chuột không tự đánh lặp) |
| `Q` → Click chuột trái | Bật vùng ngắm kỹ năng (*Trảm Tro* 14 MP / *Mũi Lửa Khởi Nguyên* 30 MP, hồi 5 giây) và click để thi triển |
| `Q` / Chuột phải / `Esc` | Hủy chế độ đang ngắm kỹ năng (không tốn mana) |
| `Space` | Lướt nhanh (Dash) theo hướng di chuyển (Đấu sĩ: 18 stamina, hồi 0,6s; Pháp sư: 25 stamina, hồi 0,8s) |
| `1` / `2` | Dùng bình hồi HP / MP khi đang chiến đấu (hồi chung 1 giây) |
| `E` | Mở lựa chọn đi tiếp hoặc vào Cửa hàng khi đứng gần cổng (shop mở sau khi clear 2 phòng đầu mỗi chương) |
| `Esc` | Tạm dừng / tiếp tục trận đấu hoặc đóng hộp thoại đang mở |

- **Menu chính:** **Chơi mới** (chọn Đấu sĩ/Pháp sư), **Tiếp tục** (quay về checkpoint đầu chương), **Chỉ số & Kỹ năng** (xem chỉ số và nâng cấp vĩnh viễn bằng Mảnh Hồn đã lưu), **Nhật ký** (đọc lại các mảnh ký ức đã mở khóa), **Thiết lập** (âm lượng) và **Credits & nguồn**.
- Mất focus cửa sổ sẽ tự động tạm dừng gameplay và yêu cầu bấm tiếp tục.
- **Bản chơi thử Windows:** Giải nén toàn bộ file ZIP và mở `bin/pyralis-review.bat`; dữ liệu save chơi thử được tách riêng khỏi save chơi thường (yêu cầu Java 21 trở lên).

---

## Yêu cầu hệ thống & Hướng dẫn chạy

### Yêu cầu
- **JDK 21 trở lên** (mã nguồn Java đặt mục tiêu biên dịch ở bản 21).
- **Windows** để chạy trực tiếp các script `.bat` / `.ps1` đi kèm.
- Kết nối Internet ở lần build đầu tiên để Gradle tải thư viện phụ thuộc.

> **Lưu ý kỹ thuật:** LWJGL3 được cố định ở phiên bản `3.4.3` vì libGDX `1.14.2` mặc định chọn `3.3.3` vốn không tương thích với Java 25 trở lên. Mục tiêu mã nguồn vẫn giữ ở Java 21 theo đúng đặc tả.

### Chạy và kiểm thử từ mã nguồn
Mở terminal tại thư mục gốc của dự án và chạy:

```powershell
# Chạy game trên Desktop
.\gradlew.bat :lwjgl3:run

# Chạy toàn bộ bộ kiểm thử tự động (JUnit)
.\gradlew.bat :core:test

# Build và kiểm tra toàn bộ dự án
.\gradlew.bat build
```

### Đóng gói bản chạy độc lập (ngoài IDE)

```powershell
.\gradlew.bat :lwjgl3:distZip
```

File nén được xuất ra tại `lwjgl3/build/distributions`. Giải nén toàn bộ thư mục và chạy `bin/pyralis.bat` (hoặc `bin/pyralis-review.bat` để dùng profile chơi thử riêng). Gói phân phối đã bao gồm đầy đủ thư mục `assets` và chỉ cần máy cài sẵn JDK/JRE 21+ trong `PATH`.

---

## Kiến trúc mã nguồn & Cấu trúc dự án

### Các gói chính trong `core/src/main/java/io/github/pyralis/`

| Package | Vai trò |
|---|---|
| `model` | Mô hình thực thể OOP (`Entity`, `CombatEntity`, `Fighter`, `Mage`, `EnemyCombatEntity`, `Stats`, `Vitals`, `Equipment`, `EntityFactory`) |
| `combat` | Hệ thống sát thương (`CombatSystem`, `DamageCalculator`), kỹ năng (`ConeSlashSkill`, `ProjectileSkill`), đạn có object pooling (`RoomProjectiles`), lướt/i-frame (`PlayerSurvival`) và sát thương bẫy |
| `controller` | AI quái thường (`MobController`), AI Boss 2 giai đoạn (`BossController`, `BossPattern`), điều hướng và chu kỳ bẫy (`HazardCycleController`) |
| `world` | Đọc bản đồ Tiled `.tmx` (`TiledRoomLoader`), va chạm lưới & raycast (`GridCollisionWorld`), tìm đường BFS (`PathfindingBFS`) và cổng dịch chuyển (`PortalService`) |
| `progression` | Vòng đời chiến dịch (`CampaignSession`), phiên phòng chơi (`RoomPlaySession`), giao dịch chuyển chương (`CampaignTransactions`) |
| `economy` | Danh mục vật phẩm (`EconomyCatalog`), cửa hàng (`ShopService`), nâng cấp vĩnh viễn (`UpgradeService`), bình hồi phục (`PotionService`) |
| `persistence` | DTO lưu trữ Schema v3 (`SaveDtos`), đọc/ghi nguyên tử + backup (`SaveRepository`), kiểm tra và nâng cấp phiên bản save (`SaveValidation`) |
| `story` | Quản lý cốt truyện phân mảnh (`StoryCatalog`, `BossStoryService`, `JournalService`, `StoryPlayback`) |
| `audio` | Quản lý âm thanh độc lập thiết bị (`AudioCatalog`, `AudioService`, `LibGdxAudioOutput`, `RoomAudioBridge`, `SettingsRepository`) |
| `input` & `movement` | Chuyển đổi sự kiện phím/chuột thành `InputFrame` trung lập (`LibGdxInputAdapter`, `ViewportInputGate`) và xử lý di chuyển va chạm (`PlayerMovement`) |
| `presentation` | Toàn bộ màn hình Scene2D (`MainMenuScreen`, `CharacterSelectScreen`, `ClassStatsScreen`, `JournalScreen`, `GameScreen`), HUD, renderer thế giới, hiệu ứng VFX và số sát thương |

### Bố cục thư mục dự án

- `core/`: Logic game cốt lõi độc lập nền tảng (di chuyển, input, bản đồ Tiled, va chạm, chiến đấu, AI, kinh tế, cốt truyện, âm thanh, giao diện).
- `lwjgl3/`: Điểm khởi chạy desktop (`Lwjgl3Launcher.java`) và cấu hình đóng gói bản phân phối.
- `assets/maps/`: 2 mẫu phòng thường (`normal-l-pairs.tmx`, `normal-four-bars.tmx`) và 1 phòng Boss mở (`boss-open.tmx`) tuân theo quy ước layer của phần A; giữ lại `test-room.tmx` làm tham chiếu.
- `assets/textures/` & `assets/data/animations/`: Sprite sheet đã chuẩn hóa cho nhân vật (64×64), quái thường (64×64), Boss (96×96), hiệu ứng chiến đấu (5 bộ VFX) và định nghĩa animation JSON.
- `assets/sprites/hazards/`: Sprite sheet bẫy gai (`spike-trap.png`, 128×32).
- `assets/ui/` & `assets/data/items.json`: 21 icon pixel, Scene2D Skin, font tiếng Việt (Pyralis Ember cho tiêu đề, Noto Sans cho nội dung) và cấu hình vật phẩm/cân bằng.
- `assets/audio/` & `assets/data/audio.json`: 20 file SFX `.wav`, nhạc nền `embers-loop.wav` và cấu hình trộn âm.
- `art/previews/`: Các file ảnh/GIF xem trước hoạt ảnh, bản đồ, HUD và cửa hàng (runtime sử dụng PNG, không dùng GIF).
- `tools/`: Bộ script PowerShell/Java tái tạo asset (`build-room-assets.ps1`, `build-ui-kit.ps1`, `build-title-audio.ps1`,...) và chạy kiểm tra smoke desktop (`preview-e1.ps1` → `preview-e5.ps1`, `preview-phase1.ps1` → `preview-phase5.ps1`).
- `docs/`: Toàn bộ tài liệu thiết kế, đặc tả kỹ thuật (`SPEC_PYRALIS.md` — bản snapshot của SPEC v1.0 ngày 12/11/2026), quy chuẩn asset (`map-authoring.md`, `character-assets.md`, `enemy-assets.md`, `boss-assets.md`, `combat-effects.md`, `ui-assets.md`, `sound-effects.md`, `item-balance.md`, `story-content.md`) và bằng chứng kiểm thử từng giai đoạn.

---

## Lịch sử tích hợp (E1–E5)

> Các mục dưới đây là **bản ghi lịch sử tích hợp theo từng mốc E1–E5**. Trạng thái hoàn thiện cuối cùng nằm trong các tài liệu Phase 1–5 ở đầu trang.

- **E1 — Tích hợp khung dự án (`codex/integration-abcd`):** Ghép mã nguồn B/C/D lên nền desktop của A, đảm bảo biên dịch chung giữa các package. Xem [E1 validation](docs/e1-validation.md) (15 test), [B/C/D review requests](docs/review-requests/README.md) và script `.\tools\preview-e1.ps1`.
- **E2 — Trình diễn & Đồ họa (`codex/part-e2-presentation`):** Bổ sung 3 bản đồ chính thức, render sprite từ nguồn, HUD tài nguyên/phòng/Boss, vùng ngắm kỹ năng, cổng chặn input khi pause/mất focus, chuyển phòng và hiệu ứng grayscale chỉ áp dụng lên thế giới khi chết. Xem [E2 scope & validation](docs/e2-presentation.md) (24 test), `.\tools\build-room-assets.ps1` và `.\tools\preview-e2.ps1`.
- **E3 — Kinh tế & Nâng cấp (`codex/part-e3-economy`):** Bổ sung thưởng Vàng/Mảnh Hồn, cửa hàng 8 vật phẩm theo class, nâng cấp vĩnh viễn tại Menu và nâng cấp hệ thống lưu trữ (schema2). Mảnh Hồn tạm hoàn tác khi chết và chỉ ngân hàng hóa nguyên tử khi qua chương/chiến thắng. Xem [E3 validation](docs/e3-economy.md) (47 test) và `.\tools\preview-e3.ps1`.
- **E4 — Cốt truyện & Nhật ký (`codex/part-e4-story`):** Thêm 3 mảnh ký ức tiếng Việt theo SPEC, trình đọc tự cuộn/tĩnh, xem lại Nhật ký chỉ đọc, cơ chế thử lưu lại khi lỗi và luồng chiến thắng cuối game. Xem [E4 validation](docs/e4-story.md) (57 test) và `.\tools\preview-e4.ps1`.
- **E5 — Âm thanh & Gói chơi thử (`codex/part-e5-audio`):** Bổ sung cầu nối âm thanh theo màn chơi với 20 SFX được cache, nhạc nền stream, bảng chỉnh âm lượng tại Menu/Pause, màn hình Credits và gói ZIP review (`bin/pyralis-review.bat`). Xem [E5 validation](docs/e5-audio.md) (69 test) và `.\tools\preview-e5.ps1 -FromZip`.

---

## Ghi chú đặc tả

`docs/SPEC_PYRALIS.md` là bản lưu trữ đánh giá của đặc tả chung **SPEC v1.0 (12/11/2026)**. Khi thay đổi bất kỳ cơ chế cốt lõi nào đã chốt, cần giữ đồng bộ giữa mã nguồn và tài liệu đặc tả này.
