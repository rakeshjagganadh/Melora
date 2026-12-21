# MELORA 2.5.5

## Cải thiện
- Quảng cáo khởi động Wrapped và hóa đơn nghe nhạc nay hiển thị thương hiệu MELORA thay vì hình ảnh từ dự án gốc. ([#12](https://github.com/rakeshjagganadh/Melora/pull/12))
- Một hộp thoại tri ân ngắn nay thỉnh thoảng xuất hiện — mỗi 25 lần mở ứng dụng một lần — cảm ơn những người sáng tạo SimpMusic đầu tiên và mọi người dùng MELORA. ([#11](https://github.com/rakeshjagganadh/Melora/pull/11))

## Sửa lỗi
- Việc phát nhạc không còn thất bại khi YouTube từ chối yêu cầu phát (ví dụ phiên đăng nhập hết hạn hoặc visitor id không còn được tin cậy): ứng dụng sẽ thử lại ẩn danh và chuyển sang dùng các luồng được phân giải độc lập. ([#12](https://github.com/rakeshjagganadh/Melora/pull/12)) ([#4](https://github.com/rakeshjagganadh/Melora-Core/pull/4))
- Thông báo lỗi phát nhạc nay phân biệt được lỗi kết nối với bài hát không khả dụng hoặc bị hạn chế, thay vì quy mọi lỗi cho kết nối. ([#12](https://github.com/rakeshjagganadh/Melora/pull/12)) ([#4](https://github.com/rakeshjagganadh/Melora-Core/pull/4))
