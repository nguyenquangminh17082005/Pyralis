# Bộ hiệu ứng âm thanh retro — bàn giao E

Bản 1, 12/11/2026. 20 tiếng tổng hợp bằng sóng sine/triangle/square giới hạn hài, noise lọc và chuỗi nốt ngắn. Phong cách retro fantasy, âm lượng và độ dài phân biệt chém thường/skill, phép thường/skill, người chơi bị thương/quái chết. Không có lời thoại, nhạc nền hoặc mẫu thu từ nguồn bên ngoài.

## Runtime và bản nghe thử

- Runtime: `assets/audio/sfx/*.wav`, 20 file, tổng 499.876 byte (khoảng 488 KiB).
- PCM WAV mono, 22.050 Hz, signed 16 bit little endian. Mỗi file 0,055–1,60 giây, không loop.
- `assets/data/audio.json`: ID, file, nhóm, gain, khoảng cách tối thiểu và số voice đồng thời đề xuất.
- `art/previews/sfx-reel.wav`: 24,31 giây, phát lần lượt 20 tiếng, mỗi tiếng cách 0,65 giây; có gain riêng từng cue, chưa nhân master/SFX bus.
- `art/previews/sfx-reel-order.md`: thứ tự/timestamp. `sfx-validation.csv`: thời lượng, peak, RMS, số byte.
- `tools/preview-title-audio.ps1`: mở bảng 20 nút; bấm để nghe riêng, tiếng mới dừng tiếng cũ; Esc dừng. Mỗi lần mở không tự phát âm thanh. Demo dùng master 0,8 × SFX 0,8 × gain cue.

## Sự kiện phát tiếng

| ID | Âm thanh | Phát khi |
|---|---|---|
| `sword-swing` | Gió kiếm ngắn | Đòn thường đấu sĩ đã được chấp nhận, vào wind-up một lần |
| `ash-cleave` | Vệt chém trầm, tro vỡ | Trảm Tro thực sự thi triển |
| `mage-bolt` | Tiếng phép cao rơi xuống | Spawn đạn thường pháp sư |
| `primordial-flame` | Tích lửa ngắn rồi phóng | Spawn Mũi Lửa Khởi Nguyên |
| `hit` | Va chạm gọn | Hit hợp lệ gây damage; throttle để không ồn khi nhiều target |
| `player-hurt` | Tông thấp gãy | Người chơi thực nhận sát thương, thay cue hit cho cùng sự kiện |
| `enemy-death` | Tan/vỡ, hạ cao độ | Mob chuyển ALIVE → DEAD một lần |
| `boss-death` | Rền thấp, tan dài | Boss chuyển sang DEAD một lần, thay enemy-death |
| `dash` | Gió lướt | Lướt được chấp nhận, không phát khi thiếu stamina/cooldown |
| `potion-hp` | Uống, ba nốt ấm | Dùng thành công bình HP |
| `potion-mp` | Lấp lánh cao hơn | Dùng thành công bình MP |
| `shop-buy` | Tiếng xu xác nhận | ShopService quyết toán mua thành công |
| `ui-hover` | Tick nhẹ | Pointer đi vào một nút khả dụng, không phát mỗi frame |
| `ui-click` | Chọn nút | Nút khả dụng được kích hoạt; tránh phát chồng shop-buy cho cùng giao dịch |
| `ui-denied` | Hai nốt trầm | Thao tác bị từ chối có chủ ý; debounce khi giữ phím |
| `portal-open` | Chuỗi nốt đi lên, nền phép | Portal thực sự được spawn/kích hoạt một lần |
| `defeat` | Chuỗi nốt hạ | Vào màn thua một lần |
| `victory` | Chuỗi nốt sáng và hợp âm | Thắng chiến dịch một lần |
| `enemy-shot` | Bật dây và tiếng lao ngắn | Cung Thủ Tàn spawn mũi tên |
| `boss-warning` | Báo hiệu thấp | Boss bắt đầu telegraph; không phát lại theo pose/frame |

E5 đã nối AudioService/RoomAudioBridge/UI/transactions; xem [e5-audio.md](e5-audio.md). Attack/cast/dash/enemy-shot/boss-warning chờ B/C gọi typed CombatAudioEvent sau action thật; không phát theo pose/click preview. Phần mô tả asset ban đầu không thay cho kết quả nghe/mix thực tế.

## Tải và phối âm trong libGDX

Dùng `Sound` cho các file ngắn, tải một lần khi vào game qua AssetManager hoặc audio service của nhóm; không tạo `Sound` mới mỗi lần đánh.

```java
Sound slash = Gdx.audio.newSound(Gdx.files.internal("audio/sfx/ash-cleave.wav"));
// Khi skill đã thi triển:
long voice = slash.play(masterVolume * sfxVolume * 0.65f);
// Dispose theo chủ sở hữu asset khi kết thúc ứng dụng.
```

`audio.json` cung cấp số để AudioService áp dụng; nạp JSON không tự thực thi voice limit/throttle. Chặn tổng khoảng 8 voice combat cùng lúc, ưu tiên player-hurt/boss-warning, giảm hoặc bỏ hit khi dày. `maxVoices` là theo từng cue; `minIntervalMs` tính bằng đồng hồ phù hợp sự kiện. Không đổi gameplay/cooldown để khớp chiều dài file.

SFX vẫn phát trong shop/menu, vì vậy không dùng timer combat đang dừng để throttle UI. Khi pause/mất focus dừng voice combat đang phát; khi quay lại không phát lại sự kiện cũ hay chạy bù. Không dừng âm lượng SFX bus chỉ vì combat pause vì UI/shop vẫn cần tiếng. Settings lưu master/SFX volume, khoảng 0–1; tắt âm thì không phát. Nhạc nền sẽ dùng luồng Music riêng khi triển khai sau.

Peak mỗi file được giữ khoảng 0,68 (chừa headroom), đầu/cuối fade về zero để tránh click. Đã kiểm tra format, độ dài, không im lặng, không clipping riêng từng file; phát nhiều file cùng lúc vẫn cần chỉnh mix trong game. Capture tự động kiểm tra dữ liệu WAV và font, không mở thiết bị âm thanh. Bảng nghe tương tác tải WAV qua libGDX khi chạy thông thường; nhóm cần nghe lại trên loa/tai nghe mục tiêu.

## Nguồn và tái tạo

`tools/RetroSynth.java`: tổng hợp và xuất WAV bằng Java Sound có sẵn trong JDK. `SfxCatalog.java`: thiết kế timbre, độ dài và mix của 20 cue. `BuildSfx.java`: tạo file, manifest và reel. Không có phụ thuộc thư viện âm thanh mới, API, sample bên ngoài hoặc key dịch vụ. Đây là tiếng tổng hợp retro, không phải hiệu ứng thu âm hiện thực hay đầu ra model tạo âm thanh.

Chạy `tools/build-title-audio.ps1`; cùng input/mã nguồn cho output xác định. Nghe, chỉnh thông số cue ở `SfxCatalog.java`, tạo lại rồi cập nhật manifest đồng bộ. `RetroSynth` giữ peak, không dùng limiter runtime; các số gain trong JSON là điểm khởi đầu để playtest.

E5 bổ sung một track gốc Embers Loop ở assets/audio/music, không thay20cue SFX. Settings tổng/SFX/nhạc đã có ở menu/pause và lưu riêng save chiến dịch. Real-audio smoke qua; nhóm vẫn cần nghe trên thiết bị mục tiêu.
