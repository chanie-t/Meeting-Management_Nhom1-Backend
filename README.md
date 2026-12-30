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
