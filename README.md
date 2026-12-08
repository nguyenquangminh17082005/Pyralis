> Cải tiến phần A Phase 1 trên nhánh `codex/improve-p1-a`: sửa hướng nhân vật sau clear phòng. Xem [nguyên nhân, kết quả kiểm tra và bàn giao B/D/E](docs/improve-p1-a.md). Các ghi chú Phase 1–5 bên dưới là đợt hoàn thiện trước, khác với Phase 1 cải tiến ngày 18/11/2026.

> Nền chơi thử `codex/bcd-local-playtest`: đã triển khai Phase 1–5, có ZIP chơi thử và đã đồng bộ bộ kiểm thử tự động (**171/171 test đạt**). Xem [kết quả Phase 5](docs/phase5-playtest.md), [hướng dẫn chơi thử](docs/phase5-manual-checklist.md) và [kế hoạch](docs/bcd-local-playtest-plan.md). Trạng thái GitHub ghi trong tài liệu là snapshot tại thời điểm bàn giao tương ứng.

# Pyralis — Kẻ Thắp Lửa Vô Danh

Top-down roguelite for the OOP course, built with Java 21, libGDX 1.14.2, Gradle and LWJGL3 3.4.3.

## Cốt truyện mở đầu

### Khởi đầu — Thành phố không thể tắt

Từng có một vương quốc mang tên **Pyralis**, nơi những mái nhà sáng đèn thâu đêm và tiếng người gọi nhau vang khắp những con đường lát đá. Rồi thảm họa ập xuống, phủ kín cả thành phố dưới lớp tro tàn.

Thế nhưng Pyralis không được phép yên nghỉ. Sâu trong lòng tàn tích, một **Ngọn Lửa** vẫn âm ỉ cháy, níu giữ mọi linh hồn ở lại ngay khoảnh khắc cuối cùng của họ. Bên ngoài **Cổng Tro**, những người lính vẫn nâng khiên chặn mọi bước chân; trong đại điện, những lời cầu nguyện vẫn vang lên không dứt. Mỗi khi ánh lửa bùng lên, mọi thứ lại quay về điểm xuất phát — một vòng lặp bị đóng băng không có ngày mai.

Bạn tỉnh dậy trước cánh cổng hoang tàn với danh xưng **Kẻ Thắp Lửa Vô Danh**, bước vào trận chiến dưới hình thái của một **Đấu sĩ** hoặc một **Pháp sư**. Không ai còn nhớ bạn là ai, và phía sau cánh cổng cũng chẳng còn ai đợi bạn trở về. Thứ duy nhất dẫn lối là hơi nóng vọng ra từ tâm lò vương triều.

Hãy bước qua Cổng Tro, vượt qua ba kẻ canh giữ tàn tích, ghép lại những mảnh ký ức đã mất — và khép lại vòng lặp của Pyralis.

> Trò chơi sử dụng lối **kể chuyện phân mảnh**: đánh bại Boss cuối mỗi chương (**Vệ Binh Cổng Tro**, **Tư Tế Giam Hồn**, **Ý Thức Vua Cũ**) sẽ mở khóa một mảnh ký ức (`memory_01` – `memory_03`) và lưu vĩnh viễn vào mục **Nhật ký** tại Menu chính để người chơi đọc lại bất cứ lúc nào.

## Requirements

- JDK 21 or newer. Java sources target release 21.
- Windows for the supplied desktop commands.
- Internet access on the first build so Gradle can download dependencies.

LWJGL3 is pinned to 3.4.3 because libGDX 1.14.2 otherwise selects 3.3.3, which does not support running on Java 25 and newer. The Java source target remains 21 as agreed in the specification.

## Run and verify

From the repository root, run:

    .\gradlew.bat :lwjgl3:run
    .\gradlew.bat :core:test
    .\gradlew.bat build

To create a desktop distribution that runs outside the IDE:

    .\gradlew.bat :lwjgl3:distZip

The archive is written to lwjgl3/build/distributions. Extract it and run the pyralis.bat file under bin. The distribution contains the assets folder and requires a JDK/JRE 21 or newer on PATH.

