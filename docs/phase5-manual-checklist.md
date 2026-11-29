# Chơi thử Phase 5 — việc người dùng/nhóm cần làm

Bản ZIP có thể chơi ngoài IDE. Kết quả tự động đã có, nhưng các mục dưới đây chưa được đánh dấu đạt bởi người chơi.

## Mở game

1. Giải nén toàn bộ `pyralis-0.1.0.zip`, giữ `bin`, `lib`, `assets` cạnh nhau.
2. Máy cần Java 21 trở lên. Mở `bin/pyralis-review.bat`; không cần clone repo, IDE hoặc Gradle.
3. Chọn Chơi mới → Đấu sĩ/Pháp sư. Save thử nằm trong `%LOCALAPPDATA%/Pyralis-Review`, tách khỏi save chơi thường. Chơi mới thay checkpoint của hồ sơ thử hiện tại; hoàn thành lượt đang chơi trước khi đổi class.
4. Nếu thiếu Java, cửa sổ báo `JAVA_HOME` hoặc không tìm thấy `java`: cài Java 21+ rồi mở lại. Nếu gặp lỗi khác, giữ nội dung thông báo để gửi nhóm.

## Lượt kiểm tra trên máy hiện tại

- [ ] Đấu sĩ: hoàn thành 3 chapter; click từng đòn, Trảm Tro, lướt và dùng bình. Ghi phòng nào quá dễ/khó hoặc phải chờ quá lâu.
- [ ] Pháp sư: hoàn thành 3 chapter; kiểm tra đạn thường/skill theo hướng ngắm, tường chặn, camera đi theo và không lệch click.
- [ ] Sau clear R2: thấy shop với đủ 8 món hợp class trên một màn hình. Mua kiếm/trượng và giáp theo bậc; bình không vượt cap, thiếu vàng báo đúng. Đồng là mặc định, không bán.
- [ ] Sau boss: xem/bỏ qua truyện; nếu vào shop thì mua trước khi sang chapter mới. Mảnh Hồn tạm được bank khi sang chapter/thắng cuối.
- [ ] Cố ý chết một lần: gameplay dừng, cảnh xám trong khoảng 0,4 giây, bảng Thất bại giữ màu. Retry trở lại đầu chapter, không còn đạn/đòn/âm thanh cũ, đúng đồ và ví checkpoint.
- [ ] Về menu/Continue giữa chapter: phần chưa checkpoint mất đúng luật. Bảng chỉ số/nâng cấp chỉ mua bằng Mảnh Hồn đã lưu, nâng riêng class, tối đa 3 bậc/mục; Nhật ký đọc lại không cộng thưởng.
- [ ] Resize cửa sổ; click thanh tài nguyên/nút/viền đen; ngắm rồi hủy; Alt+Tab rồi trở lại. Không đánh xuyên UI, không tự tiếp tục sau mất focus.
- [ ] Nghe cả loa/tai nghe nếu có: chém thường khác skill, đạn thường khác skill; nhận ra báo đòn boss/bị thương. Nhạc không che âm báo, không chói khi nhiều địch; pause/mute/focus không để tiếng cũ phát bù.
- [ ] Chơi liên tục 15–20 phút, đổi phòng/Retry nhiều lần: không giật kéo dài, treo hoặc lỗi tăng dần. Đóng/mở lại giữ checkpoint và âm lượng.

## Máy thứ hai

- [ ] Một thành viên giải nén cùng ZIP và chạy ngoài IDE, không dùng thư mục asset từ repo. Ghi Windows, phiên bản Java, CPU/GPU và lỗi nếu có. Máy thứ hai hiện chưa kiểm tra.

## Mẫu phản hồi

```text
Máy / Windows / Java:
Class / chapter / phòng:
Tôi làm gì:
Kết quả thực tế:
Kết quả mong đợi:
Mức độ: không chơi tiếp được / sai luật / hình-tiếng / cảm giác chơi
Độ khó: dễ / vừa / khó; lý do:
Âm thanh: nhỏ / vừa / chói; tiếng nào:
```

Không cần tự sửa code để kiểm tra. Gửi phản hồi trong chat; cân bằng/giá chỉ thay sau khi có dữ liệu chơi cụ thể. B/C/D vẫn cần review phần thuộc trách nhiệm của họ trước khi merge; commit local không phải yêu cầu review đã được gửi.
