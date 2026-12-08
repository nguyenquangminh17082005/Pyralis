# [D/E1] Review New/Continue và chốt contract profile/checkpoint

Nhánh review: `codex/integration-abcd`, import phần D từ `327e3f51fd77f6907c0acb7fdce64958f8699b86` (source xuất hiện ở `1f5b3cd`). Package hiện là io.github.pyralis.persistence/progression/world.

Menu New/Continue gọi CampaignSession/SaveRepository thật. New giữ profile truyện, cấp vũ khí/giáp Đồng, 2 bình mỗi loại; stock gồm 3 vũ khí đúng class +3 giáp +2 loại bình. Skin/UI không giữ ví hoặc session khác. Build/test và desktop smoke dùng save riêng đã qua luồng này.

## Cần D review/accept

- [ ] Xác nhận chuyển namespace và Bronze starter/stock8. Bonus giáp Đồng +3/+2 vẫn là số thử theo item-balance.
- [ ] Chốt snapshot campaign/chapter/room, checkpoint/stock/profile, kết quả load/save và command New/Continue/Retry/transition. Cổng cần giữ sourceChapterId/nextRoomId/destinationChapterId.
- [ ] Xác nhận ownership death event: dedupe roomInstanceId/entityId; sau toàn bộ combat tick kiểm tra player sống rồi mới thưởng; player/boss chết cùng tick ưu tiên thua.
- [ ] Chốt DTO Soul/ranks để E thay bảng nâng read-only; phân biệt interface E1 với triển khai giao dịch/schema E3 dưới đây.

## Việc E3 cần theo SPEC mới

- Profile giữ ví Soul đã lưu dùng chung +4 bậc nâng riêng/class (HP/power/mana/skillDamage, tối đa3); session giữ Soul kiếm trong chapter chưa bank.
- Mob/boss chỉ thưởng vàng và Soul, clear thêm vàng; bỏ đồ/bình miễn phí. Code reward và schema1 hiện còn cũ, chưa coi là đã hỗ trợ luật mới.
- Bank Soul cùng checkpoint chapter kế/thắng cuối trong một lần lưu. Story save không bank; retry/về menu bỏ phần Soul tạm.
- Mua nâng chỉ menu chính: lưu phí+rank nguyên tử; không để retry hoàn phí hay profile/checkpoint cũ ghi đè nâng mới. Schema2 cần migration schema/ID cũ và giữ đầy đủ profile khi save story.

Nghiệm thu: roundtrip New/Continue giữ class/đồ/bình/truyện; checkpoint độc lập; save lỗi không báo thành công. E3 thêm ca profile20→mua10→kiếm5→chết: còn10, rank vẫn giữ.

Tạo nhánh sửa từ `codex/integration-abcd` và PR trở lại nhánh này. Request này không tự merge hay đóng PR #1 của D. Đối chiếu `docs/SPEC_PYRALIS.md` và `docs/integration-decisions.md`.
