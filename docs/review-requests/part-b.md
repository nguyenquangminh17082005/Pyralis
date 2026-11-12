# [B/E1] Chốt combat API và review model tích hợp

Nhánh review: `codex/integration-abcd`, import phần B từ `0ea9a581b53d959843a5b112afe48627bf1344f5` vào `core/src/main/java/io/github/pyralis`.

Đã sửa import DamageResult, getter `getTargetId`, import `Pool.Poolable`; model chung có callback chết một lần. Player được tạo từ `PlayableCharacterFactory`; enemy của C kế thừa cùng `CombatEntity`, dùng cùng Vitals/Equipment/DamageType. Menu New/Continue đã dùng model này.

## Cần B review/accept và hoàn thiện

- [ ] Xác nhận package/model và các chỉnh sửa tích hợp; giữ một DamageCalculator cho vật lý/phép.
- [ ] Chốt snapshot chỉ số base/effective, current/max vitals, cooldown và trạng thái skill để E đọc. Preview cần kiểu rõ (gốc/hướng/tầm/bán kính/góc/điểm bị chặn); `Skill.getPreview` hiện trả Object.
- [ ] Đánh thường trả ActionResult cụ thể; MeleeEntity/RangedEntity hiện trả null. CombatContext hiện chỉ có simulationTime; chốt cách nhận active entities, CollisionWorld và cổng phát damage/projectile.
- [ ] Phối hợp C chốt EnemyAttackSink: hiện C phát raw damage còn DamageEvent của B nhận hệ số power. Thống nhất chuyển đổi một lần trước crit/giáp/kháng.
- [ ] Giữ callback chết chỉ báo entity ID cho RoomSession; quyết định thưởng được D thực hiện sau toàn bộ tick và kiểm tra player còn sống. Không cấp thưởng trong callback UI.
- [ ] Hoàn thiện TODO skill/projectile pool thuộc B; không để SUCCESS khi chưa có tác động thật.

Nghiệm thu: mỗi click tạo một ý định đánh, cooldown đúng; tường chặn; đòn/skill hợp lệ thực sự phát damage/projectile; E đọc được typed snapshot/preview. Không thêm level/XP hoặc hệ sát thương khác.

Tạo nhánh sửa từ `codex/integration-abcd` và PR trở lại nhánh này để tiếp tục tích hợp. E2 dùng snapshot; meta bonus và giao dịch nâng cấp nối ở E3. SPEC và các số thử tại `docs/SPEC_PYRALIS.md`, `docs/item-balance.md`.
