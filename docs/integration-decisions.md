# Bản chốt thiết kế và phối hợp A/B/C/D/E

12/11/2026, theo các câu trả lời người dùng; đồng bộ SPEC v1.0. E1 đang triển khai trên `codex/integration-abcd`, tách từ nền A, để B/C/D review. Các ảnh là tham khảo layout, không phải chỉ dẫn kỹ thuật hay texture đã cấp phép dùng trực tiếp.

## Các cơ chế đã chốt

| Chủ đề | Quyết định |
|---|---|
| Nhân vật/level | Đấu sĩ, pháp sư; không XP/level nhân vật |
| Loot | Mob/boss chỉ cho vàng và Mảnh Hồn; hiệu ứng bay về HUD, tự cộng sau xác nhận; không đi nhặt, không đồ/bình thưởng |
| Vật phẩm | Ngoài đồ/bình khởi đầu, chỉ mua bằng vàng. Đồng mặc định; shop bán Bạc/Vàng/Kim cương |
| Shop | Đấu sĩ chỉ kiếm, pháp sư chỉ trượng; giáp/bình chung; 8 món cùng màn hình, 4×2; mở sau R2 từng chapter |
| Nâng cấp | Chỉ menu chính → chọn class → Chỉ số & Kỹ năng; ví Soul chung, bậc riêng/class; giữ qua chết/Chơi mới |
| Phạm vi nâng | HP tối đa, attack power, mana tối đa, sát thương skill; mỗi mục bậc 0–3; các chỉ số khác chỉ xem |
| Soul khi chết | Phần kiếm trong chapter thất bại bị hoàn nguyên; nâng cấp và khoản đã tiêu hợp lệ ở menu không được hoàn lại |
| Camera | Phòng lớn hơn màn hình, camera theo nhân vật và clamp biên; viewport world hiện 20×11,25 |
| Phòng thường | Hai mẫu theo ảnh, tường dày 1 tile, lối chính ≥2 tile, các vùng chiến đấu/spawn/cổng liên thông |
| Phòng boss | Không vật cản/tường ở bên trong; biên ngoài vẫn kín, chặn entity/đạn |
| Tỉ lệ thử | Tile 32×32, hitbox player/mob 0,6×0,6 tile, boss 1,2×1,2; không lấy hình kiếm/mũ làm hitbox |
| Khi chết | Dừng gameplay ngay; world chuyển xám khoảng 0,4 giây, bảng Thất bại giữ màu; Retry chapter/Về menu |

Giá/mức tăng cụ thể vẫn là đề xuất playtest: stat +5 HP/+1 power/+5 mana mỗi bậc, giá 10/20/30 Soul; skill +10% hệ số gốc/bậc, giá 20/40/60. Skill không đổi tầm, chi phí, cooldown, pattern/animation. Nguồn thu đề xuất: mob 8 vàng +1 Soul; boss 80 vàng +10 Soul; clear phòng thường thêm10 vàng, không cộng lại vàng mob. Không còn bình R2/R3, đồ Bạc boss1/2 hoặc +40 bù đồ. Không cần xác nhận lại các cơ chế đã chốt chỉ vì thay số cân bằng.

## Hợp đồng tiền/Soul/checkpoint

Một ví Mảnh Hồn dùng chung không đồng nghĩa UI được giữ một số dư riêng ở từng screen:

- Profile giữ `soulBalance` đã lưu và `upgrades.fighter`/`upgrades.mage` (mỗi class 4 bậc). D sở hữu trạng thái/lưu, E yêu cầu mua, B tính chỉ số hiệu lực.
- Session giữ vàng đang chơi và `soulsEarnedInChapter` tạm. HUD có thể hiện ví Soul đã lưu + phần tạm, kèm số chưa lưu; menu chỉ cho tiêu phần đã lưu. Không cần entity nhặt đồ.
- Mob chết được D xác nhận một lần theo roomInstance/entityId sau xử lý tick; nếu player còn sống thì cộng tài nguyên và phát RewardEvent cho E vẽ. Callback animation không cấp tiền.
- Retry/về menu/thoát giữa chapter: vàng/đồ/bình/stock về checkpoint, phần Soul tạm bỏ đi. Profile nâng cấp mới nhất không bị snapshot cũ ghi đè; phí nâng đã chi không quay lại.
- Sang chapter mới: giữ luật shop của chapter nguồn, chốt Soul tạm vào profile cùng checkpoint mới bằng một giao dịch lưu, reset phần tạm. Thắng cuối cũng chốt Soul cùng completedGame và checkpoint rỗng. Không bank Soul nhờ lưu story/profile giữa chapter.
- Mua nâng cấp chỉ ở menu: kiểm tra class/mục/bậc/giá/số dư, lưu ví đã trừ + bậc mới cùng lúc. Nếu checkpoint thuộc class được nâng thì tính lại startVitals đầy theo max mới, giữ toàn bộ tiến trình/đồ/vàng/stock đầu chapter. Lưu lỗi không áp nửa giao dịch và không báo thành công.
- Chơi mới giữ profile/Soul/nâng/truyện, tạo chiến dịch mới với vàng0, đồ Đồng và hai bình mỗi loại. Chọn class để xem/nâng không đổi class của checkpoint Continue.

