# Meeting Management - Nhóm 1 (Backend)

API quản lý lịch họp, viết bằng Java Spring Boot, trả dữ liệu JSON. Giao diện React nằm ở repo `Meeting-Management_Nhom1-Frontend`.

## Công cụ cần cài

- JDK 21
- Git
- VS Code (kèm Extension Pack for Java) hoặc IntelliJ IDEA

Không cần cài Maven, dự án có sẵn Maven Wrapper.

## Cài đặt

```bash
git clone https://github.com/chanie-t/Meeting-Management_Nhom1-Backend.git
cd Meeting-Management_Nhom1-Backend
```

Sao chép `.env.example` thành `.env` và điền giá trị Technical Leader đã gửi. Không đưa file `.env` lên GitHub.

## Tạo cơ sở dữ liệu

Cần MySQL 8.0.16 trở lên. Mở từng file dưới đây bằng MySQL Workbench và chạy cả file, đúng thứ tự, trước khi chạy backend lần đầu:

| Thứ tự | File | Dùng để |
|---|---|---|
| 1 | `database/create_database.sql` | Tạo CSDL `quan_ly_lich_hop` và các bảng. **Xóa toàn bộ dữ liệu cũ** nếu đã có |
| 2 | `database/du_lieu_mau/insert_danh_muc.sql` | Vai trò, phòng ban, người dùng, phòng họp, thiết bị |
| 3 | `database/du_lieu_mau/insert_nghiep_vu.sql` | Cuộc họp, người tham dự, đặt phòng, thông báo |
| 4 | Ba file trong `database/thu_tuc/` | Stored Procedure xem phòng trống, đặt phòng, đặt thiết bị. Chạy lại nhiều lần được |

- File 2 và 3 chỉ chạy một lần. Muốn nạp lại thì chạy lại từ file 1.
- Đăng nhập và quản lý người dùng chỉ cần file 1 và 2.
- Mật khẩu tài khoản mẫu: hỏi nhóm trưởng.

## Cách chạy

Windows:

```bash
.\mvnw.cmd spring-boot:run
```

macOS hoặc Linux:

```bash
sh mvnw spring-boot:run
```

Mở http://localhost:8080/api/kiem-tra, thấy `{"trangThai":"OK"}` là backend đã chạy. Nhấn `Ctrl + C` để dừng.

## Cấu trúc thư mục

```
database/          File SQL
src/main/java/com/nhom1/meeting/
├── config/        Bảo mật, cấu hình chung
├── controller/    Nhận yêu cầu, trả JSON
├── service/       Xử lý nghiệp vụ
├── repository/    Truy cập database
├── model/         Entity: các bảng CSDL
├── dto/           Dữ liệu gửi và nhận qua API
└── exception/     Báo lỗi chung
```

## Quy ước làm việc

Không push thẳng lên `main` và `develop`. Mọi thay đổi đi qua Pull Request.

| Nhánh | Tách từ | Merge vào | Tên mẫu |
|---|---|---|---|
| main | – | – | `main` |
| develop | main | main | `develop` |
| Chức năng mới | develop | develop | `feature/12-dang-nhap` |
| Sửa lỗi thường | develop | develop | `bugfix/20-loi-tinh-tong` |
| Sửa lỗi gấp | main | main, rồi đồng bộ về develop | `hotfix/31-khong-dang-nhap-duoc` |

Tên nhánh viết thường, không dấu, nối bằng dấu gạch ngang. Con số là mã Issue trên GitHub. Mỗi nhánh chỉ làm một Issue.

Commit viết theo mẫu `loại: mô tả ngắn`, ví dụ `feat: thêm form đăng nhập`. Các loại: `feat`, `fix`, `refactor`, `style`, `docs`, `chore`.
