# Bàn giao Phần D — Phase 1 (D1.1 & D1.2 / RULE-01)

Ngày: 19/11/2026  
Phạm vi: Rà quyền mua nâng cấp (`D1.1`), giao dịch lưu nguyên vẹn và rollback (`D1.2`) theo `PHAN_CONG_PYRALIS_CAI_TIEN_ABCDE.md`.

## 1. Kết quả rà soát mã nguồn hiện tại (`io.github.pyralis`)

1. **`economy/UpgradeService.java` (D1.1 — Đã đạt chuẩn, không viết lại thừa):**
   - Hàm `purchase(String characterId, EconomyCatalog.Track track, int expectedRank)` kiểm tra `menuAllowed.getAsBoolean()` ngay đầu giao dịch.
   - Khi gọi ngoài ngữ cảnh cho phép, dịch vụ từ chối với mã `MENU_ONLY` (`"Chỉ nâng cấp tại menu chính ngoài trận."`), giữ nguyên ví `soulBalance` và `upgrades`.
   - Trong `presentation/ClassStatsScreen.java`, điều kiện `menuAllowed` gắn với màn hình hiện tại (`game.getScreen() == ClassStatsScreen.this`); `PyralisGame` chỉ mở `ClassStatsScreen` từ `MainMenuScreen`, không có đường dẫn mở từ `GameScreen`, Pause, Shop, Portal hay Story.
2. **Lưu nguyên vẹn & rollback (D1.2 — Đã đạt chuẩn):**
   - `UpgradeService.purchase` tạo bản sao độc lập `profile.deepCopy()` và `checkpoint.deepCopy()`, kiểm tra `STALE` / `MAX_RANK` / `NOT_ENOUGH_SOULS`, rồi ghi đồng thời ví Soul, rank mới và `checkpoint.startVitals` (qua `MetaStats.fullVitals`) bằng `SaveRepository.saveCheckpoint(...)` theo cơ chế ghi file tạm `save.json.tmp` → xác thực → sao lưu `.bak` → thay nguyên tử `save.json`.
   - Khi ghi file thất bại, `save.json` không bị sửa và không trừ nửa giao dịch.
   - Khi người chơi bấm **Tiếp tục (Continue)**, dữ liệu tải từ `SaveRepository.load()` giữ nguyên `soulBalance` đã trừ và rank mới, không hoàn lại Soul đã tiêu.

## 2. Bằng chứng kiểm thử bổ sung

- Đã bổ sung file kiểm thử tự động: `core/src/test/java/io/github/pyralis/economy/UpgradePhase1RuleTest.java` gồm 3 ca:
  1. `d1_1_rejectsUpgradeOutsideMainMenuWithoutMutatingWalletOrRank`
  2. `d1_2_savesWalletAndRankAtomicallyAndRollsBackOnWriteFailure`
  3. `d1_2_continueDoesNotRefundSpentSoulsAndKeepsUpgradedRank`
- Lệnh chạy xác nhận trên Windows:
  ```cmd
  .\gradlew.bat :core:test --tests io.github.pyralis.economy.UpgradePhase1RuleTest
  ```

## 3. Lưu ý phối hợp

- **Với E (`E1.2`):** Khi `UpgradeService.purchase` trả `success() == false`, UI hiển thị trực tiếp `result.messageVi()` và không tự sửa `soulBalance` hay `rank` cục bộ.
- **Chưa triển khai Phase 4 (`D4.1`–`D4.3`):** Giữ đúng thứ tự phase; chỉ tách nhánh Phase 4 sau khi nhóm đóng cửa kiểm tra Phase 1–3 và duyệt quy tắc migration `seen` theo class cùng bảng mob mới từ `C4.1`.
