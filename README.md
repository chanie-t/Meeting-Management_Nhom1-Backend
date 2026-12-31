# Meeting Management - Nhóm 1 (Backend)

API quản lý lịch họp, viết bằng Java Spring Boot, trả dữ liệu JSON. Giao diện React nằm ở repo `Meeting-Management_Nhom1-Frontend`.

Danh sách API, mã lỗi và quyền truy cập: [docs/Danh_sach_API.md](docs/Danh_sach_API.md).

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

| Biến | Dùng để |
|---|---|
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | Kết nối MySQL trên máy |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | Không bắt buộc. Khi khởi động, backend tự tạo tài khoản quản trị này nếu email chưa có. Cần chạy `insert_danh_muc.sql` trước |

## Tạo cơ sở dữ liệu

Cần MySQL 8.0.16 trở lên. Mở từng file dưới đây bằng MySQL Workbench và chạy cả file, đúng thứ tự, trước khi chạy backend lần đầu:

| Thứ tự | File | Dùng để |
|---|---|---|
| 1 | `database/create_database.sql` | Tạo CSDL `quan_ly_lich_hop` và các bảng. **Xóa toàn bộ dữ liệu cũ** nếu đã có |
| 2 | `database/du_lieu_mau/insert_danh_muc.sql` | Vai trò, phòng ban, người dùng, phòng họp, thiết bị |
| 3 | `database/du_lieu_mau/insert_nghiep_vu.sql` | Cuộc họp, người tham dự, đặt phòng, thông báo |
| 4 | Các file trong `database/thu_tuc/` | Stored Procedure, View, Event. Thứ tự ở bảng dưới, chạy lại nhiều lần được |

- File 2 và 3 chỉ chạy một lần. Muốn nạp lại thì chạy lại từ file 1.
- Đăng nhập và quản lý người dùng chỉ cần file 1 và 2.
- Mật khẩu tài khoản mẫu: hỏi nhóm trưởng.
- Không chạy `database/triggers_sprint3_draft.sql`. Đây là bản nháp, có Trigger check-in trái quy tắc RB40.

### Các file trong `database/thu_tuc/`

| Thứ tự | File | Tạo ra |
|---|---|---|
| 1 | `xem_phong_trong.sql` | Thủ tục xem phòng trống (US38) |
| 2 | `sp_dat_phong_hop.sql` | Thủ tục đặt phòng họp (US39) |
| 3 | `sp_dat_thiet_bi.sql` | Thủ tục đặt kèm thiết bị (US39) |
| 4 | `sp_huy_cuoc_hop.sql` | Thủ tục hủy cuộc họp (US40) |
| 5 | `event_trang_thai_cuoc_hop.sql` | Event tự chuyển trạng thái cuộc họp, mỗi 5 phút (US40) |
| 6 | `view_su_dung_phong.sql` | View sử dụng phòng theo tháng (US41) |
| 7 | `thong_ke_hop.sql` | View thống kê cuộc họp và hủy họp (US41) |
| 8 | `lich_hop_cua_toi.sql` | View và thủ tục lịch họp của tôi (US41) |
| 9 | `view_ty_le_su_dung_phong.sql` | View tỷ lệ sử dụng phòng theo giờ hành chính (NM3) |
| 10 | `gio_cao_diem.sql` | View giờ cao điểm (NM3) |
| 11 | `phong_sai_co.sql` | View phòng dùng sai cỡ, kèm phòng gợi ý (NM3) |
| 12 | `ty_le_no_show.sql` | View đặt phòng mà không dùng (NM3) |

File 5 cần đăng nhập `root` và có tác dụng ngay trên dữ liệu đang có. Nếu kết quả hiện `bo_hen_gio = OFF` thì chạy `SET GLOBAL event_scheduler = ON;`.

### Kiểm thử SQL

Các file trong `database/kiem_thu/` không bắt buộc để chạy backend. Chạy bằng tài khoản `root`, mỗi file chạy cả file, trừ khi bảng ghi khác. Cột `ket_qua` phải là `DAT`.

| File | Chạy khi nào | Kết quả đúng |
|---|---|---|
| `kiem_tra_du_lieu_mau.sql` | Ngay sau dữ liệu mẫu, trước khi tạo Event | 53 mục `DAT` |
| `kiem_thu_xem_phong_trong.sql` | Sau file 1 | So với dòng `Mong doi` của từng ca trong file |
| `kiem_thu_dat_phong_hop.sql` | Sau file 2, 3 | 36 ca `DAT` |
| `kiem_thu_dong_thoi.sql` | Sau file 2. Cần 2 cửa sổ kết nối, chạy từng phần theo hướng dẫn trong file | Một cửa sổ đặt được, cửa sổ kia báo `DP10` |
| `kiem_thu_huy_cuoc_hop.sql` | Sau file 2–5 | 24 ca `DAT` |
| `kiem_thu_thong_ke.sql` | Sau file 6–8 | 25 ca `DAT` |
| `kiem_thu_thong_ke_nang_cao.sql` | Sau file 9–12 | 24 ca `DAT` |

