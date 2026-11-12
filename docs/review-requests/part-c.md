# [C/E1] Review AI trên model chung và bridge combat

Nhánh review: `codex/integration-abcd`, import phần C từ `a034b60edb3c1b10e2ca87f730d19b5d279b0f8c`.

EnemyCombatEntity kế thừa CombatEntity của B; HP chỉ nằm trong Vitals. EntityFactory tạo MeleeEnemy/RangedEnemy, giữ definitions và scaling chapter của C. AI đọc Vector2 bản sao; ghi vị trí qua setWorldPosition. CollisionNavigationAdapter dùng CollisionWorld/raycast của A.

## Cần C review/accept và phối hợp

- [ ] Xác nhận controller/factory sau khi chuyển model; không khôi phục bộ HP/position/DamageType độc lập.
- [ ] Xác nhận adapter dùng đúng hitbox 0,6 mob/1,2 boss và cùng walls A; nối adapter vào room runtime cùng A ở E2.
- [ ] Phối hợp B chốt rawDamage của EnemyAttackSink và DamageEvent hệ số; melee/cone/projectile/dash phải đi qua combat chung. Giữ nguyên hướng, bán kính/tốc độ/tầm và quy tắc dash trúng tối đa một lần.
- [ ] Chốt snapshot boss state/phase/telegraph/lockedAim; E dùng để vẽ, không điều khiển AI hay tính damage.
- [ ] Xác nhận mapping asset: ash_soldier→ash-soldier; cinder_archer→cinder-archer; lost_acolyte→lost-priest; warden→ash-gate-warden; priest→soulbound-hierophant; old_king→old-king-spirit.

Nghiệm thu E1: test factory/scaling/boss phase/BFS và test chung HP/death callback/position/collision pass. Mã controller hiện chưa được nối vào vòng chơi trực tiếp; cần giữ rõ trạng thái đó khi review.

Chuẩn bị E2 cùng A: hai layout normal-l-pairs/normal-four-bars, tường 1 tile, lối chính ≥2 tile; boss không tường trong và biên ngoài kín. Tạo nhánh sửa từ `codex/integration-abcd` và PR trở lại nhánh này. Xem `docs/integration-decisions.md` và `docs/SPEC_PYRALIS.md`.