## Controls in the local playtest

| Phím / Thao tác | Chức năng |
|---|---|
| `W` `A` `S` `D` | Di chuyển nhân vật trên bản đồ |
| Click chuột trái vào địch | Thực hiện 1 đòn đánh thường (giữ chuột không tự đánh lặp) |
| `Q` → Click chuột trái | Bật vùng ngắm kỹ năng (*Trảm Tro* 14 MP / *Mũi Lửa Khởi Nguyên* 30 MP, hồi 5 giây) và click để thi triển |
| `Q` / Chuột phải / `Esc` | Hủy chế độ đang ngắm kỹ năng (không tốn mana) |
| `Space` | Lướt nhanh (Dash) theo hướng di chuyển (Đấu sĩ: 18 stamina, hồi 0,6s; Pháp sư: 25 stamina, hồi 0,8s) |
| `1` / `2` | Dùng bình hồi HP / MP khi đang chiến đấu (hồi chung 1 giây) |
| `E` | Mở lựa chọn đi tiếp hoặc vào Cửa hàng khi đứng gần cổng (shop mở sau khi clear 2 phòng đầu mỗi chapter) |
| `Esc` | Tạm dừng / tiếp tục trận đấu hoặc đóng hộp thoại đang mở |

- Main menu: **Chơi mới** chọn Đấu sĩ/Pháp sư; **Tiếp tục** quay về checkpoint đầu chapter. Có **Nhật ký**, **Chỉ số & Kỹ năng** (nâng cấp bằng Mảnh Hồn đã lưu), **Thiết lập** và **Credits & nguồn**.
- Mất focus cửa sổ sẽ tự dừng gameplay và cần bấm tiếp tục.
- Windows: giải nén ZIP đầy đủ và mở `bin/pyralis-review.bat`; save thử tách khỏi save chơi thường. Cần Java 21 trở lên.

## E1 integration review

**Historical E1–E5 snapshots below:** current local integration status is recorded in the Phase 1–5 documents above.

The `codex/integration-abcd` branch imports B/C/D source onto A's desktop foundation. The shared model/packages compile together. Combat/AI/progression loops are not fully connected; B/C/D requests remain open.

- [E1 validation](docs/e1-validation.md): 15 tests and a hidden-window native menu/New/Continue check.
- [B/C/D review requests](docs/review-requests/README.md): API gaps, owners, and review tracking.
- Run `.\tools\preview-e1.ps1` for the desktop check with an isolated save directory and screenshots.

## E2 presentation review

`codex/part-e2-presentation` adds three authored maps, source-derived sprite rendering, real resource/room/boss HUD, target and typed legacy skill previews, pause/focus input gates, D portal/room transitions and world-only grayscale on death. Enemy AI/cast, cooldown, Soul/reward events and shop transactions remain pending their owner APIs.

- [E2 scope, validation and screenshots](docs/e2-presentation.md): 24 passing tests and native desktop smoke, with fixtures clearly separated from production behavior.
- `.\tools\build-room-assets.ps1` regenerates tiles, maps, layout previews and Soul icon.
- `.\tools\preview-e2.ps1` runs the isolated hidden-window check. The app uses the authored maps instead of the A placeholder scene.

## E3 economy review

`codex/part-e3-economy` adds authoritative gold/Soul rewards, the 8-item class shop, menu-only permanent upgrades and schema2 save/migration. Pending chapter Soul rolls back; banking occurs atomically with the next chapter checkpoint/final victory. Shop source chapter and stock are preserved until transition. No item rewards remain.

- [E3 implementation and validation](docs/e3-economy.md): 47 passing tests, isolated native UI/transaction fixtures and screenshots.
- `.\tools\preview-e3.ps1` checks both class shops/upgrades, confirmation, save failure/retry, chapter bank and death rollback using a separate save directory.
- Combat/AI remains incomplete in B/C. Owner review and balance playtest remain open; native test damage/budget fixtures do not establish difficulty or playable combat.

## E4 story and journal review

