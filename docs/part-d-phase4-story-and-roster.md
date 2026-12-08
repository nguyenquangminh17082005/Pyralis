# Bàn giao Phần D — Phase 4 (D4.1, D4.2, D4.3)

Nền tích hợp: `codex/bcd-local-playtest` (`io.github.pyralis`).  
Phạm vi: Lưu truyện đã xem theo từng class kèm migration (`D4.1`), giao dịch kết thúc/tự bỏ qua truyện (`D4.2`), mở rộng đếm phòng/thu nhập theo số mob mới (`D4.3`).

## 1. Đặc tả Schema v3 & Quy tắc Migration (`D4.1`)

- Nâng `SaveDtos.CURRENT_SCHEMA_VERSION` từ `2` lên `3`.
- Giữ nguyên `profile.unlockedStoryIds` cho **Nhật ký (Journal) dùng chung** giữa hai class.
- Bổ sung `profile.seenStoriesByClass` chứa hai tập riêng `fighter` và `mage`:
  ```json
  "seenStoriesByClass": {
    "fighter": ["memory_01"],
    "mage": []
  }
  ```
- **Quy tắc migration save cũ (schema 1 / schema 2 → 3):**
  - Giữ nguyên `soulBalance`, `upgrades`, `unlockedStoryIds`, `completedGame` và `checkpoint`.
  - Khởi tạo `seenStoriesByClass.fighter = []` và `seenStoriesByClass.mage = []` vì save cũ không lưu class nào đã đọc.
  - Khi lưu bản v3 mới, `SaveRepository` vẫn sao lưu file chính hợp lệ cũ sang `save.json.bak` rồi thay nguyên tử từ `save.json.tmp`.
  - *Lưu ý cho các test cũ:* nếu test kiểm tra phiên bản tương lai từng hardcode `schemaVersion: 3`, cần đổi sang `SaveDtos.CURRENT_SCHEMA_VERSION + 1` (hoặc `99`).

## 2. Hợp đồng bàn giao cho E4.1 & Giao dịch kết thúc truyện (`D4.2`)

- `BossStoryService.shouldShowReader()`: trả `true` nếu class hiện tại chưa xem ký ức boss này; trả `false` nếu cùng class đã xem trước đó.
- `BossStoryService.finish()`: đánh dấu `seen` cho class hiện tại, lưu qua `CampaignTransactions.saveStorySeen(...)` (Boss 1/2) hoặc `finishVictory(...)` (Boss 3).
  - Không bank Mảnh Hồn tạm khi lưu `seen` ở Boss 1/2; giữ nguyên luồng source shop của chapter nguồn.
  - Nếu ghi file lỗi, trả `SaveResult.success() == false` và giữ nguyên `RoomState.STORY` để E hiển thị nút thử lại.
  - Chống stale profile: luôn đọc và hợp nhất `soulBalance`/`upgrades` mới nhất trên đĩa trước khi ghi.
- `BossStoryService.autoSkipIfAlreadySeen()`: tiện ích cho E4.1 khi nhóm bật tự bỏ qua truyện đã xem của cùng class — vẫn đi qua `prepare()` + `finish()` để mở `PORTAL_READY` (source shop) hoặc `VICTORY` (bank Soul).

## 3. RoomCatalog & Bảng thu nhập thực tế theo số mob mới (`D4.3`)

- `RoomDefinition.validate()` mở giới hạn phòng thường sang `6..9` quái (phòng boss giữ đúng 1 boss).
- Để không làm vỡ các map `.tmx` hiện chỉ có 7 điểm `enemy-01..07` trước khi A4.1/C4.1 ghép xong:
  - `RoomCatalog.room(roomId)` tiếp tục lấy danh sách quái từ `EntityFactory.getStandardRoomComposition(chapter, roomIndex)` (tự động hỗ trợ 7–9 quái ngay khi C4.1 cập nhật `EntityFactory` và A4.1 bổ sung marker `enemy-08`, `enemy-09`).
  - `RoomCatalog.roomWithPhase4Roster(roomId)` và `RoomCatalog.expectedChapterIncome(chapter, true)` cung cấp sẵn cấu hình Phase 4 để kiểm tra và chuyển đổi ngay:

| Chapter | Số quái phòng thường (R1 / R2 / R3) | Tổng mob thường + Boss | Vàng trước chi tiêu | Mảnh Hồn |
|---|---|---:|---:|---:|
| Chapter 1 | 7 / 7 / 8 | 22 + 1 | **286** | **32** |
| Chapter 2 | 7 / 8 / 8 | 23 + 1 | **294** | **33** |
| Chapter 3 | 8 / 8 / 9 | 25 + 1 | **310** | **35** |

*(Thay thế bảng thu nhập cũ 270 vàng / 30 Mảnh Hồn khi bật cấu hình tăng quái Phase 4.)*

## 4. Lệnh kiểm tra

```cmd
.\gradlew.bat :core:test --tests io.github.pyralis.progression.PartDPhase4Test
```