Ví dụ cần nghiệm thu khi thực hiện: profile20 Soul → nâng fighter HP bậc1 giá10 → còn10; mage HP vẫn bậc0. Continue, kiếm5 Soul rồi chết → bỏ5, vẫn còn10 đã lưu và fighter HP bậc1. Không trả lại10 phí nâng. Nếu ghép thành một số duy nhất rồi restore snapshot20 sẽ phát sinh nâng miễn phí.

## Các nhánh đã đọc

Snapshot từ lần kiểm tra GitHub 12/11/2026, không khẳng định là commit mới nhất trong tương lai:

| Chủ sở hữu | Nhánh / commit đã đọc | Dùng tiếp và việc phải xử lý |
|---|---|---|
| A | `codex/part-a-implementation` / `37ea8dc` | Nền Gradle/core/lwjgl3, input, map/collision/camera. Asset/UI/font/SFX gần đây vẫn là local chưa nằm trong commit này |
| B | `feature/part-b-combat` / `0ea9a58` | Imported into `io.github.pyralis.*`. Two compile blockers fixed. Basic attacks still return null; skill/projectile behavior and typed preview remain incomplete |
| C | `feature-part-c-enemies` / `a034b60` | Controllers, definitions and BFS imported. Enemy state now extends B's `CombatEntity`; C's separate HP/position model removed. `CollisionNavigationAdapter` routes movement fit and line of sight through A's `CollisionWorld` |
| D | `feature/part-d-progression` / `327e3f5` (code introduced by `1f5b3cd`) | Progression/save/portal imported into `io.github.pyralis.*`. New campaign now starts with the Bronze weapon/armor and 8-item class stock. Old reward logic and schema1 remain pending E3 |

These hashes were refreshed from GitHub at the start of E1. Source branches remain unchanged. No per-branch tests were run.

## Current E5 status

E3 adds schema2/profile Soul/ranks, validated per-death rewards, 8-card shop and menu upgrades with atomic persistence. E4 adds authored story data, measured static/credits reader, unlock-save gate and read-only journal/final victory flow; see [e4-story.md](e4-story.md). See [e3-economy.md](e3-economy.md). These adapters are implemented for owner review, not yet accepted/merged. Combat/AI/cooldown remain pending B/C; price/difficulty playtest remains open. E5 now adds audio/settings/music/credits and real potion use; see [e5-audio.md](e5-audio.md). The E1 observations below are historical, not the current economy/UI behavior.

## E1 implementation status (historical)

