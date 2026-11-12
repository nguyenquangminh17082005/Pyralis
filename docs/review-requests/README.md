# E1 — theo dõi yêu cầu B/C/D

Nhánh review: `codex/integration-abcd`, đã push. [PR tích hợp #8](https://github.com/nguyenquangminh17082005/Pyralis/pull/8) đang mở vào `main`, chờ review cả ba người B/C/D. Chưa merge main.

| Phần | Người nhận | Request đã gán | Nội dung local |
|---|---|---|---|
| B | `huyducnguyen216-sudo` (người dùng xác nhận) | [#2](https://github.com/nguyenquangminh17082005/Pyralis/issues/2) | [Combat API/model](part-b.md) |
| C | `trungkiennau-cell` (author commit C) | [#3](https://github.com/nguyenquangminh17082005/Pyralis/issues/3) | [AI/model/collision bridge](part-c.md) |
| D | `StupidCheeseCat-top` (author commit D) | [#4](https://github.com/nguyenquangminh17082005/Pyralis/issues/4) | [Campaign/save/profile contract](part-d.md) |

GitHub đã xác nhận assignee của từng issue và cả ba requested reviewers trên PR #8. E1 chưa đóng tới khi các API cần thiết được xác nhận và nối thật. Ba issue #5/#6/#7 do lỗi retry đã được đóng là bản trùng; giữ thảo luận tại #2/#3/#4. PR #1 của D giữ nguyên trạng thái.

## E2 — cập nhật ngày 12/11/2026

[PR E2 #9](https://github.com/nguyenquangminh17082005/Pyralis/pull/9) từ `codex/part-e2-presentation` vào `codex/integration-abcd` đang mở, chưa merge. Cả ba B/C/D đã được yêu cầu review. E2 không thay đổi `main` hoặc các nhánh riêng B/C/D.

| Phần | Cập nhật đã gửi | Cần review |
|---|---|---|
| B | [Request #2](https://github.com/nguyenquangminh17082005/Pyralis/issues/2#issuecomment-6825187790) | Typed skill preview, hitbox, attack/cooldown API |
| C | [Request #3](https://github.com/nguyenquangminh17082005/Pyralis/issues/3#issuecomment-6825188271) | TMX/layout/spawn, sprite scale, controller/damage bridge |
| D | [Request #4](https://github.com/nguyenquangminh17082005/Pyralis/issues/4#issuecomment-6825188803) | RoomPlaySession/portal/Retry, death priority, reward/profile/shop |

Chi tiết phạm vi đã chạy thật và phần còn chờ tại [e2-presentation.md](../e2-presentation.md). Gửi review chưa có nghĩa API đã được chấp thuận; E1/E2 vẫn mở.

## E3 — cập nhật ngày 12/11/2026

[PR E3 #10](https://github.com/nguyenquangminh17082005/Pyralis/pull/10) từ `codex/part-e3-economy` vào `codex/part-e2-presentation` đang mở, chưa merge. Đây là PR nối tiếp E2 #9, tránh gộp lặp diff E2. Đã yêu cầu cả B/C/D review.

| Phần | Cập nhật đã gửi | Nội dung cần review |
|---|---|---|
| B | [Request #2](https://github.com/nguyenquangminh17082005/Pyralis/issues/2#issuecomment-6825750694) | MetaStats/Equipment/skill coefficient; nối damage thật |
| C | [Request #3](https://github.com/nguyenquangminh17082005/Pyralis/issues/3#issuecomment-6825751468) | Playtest boss1/thu nhập/gear/meta khi AI/combat hoàn chỉnh |
| D | [Request #4](https://github.com/nguyenquangminh17082005/Pyralis/issues/4#issuecomment-6825752343) | Schema2/migration, death RewardEvent, source shop, nâng/bank/checkpoint atomic |

47 test và native UI/save smoke đã qua; phạm vi fixture, quy tắc migration và E3.8 còn mở ghi tại [e3-economy.md](../e3-economy.md). Request chưa được coi là accept; giữ nguyên các issue và PR nguồn B/C/D.

## E4 — cập nhật ngày 12/11/2026

[PR E4 #11](https://github.com/nguyenquangminh17082005/Pyralis/pull/11) từ `codex/part-e4-story` vào `codex/part-e3-economy` đang mở, chưa merge. Đây là PR nối tiếp E3 #10; cả B/C/D đã được yêu cầu review.

| Phần | Cập nhật đã gửi | Cần review |
|---|---|---|
| B | [Request #2](https://github.com/nguyenquangminh17082005/Pyralis/issues/2#issuecomment-6826118574) | Gameplay/input/aim block khi đọc/bỏ qua; nối combat thật |
| C | [Request #3](https://github.com/nguyenquangminh17082005/Pyralis/issues/3#issuecomment-6826119402) | Boss/story ID mapping và death/state lifecycle |
| D | [Request #4](https://github.com/nguyenquangminh17082005/Pyralis/issues/4#issuecomment-6826120328) | Unlock-save gate, stale checkpoint guard, source shop/final bank và read-only replay |

57 test và native reader/journal/IO retry đã qua; xem [e4-story.md](../e4-story.md) và [lời văn](../story-content.md). Không coi fixture damage/traversal là nghiệm thu combat thật hoặc owner đã accept. Các request và PR nguồn vẫn giữ nguyên.

## E5 — cập nhật ngày12/11/2026

[PR E5 #12](https://github.com/nguyenquangminh17082005/Pyralis/pull/12) từ `codex/part-e5-audio` vào `codex/part-e4-story` đang mở, chưa merge. Cả B/C/D đã được yêu cầu review; không thay các nhánh riêng của họ.

| Phần | Cập nhật đã gửi | Cần review |
|---|---|---|
| B | [Request #2](https://github.com/nguyenquangminh17082005/Pyralis/issues/2#issuecomment-6829100434) | PotionService/Vitals và accepted-action Consumer audio; không gửi từ click/pose |
| C | [Request #3](https://github.com/nguyenquangminh17082005/Pyralis/issues/3#issuecomment-6829101447) | Enemy-shot/boss-warning callback, không lặp death; nghe mix trong combat thật |
| D | [Request #4](https://github.com/nguyenquangminh17082005/Pyralis/issues/4#issuecomment-6829102487) | Portal/reward/outcome ownership; settings/review profile độc lập save |

69 test, real-audio native từ ZIP và E4 regression qua; chi tiết tại [e5-audio.md](../e5-audio.md). E5 còn mở cho combat/AI thật, nghe loa/tai nghe và máy thứ hai; gửi request không đồng nghĩa owner đã accept.
