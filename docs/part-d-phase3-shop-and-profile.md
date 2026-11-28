# Bàn giao Phần D — Phase 2 (D2.1) & Phase 3 (D3.1, D3.2)

Phạm vi: Kiểm tra hồi quy phiên phòng boss (`D2.1`), bảng lợi ích shop theo thu nhập hiện tại (`D3.1`) và quy trình tạo hồ sơ thử nghiệm rank 0 vs đã nâng (`D3.2`). Không thay đổi giá, chỉ số hoặc thưởng gốc trước khi có kết quả chơi thử của nhóm.

## 1. Xác nhận hồi quy Phase 2 (`D2.1`)

- `RoomSession.finishCombatTick` kiểm tra `!playerAlive` trước khi xét thưởng hay hoàn tất phòng: người chơi và boss cùng chết trong một tick luôn trả `PLAYER_FAILED`, không thưởng vàng/Soul, không mở truyện và không tạo cổng.
- `RoomSession.dispose()` chuyển trạng thái về `DISPOSED` và xóa hàng đợi sự kiện thưởng; không phát kill hoặc thưởng muộn khi Retry/đổi phòng lúc boss đang báo đòn hoặc lao.
- Bằng chứng tự động: `PartDPhase2And3Test.d2_1_bossSimultaneousDeathPrefersDefeatAndDisposeEmitsNoRewards`.

## 2. Bảng lợi ích Shop & Mốc thu nhập hiện tại (`D3.1`)

Quy tắc giữ nguyên: 8 món hợp class trong shop (3 vũ khí Bạc/Vàng/Kim cương + 3 giáp Bạc/Vàng/Kim cương + Bình HP 35g + Bình MP 30g), không bán đồ Đồng khởi đầu, tự trang bị khi mua, từ chối mua bậc bằng/thấp hơn, giới hạn tối đa 3 bình mỗi loại.

### Thu nhập tích lũy trước chi tiêu (mỗi chapter: 20 mob × 8g + 3 phòng × 10g + 1 boss × 80g = 270g và 30 Soul)

| Mốc chiến dịch | Vàng tích lũy (chưa tiêu) | Mảnh Hồn tích lũy |
|---|---:|---:|
| Sau C1_R2 (mở shop đầu tiên) | 124 | 13 (tạm) |
| Sau C1_R3 | 190 | 20 (tạm) |
| Sau C1_BOSS (shop cuối C1) | 270 | 30 (bank khi sang C2) |
| Sau C2_R2 | 394 | 30 đã lưu + 13 tạm |
| Sau C2_BOSS (shop cuối C2) | 540 | 60 (bank khi sang C3) |
| Sau C3_BOSS (thắng cuối) | 810 | 90 (bank khi thắng) |

### Lợi ích từng bậc trang bị so với bậc Đồng

| Món đồ | Bậc | Giá | Chênh lệch so với Đồng | Hiệu quả thực tế (base gốc 18/14 -> base thử B3.3 16/12) | Mốc mua sớm nhất |
|---|---|---:|---|---|---|
| Kiếm Bạc / Trượng Bạc | 2 | 180 | +6 công | Đấu sĩ: +33,3% (+37,5% ở B3.3) / Pháp sư: +42,9% (+50,0% ở B3.3) | C1_R3 (190g) |
| Kiếm Vàng / Trượng Vàng | 3 | 340 | +12 công | Đấu sĩ: +66,7% (+75,0% ở B3.3) / Pháp sư: +85,7% (+100,0% ở B3.3) | C2_R2 (394g) |
| Kiếm Kim cương / Trượng Kim cương | 4 | 520 | +18 công | Đấu sĩ: +100% (+112,5% ở B3.3) / Pháp sư: +128,6% (+150,0% ở B3.3) | C2_BOSS (540g) |
| Giáp Bạc | 2 | 120 | +4 giáp, +2 kháng phép | Giảm sát thương vật lý: Đấu sĩ 15,3% → 18,0%, Pháp sư 7,4% → 10,7% | C1_R2 (124g) |
| Giáp Vàng | 3 | 260 | +9 giáp, +5 kháng phép | Giảm sát thương vật lý: Đấu sĩ 15,3% → 21,3%, Pháp sư 7,4% → 14,5% | C1_BOSS (270g) |
| Giáp Kim cương | 4 | 420 | +15 giáp, +8 kháng phép | Giảm sát thương vật lý: Đấu sĩ 15,3% → 24,8%, Pháp sư 7,4% → 18,7% | C2_R3 (460g) |

*Ghi chú cân bằng cho B/C/A ở Phase 3:* Nếu B3.3 hạ công gốc xuống 16/12, mức tăng tương đối của vũ khí Bạc/Vàng/Kim cương mạnh lên rõ rệt (+37,5% tới +150%), trong khi Giáp Bạc là món duy nhất mua được ngay lần mở shop đầu tiên tại C1_R2 (120g ≤ 124g).

## 3. So sánh Rank 0 vs Đã nâng & Cách tạo hồ sơ thử riêng (`D3.2`)

- **Bảng nâng cấp (tối đa rank 3/nhánh, tổng 300 Soul để max 1 class; ví Soul dùng chung, rank tách riêng `fighter` và `mage`):**
  - `HP`: +5 HP/rank (max +15 HP, giá 10 / 20 / 30 Soul).
  - `POWER`: +1 công/rank (max +3 công, giá 10 / 20 / 30 Soul).
  - `MANA`: +5 mana/rank (max +15 mana, giá 10 / 20 / 30 Soul).
  - `SKILL_DAMAGE`: +0,1 hệ số skill/rank (max +0,3, giá 20 / 40 / 60 Soul).
- **Cách chuẩn bị hồ sơ thử độc lập (không chạm `%LOCALAPPDATA%\Pyralis`):**
  1. Trong code/test: dùng `ProfileSandboxFactory.createRankZeroSandbox(dir, souls)` và `ProfileSandboxFactory.createUpgradedSandbox(dir, souls, classId, hp, power, mana, skill)` — lớp này tự chặn nếu truyền trùng thư mục save mặc định.
  2. Khi chạy chơi thử bản đóng gói trên Windows, chỉ định biến `-Dpyralis.saveDir` sang thư mục riêng cho từng hồ sơ:
     ```cmd
     set JAVA_OPTS=-Dpyralis.saveDir=%LOCALAPPDATA%\Pyralis-P3-Rank0
     bin\pyralis.bat
     ```
     hoặc cho hồ sơ đã nâng:
     ```cmd
     set JAVA_OPTS=-Dpyralis.saveDir=%LOCALAPPDATA%\Pyralis-P3-Upgraded
     bin\pyralis.bat
     ```