`codex/part-e4-story` adds three original Vietnamese memories from the approved SPEC outline, measured static/credits readers, read-only journal replay, unlock-save retry and the final story/victory flow. Journal is now enabled in the main menu. Skip retains unlocks; replay never rewards/banks/saves. Final victory appears only after the atomic bank succeeds.

- [E4 implementation, prose source and validation](docs/e4-story.md): 57 passing tests and isolated native reader/journal/save fixtures.
- `.\tools\preview-e4.ps1` verifies three memories, actual glyph coverage, pause/focus, manual replay, save failures/retry, final victory, new game and resize.
- Combat/AI remains pending B/C. E4 UI/transactions are implemented for owner review; native fixture damage does not establish real combat or balance.

## E5 audio and review package

`codex/part-e5-audio` adds a scene-owned audio bridge with 20 cached SFX, streamed original music, master/SFX/music settings in Menu/Pause and Credits (including the user-confirmed Meta AI character sources). Keys 1/2 consume HP/MP potions only when useful. Audio never changes rewards or gameplay time.

- [E5 scope, event API and validation](docs/e5-audio.md): 69 passing tests, real-audio native smoke and E4 regression.
- `.\tools\preview-e5.ps1 -FromZip` checks a freshly unpacked desktop ZIP using an isolated save and actual audio device.
- After extracting the entire ZIP, Windows reviewers can open `bin/pyralis-review.bat` (Java 21+) to use a separate Pyralis-Review profile.
- Combat/AI and eight accepted-action audio callbacks still await B/C. Human listening, second-PC verification and a fully playable two-class campaign remain open; no runtime kill/win/budget cheats were added.

## Project layout

- core: game-independent movement, input frame, Tiled map loading and collision.
- lwjgl3: desktop launcher and the first playable integration screen.
- assets/maps: two normal room templates and an open boss room with the agreed A layer names; the historical test-room is retained as a reference.
- docs/map-authoring.md: required Tiled layers, spawn object rules and desktop packaging notes.
- docs/part-a-checklist.md: scope and handoff checklist for member A.
- assets/textures/characters and assets/data/animations: normalized fighter/mage sheets and animation definitions.
- docs/character-assets.md: 64x64 frame layout, foot anchor, playback timing, B/E handoff and regeneration commands.
- art/previews/characters-animation.gif: walking and attack/cast preview; the runtime uses PNG, not GIF.
- docs/combat-effects.md: five combat VFX sheets, frame/anchor/timing contracts and regeneration commands.
- art/previews/combat-effects-animation.gif: character and combat VFX preview for B/E.
- docs/enemy-assets.md: three ordinary enemies, 64x64 frames and C/E AI-animation handoff.
- art/previews/enemies-animation.gif: walking in both directions, telegraph, attack and recovery preview.
- docs/boss-assets.md: three bosses, 96x96 frames, ability bindings and phase timing handoff.
- art/previews/bosses-animation.gif: boss movement and primary/secondary ability-pose preview.
- docs/ui-assets.md: 21 pixel icons, four equipment tiers, Scene2D Skin, Vietnamese fonts and runnable HUD/shop preview.
- docs/item-balance.md: proposed prices/stats/rewards; Bronze starter equipment, Silver/Gold/Diamond shop upgrades.
- assets/ui and assets/data/items.json: UI runtime assets and proposed item definitions. Run tools/preview-ui.ps1 for the separate design demo.
- docs/title-font.md: original Pyralis Ember pixel title fonts with Vietnamese glyphs; body text remains Noto Sans.
- docs/sound-effects.md: 20 lightweight synthesized retro SFX, event bindings and proposed mix settings.
- tools/preview-title-audio.ps1: clickable soundboard and font specimen; tools/build-title-audio.ps1 regenerates these assets.
- docs/part-e-phases.md: five implementation phases for E, with task checklists, B/C/D dependencies and acceptance criteria.
- docs/integration-decisions.md: confirmed mechanics, imported source SHAs, E1 status and API contracts still needed from B/C/D.

`docs/SPEC_PYRALIS.md` is the review snapshot of the shared SPEC v1.0 (12/11/2026), copied from the parent workspace specification. Keep the two copies synchronized when changing confirmed mechanics.