- Branch: `codex/integration-abcd`, created from A commit `37ea8dc`, pushed for [PR #8](https://github.com/nguyenquangminh17082005/Pyralis/pull/8); source refs are listed above. No merge has been performed.
- B's code is now in the Gradle `core` module. `io.github.pyralis.model.CombatEntity` is the sole shared HP/vitals/equipment model. Enemy-specific movement/role values live in `EnemyCombatEntity`, a subtype; C's `DamageType` was removed in favor of B's `io.github.pyralis.combat.DamageType`.
- C's AI position calculations use a copied `Vector2`; writes go through `setWorldPosition`. `CollisionNavigationAdapter` delegates fit and raycast checks to A's collision world. The adapter is available but not yet wired into a live room loop.
- D's persistence, campaign, room, and portal classes use `io.github.pyralis.*`. Initial new-game equipment/stock now matches the confirmed Bronze start and 8-item class catalog. The profile still has schema1 and no Soul/upgrades; old free rewards remain until E3.
- E1 UI now has main menu, class selection with player sprites, and a read-only class stats/upgrade layout. New/Continue use D's save/session API; the selected class is instantiated as B's `Fighter`/`Mage`. Journal/settings and upgrade purchase are intentionally not connected yet.
- `:core:test` passes 15 tests, including 4 new cross-module tests. `:lwjgl3:installDist` and the hidden-window desktop smoke pass New/Continue for both classes, shared Skin/input lifecycle, body-font glyphs and resize at 1280×720/960×540. Smoke saves are isolated; see `e1-validation.md`.

### E1.2 contracts still to settle

1. C's `EnemyAttackSink` emits fixed raw damage, while B's `DamageEvent` accepts a power coefficient. Agree the bridge's representation, target resolution, collision check, event timing, and single death-event owner before connecting AI to live combat.
2. B's `CombatContext` currently carries only simulation time. It does not expose active entities, collision/raycast, or a typed skill preview/cooldown snapshot. The UI cannot infer those fields safely.
3. B's basic-attack methods return `null`, and skill/projectile code still contains TODO behavior. Compilation proves package compatibility, not functional combat.
4. E3 now implements saved/pending Soul, per-class ranks, schema2 migration and transactions; D review remains pending. E1 read-only menu has been replaced by real E3 upgrades.
5. E2 now connects campaign room IDs to RoomCatalog and authored TMX maps with the real sprites/HUD. See `e2-presentation.md`; AI/cast/cooldown and new economy contracts are still pending.

## Việc còn lại trong E1

1. **B xác nhận combat-facing DTO/command.** Chốt kết quả đánh thường, typed preview/cooldown, current/max vitals và modifier; sửa TODO đánh thường/skill/projectile theo phạm vi nhóm. Không để E suy ra logic từ `Object`, mảng `float`, hay tự cộng sát thương.
2. **B/C thống nhất bridge AI → combat.** Chốt cách đổi raw damage thành combat event, mục tiêu, va chạm, thời gian áp dụng và callback chết một lần. C tiếp tục dùng `EnemyCombatEntity`; không đưa lại model HP/position thứ hai.
3. **D xác nhận campaign/save surface.** E1 đã gọi New/Continue/restore checkpoint. D/E cần chốt mã lỗi/API thật và lên kế hoạch schema2 cho Soul/per-class upgrades ở E3; không để saveProfileOnly làm rơi trường mới.
4. **A/C nối adapter vào room runtime ở E2.** `CollisionNavigationAdapter` hiện có nhưng chưa được tạo từ room đang chơi; map/AI/spawn và portal vẫn đang ở các phase sau.
5. **E tiếp tục từ các screen mới.** Main menu, chọn class, thống kê và bảng nâng chỉ đọc đã có. Nối mua nâng ở E3, Nhật ký ở E4, thiết lập âm thanh ở E5. `GameScreen` vẫn tải map thử của A.

Các yêu cầu B/C/D nằm trong `review-requests/part-b.md`, `part-c.md`, `part-d.md`, sẵn để giao đúng người trên GitHub. E1 vẫn mở tới khi hợp đồng API đã được xác nhận và nối thật.

## Bàn giao để thành viên review và accept

1. Hoàn thiện phần E1 cần review, compile lại, rồi commit các file thuộc phần tích hợp theo từng thay đổi nhỏ có thể đọc được. Các asset/runtime files được screen mới dùng cũng phải nằm trong PR; hiện chúng còn untracked trên máy.
2. Push `codex/integration-abcd` và mở một PR vào nhánh tích hợp mà nhóm chọn. Gửi B/C/D yêu cầu review trên cùng PR để họ xác nhận phần model, AI bridge và progression/save. Người có quyền ghi có thể approve và merge; nếu chỉ có quyền đọc thì họ vẫn review/comment nhưng không merge được.
3. Không mở ba PR giống nhau vào B/C/D. Nhánh B không có lịch sử chung với A/main; các nhánh C/D không chứa nền A. Nếu nhóm yêu cầu cập nhật từng nhánh thành viên, tách commit theo chủ sở hữu rồi cherry-pick hoặc tạo PR riêng sau khi chốt base branch và cách xử lý lịch sử.

Liên kết PR/request được theo dõi trong `review-requests/README.md`. Không tự merge hoặc đóng PR gốc của thành viên; các bản sửa tiếp theo nên tạo từ nhánh tích hợp để cùng lịch sử.

## Dữ liệu trao đổi E cần

| Từ | E đọc | E gửi/yêu cầu | Nguồn quyết định |
|---|---|---|---|
| B | Chỉ số base/meta/gear hiệu lực; vitals; cooldown; skill/target/preview | Ý định đánh/ngắm/hủy/lướt/uống bình | B kiểm tra điều kiện, tính combat; A chuyển tọa độ/collision |
| C | Entity/boss ID, HP/state/phase/telegraph, ánh xạ asset | Không tự điều khiển AI qua UI | C điều khiển AI, B xử lý damage |
| D | Phiên/chapter/phòng, shop source/destination, vàng/Soul pending, stock, profile/checkpoint, kết quả Save | New/Continue/Retry/transition, xác thực thưởng, commit giao dịch và lưu | D sở hữu trạng thái và tính nguyên tử |
| A | Asset directory, map loader/collision, viewport/input | Hỗ trợ đặt Stage trước gameplay, resize và lifecycle màn | A/E thống nhất vòng đời tài nguyên |

Tên DTO/phương thức ngoài các API đã có chỉ là đề xuất thiết kế, không tạo hàng loạt interface trước khi thống nhất với người sở hữu.

## Layout, hình và hitbox

- Ảnh gốc tại `art/source/rooms/reference-layout-01.png` / `reference-layout-02.png`, người dùng gửi12/11. `normal-l-pairs`: hai cụm L đối diện; `normal-four-bars`: bốn đoạn tường, khoảng giữa mở; `boss-open`: chỉ biên ngoài. Camera follow như cũ. Kích thước phòng thử 32×20 /36×24 vẫn là đề xuất, không phải số đã chốt.
- A hỗ trợ tileset/tường và Tiled contract, C sở hữu layout/navigation/spawn, B giữ hitbox/đơn vị, E duyệt mức dễ nhìn cùng HUD. Tọa độ tile chính xác sẽ được review bằng một ảnh layout có lưới trước khi đóng map.
- Bộ tile gọn đề xuất: 3 biến thể nền, tường ngang/dọc, 4 góc, 4 đầu mút, 1 ô đặc. Nền ít tương phản hơn nhân vật/đạn, chỉ trang trí vào decoration; không thêm collision mask mới theo hình trang trí.
- Ô sprite64 người chơi/mob tương ứng2×2 tile nguồn, boss96 tương ứng3×3; phần trống không phải hitbox. Neo chân theo JSON, dùng Nearest. Kiếm/mũ/áo choàng không cản đường; hitbox không tự đổi theo pose.
- Definition ID C hiện dùng khác tên file; đề xuất ánh xạ rõ: `ash_soldier→ash-soldier`, `cinder_archer→cinder-archer`, `lost_acolyte→lost-priest`, `warden→ash-gate-warden`, `priest→soulbound-hierophant`, `old_king→old-king-spirit`. Không sửa asset ngẫu nhiên để che lỗi lookup.
- Cảnh xám khi chết chỉ tác động world; Stage/bảng/nút giữ màu. Fade dùng đồng hồ trình bày, combat dừng ngay; không giữ gameplay chạy thêm0,4 giây để đợi hình.

## Trạng thái asset và dữ liệu cũ

Đã có body sprites, VFX, icon gear/bình/tài nguyên, Skin/font, 20 SFX và preview. Menu chọn class/chỉ số có layout nâng chỉ đọc, chưa có ví/rank thật. Chưa có icon Soul, luồng bay vàng/Soul, tileset/map theo hai ảnh và grayscale death overlay production. Các mục này nằm trong phase E2/E3.

`assets/data/items.json` và `tools/UiItemCatalog.java` đã bỏ cấu hình thưởng gear/bù vàng và thêm loot/upgrades trong E3; generator đã được đối chiếu với runtime. ZIP cũ giữ là snapshot lịch sử, không giải nén ghi đè runtime.

Xem [part-e-phases.md](part-e-phases.md) để làm từng gói; [item-balance.md](item-balance.md) để xem số thử nghiệm; `SPEC_PYRALIS.md` là bản chụp SPEC v1.0 phục vụ review trong repo.