Nếu file kiểm thử dừng giữa chừng vì lỗi, chạy `ROLLBACK;` ngay trong cửa sổ đó trước khi chạy file khác, để không lưu lại dữ liệu thử.

### Lỗi thiếu `v_diem_danh`

`Error Code: 1146. Table 'quan_ly_lich_hop.v_diem_danh' doesn't exist` nghĩa là CSDL được tạo từ bản `create_database.sql` cũ. Không cần tạo lại CSDL: mở `create_database.sql`, bôi đen từ dòng `DROP VIEW IF EXISTS v_diem_danh;` đến hết file rồi chạy riêng đoạn đó khi đang chọn CSDL `quan_ly_lich_hop`. **Không chạy cả file**, vì sẽ mất dữ liệu.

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

## Chạy kiểm thử backend

```bash
.\mvnw.cmd test
```

Cần có file `.env` và CSDL đã tạo như trên. Kết quả đúng là `BUILD SUCCESS`.

## Cấu trúc thư mục

```
database/          File SQL: du_lieu_mau, thu_tuc, kiem_thu
docs/              Danh sách API
src/main/java/com/nhom1/meeting/
├── config/        Bảo mật, cấu hình chung
├── controller/    Nhận yêu cầu, trả JSON
├── service/       Xử lý nghiệp vụ
├── repository/    Truy cập database
├── model/         Entity: các bảng CSDL
├── dto/           Dữ liệu gửi và nhận qua API
└── exception/     Báo lỗi chung
```

## Chạy kiểm thử lịch họp (STT 8, 10, 11, 13) và điểm danh (STT 14)

`LichHopTests` và `DiemDanhTests` tự bỏ qua khi thiếu `STT8_MYSQL_PORT`. Các thủ tục tạo và hủy họp tự COMMIT nên mỗi lần chạy cần một MySQL tạm riêng, có dữ liệu mẫu mới.

1. Tạo một instance MySQL 8 tạm trên máy, ví dụ cổng `3307`, thư mục dữ liệu có chứa `us373-` (ví dụ `us373-stt8/data`). Không dùng cổng 3306 hoặc database chung.
2. Trong Workbench, kết nối đến instance tạm và chạy `SELECT @@port, @@datadir;` để kiểm tra đúng cổng và thư mục **trước khi nạp SQL**. File đầu tiên xóa dữ liệu cũ.
3. Trên kết nối tạm, chạy lần lượt file 1, 2, 3 trong mục Tạo cơ sở dữ liệu ở trên, rồi `database/thu_tuc/sp_dat_phong_hop.sql` và `database/thu_tuc/sp_huy_cuoc_hop.sql`.
4. Mở một terminal PowerShell mới tại thư mục backend. Thay cổng và tài khoản theo instance tạm. Chỉ nhập mật khẩu của MySQL tạm khi được hỏi.

```powershell
$env:STT8_MYSQL_PORT = '3307'
$env:SPRING_DATASOURCE_URL = "jdbc:mysql://127.0.0.1:$env:STT8_MYSQL_PORT/quan_ly_lich_hop?connectionTimeZone=Asia/Ho_Chi_Minh"
$env:SPRING_DATASOURCE_USERNAME = 'root'
$env:SPRING_DATASOURCE_PASSWORD = [System.Net.NetworkCredential]::new('', (Read-Host 'Mật khẩu MySQL tạm' -AsSecureString)).Password
$env:SPRING_JPA_HIBERNATE_DDL_AUTO = 'validate'
$env:SPRING_SQL_INIT_MODE = 'never'
# STT 12 cần cùng MySQL tạm và dữ liệu mẫu như STT 10. HuyDatPhongTests có 5 test, Skipped: 0.
.\mvnw.cmd "-Dtest=LichHopTests,DiemDanhTests,HuyDatPhongTests" clean test
```

Kiểm tra `LichHopTests` có 26 test, `DiemDanhTests` có 5 test, không lỗi và `Skipped: 0`. Đóng terminal để bỏ các biến môi trường và dừng instance tạm sau khi chạy. Không cần sửa `.env`.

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
