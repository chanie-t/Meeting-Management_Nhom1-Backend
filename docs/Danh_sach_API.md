# DANH SÁCH API – QUẢN LÝ LỊCH HỌP (NHÓM 1)

Bản 2 – 30/12/2026, đã chốt 4 điểm ở mục 6. Dùng chung cho backend (TV1, TV2, TV3) và frontend React (TV4, TV5).

Phạm vi: STT 5–14 của Kế hoạch code. Đổi API nào thì báo cả hai bên và sửa file này trước, rồi mới sửa code.

## 1. Quy ước chung

| Mục | Quy ước |
|---|---|
| Đường dẫn | Bắt đầu bằng `/api`, chữ thường, không dấu, nối bằng dấu gạch ngang |
| Dữ liệu | JSON. Tên trường viết kiểu `maPhong`, `tenPhong` (cột `ma_phong`, `ten_phong` trong CSDL) |
| Giờ | `"2027-01-05T09:00:00"`, giờ Việt Nam, không có chữ `Z`. React **không** dùng `toISOString()` vì sẽ lệch 7 tiếng |
| Trạng thái | Giữ đúng mã trong CSDL (`DA_LEN_LICH`, `HOAT_DONG`…). Frontend tự đổi sang chữ tiếng Việt |
| Đăng nhập | Phiên (session) lưu bằng cookie. Không lưu mật khẩu hay token trong `localStorage` |
| Chống giả mạo (CSRF) | Giữ bật. Mọi lệnh POST, PUT gửi kèm header `X-XSRF-TOKEN`, lấy từ cookie `XSRF-TOKEN` |
| Người đang thao tác | Backend lấy từ phiên đăng nhập. Frontend không gửi `maNguoiTao`, `maNguoiDat` |
| Quyền | ADMIN > NGUOI_DAT_LICH > NGUOI_THAM_DU. Backend luôn kiểm tra; frontend chỉ ẩn nút |

### Kiểu báo lỗi (mọi API giống nhau)

```json
{ "ma": "DP10", "thongBao": "Phòng họp đã được đặt trong khung giờ này. Vui lòng chọn phòng hoặc khung giờ khác" }
```

| Mã HTTP | Nghĩa | Frontend làm gì |
|---|---|---|
| 400 | Nhập thiếu hoặc sai | Hiện `thongBao` trong form |
| 401 | Chưa đăng nhập, hết phiên, sai mật khẩu | Về trang đăng nhập |
| 403 | Không có quyền | Hiện `thongBao` |
| 404 | Không tìm thấy | Hiện trang "Không tìm thấy" |
| 409 | Dữ liệu đúng nhưng vướng quy tắc (trùng phòng, đã hủy…) | Hiện `thongBao`, giữ nguyên form |

## 2. Bảng tổng hợp

| STT | API | Dùng để | Ai được gọi | Backend | Frontend |
|---|---|---|---|---|---|
| 5 | `POST /api/dang-nhap` | Đăng nhập | Tất cả | TV1 | TV5 |
| 5 | `POST /api/dang-xuat` | Đăng xuất | Đã đăng nhập | TV1 | TV5 |
| 5 | `GET /api/toi` | Biết ai đang đăng nhập, vai trò gì | Đã đăng nhập | TV1 | TV5 |
| 6 | `GET /api/nguoi-dung` | Danh sách người dùng | ADMIN | TV1 | TV5 |
| 6 | `POST /api/nguoi-dung` | Tạo tài khoản | ADMIN | TV1 | TV5 |
| 6 | `PUT /api/nguoi-dung/{ma}/vai-tro` | Gán vai trò | ADMIN | TV1 | TV5 |
| 6 | `GET /api/phong-ban`, `GET /api/vai-tro` | Đổ vào ô chọn | ADMIN | TV1 | TV5 |
| 6 | `PUT /api/toi/mat-khau` | Tự đổi mật khẩu của mình | Đã đăng nhập | TV1 | TV5 |
| 6 | `PUT /api/nguoi-dung/{ma}/mat-khau` | Đặt lại mật khẩu cho người quên | ADMIN | TV1 | TV5 |
| 7 | `GET /api/phong-hop`, `GET /api/phong-hop/{ma}` | Danh sách, chi tiết phòng | Đã đăng nhập | TV2 | TV4 |
| 7 | `POST /api/phong-hop` | Thêm phòng | ADMIN | TV2 | TV4 |
| 7 | `PUT /api/phong-hop/{ma}` | Sửa phòng | ADMIN | TV2 | TV4 |
| 7 | `POST /api/phong-hop/{ma}/ngung-su-dung` | "Xóa" phòng | ADMIN | TV2 | TV4 |
| 8 | `GET /api/nhan-vien?tuKhoa=` | Tìm người để mời | NGUOI_DAT_LICH trở lên | TV3 | TV5 |
| 8 | `GET /api/cuoc-hop?tuNgay=&denNgay=` | Cuộc họp của tôi | Đã đăng nhập | TV3 | TV5 |
| 8 | `GET /api/cuoc-hop/{ma}` | Chi tiết cuộc họp | Người tạo, người tham dự | TV3 | TV5 |
| 8 | `POST /api/cuoc-hop/kiem-tra-trung-lich` | Hỏi trước khi lưu | NGUOI_DAT_LICH trở lên | TV3 | TV5 |
| 8 | `POST /api/cuoc-hop` | Tạo cuộc họp, mời người | NGUOI_DAT_LICH trở lên | TV3 | TV5 |
| 8 | `POST /api/cuoc-hop/{ma}/nguoi-tham-du` | Mời thêm người | Người tạo | TV3 | TV5 |
| 9 | `GET /api/phong-hop/trong?gioNhan=&gioTra=&soNguoi=&viTri=` | Phòng trống | NGUOI_DAT_LICH trở lên | TV2 | TV4 |
| 10 | `POST /api/cuoc-hop/{ma}/dat-phong` | Đặt phòng cho cuộc họp đã tạo | Người tạo | TV3 | TV4 |
| 11 | `PUT /api/cuoc-hop/{ma}` | Sửa tiêu đề, nội dung, giờ họp | Người tạo | TV3 | TV5 |
| 12 | `POST /api/dat-phong/{ma}/huy` | Hủy phòng, giữ cuộc họp | Người tạo | TV2 | TV4 |
| 13 | `POST /api/cuoc-hop/{ma}/huy` | Hủy cuộc họp và phòng | Người tạo | TV3 | TV5 |
| 14 | `POST /api/diem-danh/check-in` | Check-in | Người tham dự | TV1 | TV5 |
| 14 | `POST /api/diem-danh/check-out` | Check-out | Người tham dự | TV1 | TV5 |
| 14 | `GET /api/cuoc-hop/{ma}/diem-danh` | Bảng điểm danh | Người tạo | TV1 | TV5 |

## 3. Chi tiết từng nhóm

### STT 5 – Đăng nhập (UC28)

`POST /api/dang-nhap` gửi:
```json
{ "email": "ten@example.com", "matKhau": "..." }
```
`POST /api/dang-nhap` và `GET /api/toi` trả về:
```json
{ "maNguoiDung": 3, "hoTen": "Nguyễn Văn A", "email": "ten@example.com", "vaiTro": "NGUOI_DAT_LICH" }
```
- Sai email hoặc mật khẩu: 401 `DN01`, cùng một câu "Email hoặc mật khẩu không chính xác".
- Tài khoản bị khóa: 403 `DN02`. Bỏ trống: 400 `DN03`.
- Đang đăng nhập mà bị khóa: request tiếp theo nhận 401 `Q01`. Bị đổi vai trò: quyền mới có tác dụng ngay ở request tiếp theo.
- Mở trang web: frontend gọi `GET /api/toi` trước. Nhận 401 thì hiện trang đăng nhập.
- Không bao giờ trả `matKhau` ra ngoài, ở bất kỳ API nào.

### STT 6 – Người dùng (UC29, UC30, UC31)

`POST /api/nguoi-dung` gửi:
```json
{ "hoTen": "Trần B", "email": "b@example.com", "matKhau": "...", "soDienThoai": "0900000000", "maPhongBan": 2, "maVaiTro": 3 }
```
- `PUT /api/nguoi-dung/{ma}/vai-tro` gửi `{ "maVaiTro": 2 }`.
- `GET /api/nguoi-dung` trả danh sách: `maNguoiDung, hoTen, email, soDienThoai, tenPhongBan, maVaiTro, tenVaiTro, trangThai`.
- Email đã có: 409 `ND01`. Vai trò không có hoặc đã ngừng dùng: 400 `ND02`. Thiếu thông tin: 400 `ND03`.
- Email, số điện thoại sai dạng, phòng ban không hợp lệ, mật khẩu ngắn hơn 8 ký tự hoặc quá dài: 400 `DL01`. Không tìm thấy người dùng khi gán vai trò: 404 `DL02`.
- ADMIN không đổi được vai trò của chính mình: 409 `ND04`. Frontend nên ẩn nút đổi vai trò ở dòng của người đang đăng nhập.
- Tạo xong trả 201. Tạo và gán vai trò đều trả về người dùng đó, cùng các trường như trong danh sách.
- `GET /api/phong-ban` trả `maPhongBan, tenPhongBan`; `GET /api/vai-tro` trả `maVaiTro, tenVaiTro`. Chỉ gồm mục đang dùng.
- `PUT /api/toi/mat-khau` gửi `{ "matKhauCu": "...", "matKhauMoi": "..." }`. Thành công trả 204. Sai mật khẩu hiện tại: 400 `ND05` (không phải 401, để không bị đưa về trang đăng nhập). Bỏ trống: 400 `ND03`. Mật khẩu mới giống mật khẩu hiện tại: 400 `ND07`.
- Mật khẩu mới dưới 8 ký tự hoặc quá dài (cả hai API mật khẩu): 400 `DL01`.
- Đổi mật khẩu xong: máy đang dùng vẫn đăng nhập, các máy khác bị đăng xuất. ADMIN đặt lại: người đó bị đăng xuất ở mọi máy. Lần gọi API tiếp theo ở máy bị đăng xuất trả 401 `Q01`.
- `PUT /api/nguoi-dung/{ma}/mat-khau` gửi `{ "matKhauMoi": "..." }`. Thành công trả 204. ADMIN đặt mật khẩu tạm, gửi riêng cho người dùng để họ tự đổi lại. Không tìm thấy người dùng: 404 `DL02`.
- ADMIN không đặt lại được mật khẩu của chính mình, phải dùng API đổi mật khẩu: 409 `ND06`. Frontend nên ẩn nút đặt lại ở dòng của người đang đăng nhập.
- Trang đăng nhập ghi "Quên mật khẩu? Liên hệ quản trị viên". Chưa có đặt lại qua email.

### STT 7 – Phòng họp (UC14, UC17)

Một phòng:
```json
{ "maPhong": 5, "tenPhong": "Phòng họp A301", "viTri": "Tầng 3", "sucChua": 10, "moTa": null, "trangThai": "HOAT_DONG" }
```
- Thêm và sửa gửi: `tenPhong, viTri, sucChua, moTa, trangThai`.
- Tên phòng trùng: 409 `PH01`. Sức chứa không lớn hơn 0 hoặc thiếu thông tin: 400 `PH02`.
- "Xóa" chỉ đổi `trangThai` sang `NGUNG_SU_DUNG`, không xóa dòng.
- Phòng còn lượt đặt sắp tới hoặc đang dùng (`dat_phong` là `DA_DAT`, giờ trả sau hiện tại) thì không cho ngừng sử dụng: 409 `PH03`. Kiểm tra ở cả API "Xóa" và API sửa phòng khi `trangThai` gửi lên là `NGUNG_SU_DUNG`.

### STT 8 – Tạo lịch họp, mời người (UC01, UC05, UC09)

Thứ tự gọi: **kiểm tra trùng lịch → hỏi người dùng → tạo**.

1. `POST /api/cuoc-hop/kiem-tra-trung-lich` gửi:
```json
{ "thoiGianBatDau": "2027-01-05T09:00:00", "thoiGianKetThuc": "2027-01-05T10:00:00", "dsNguoiMoi": [15, 16], "boQuaCuocHop": null }
```
Trả về danh sách người bận, rỗng `[]` nếu không ai trùng. Backend tự tính cả người tạo:
```json
[ { "maNguoiDung": 15, "hoTen": "Lê C", "batDau": "2027-01-05T08:30:00", "ketThuc": "2027-01-05T09:30:00" } ]
```
2. Có người bận thì hiện hộp thoại **Chọn giờ khác / Vẫn tạo**. Trùng lịch chỉ cảnh báo, không chặn.
3. `POST /api/cuoc-hop` gửi:
```json
{
  "tieuDe": "Họp tuần", "noiDung": "Báo cáo tiến độ",
  "thoiGianBatDau": "2027-01-05T09:00:00", "thoiGianKetThuc": "2027-01-05T10:00:00",
  "dsNguoiMoi": [15, 16],
  "datPhong": null
}
```
Trả về `{ "maCuocHop": 81, "canhBao": null }`.

- `datPhong` là `null`, hoặc `{ "maPhong": 5, "thoiGianNhanPhong": "...", "thoiGianTraPhong": "..." }` khi muốn đặt phòng luôn.
- Backend gọi `sp_dat_phong_hop` (US39). Lỗi có dạng `DP10: nội dung`, backend tách phần trước dấu `:` thành `ma`.
- Giờ bắt đầu đã qua: 400 `CH08`. `sp_dat_phong_hop` không chặn lỗi này nên Service kiểm tra trước khi gọi.
- Khi tạo lịch kèm phòng, nếu giờ nhận phòng đã qua theo giờ Việt Nam thì trả 400 `CH08` "Giờ nhận phòng đã qua" trước khi gọi thủ tục.
- `boQuaCuocHop`: để `null` khi tạo mới; khi sửa lịch thì gửi mã cuộc họp đang sửa để nó không báo trùng với chính nó.
- `GET /api/nhan-vien` chỉ trả người có tài khoản đang hoạt động: `maNguoiDung, hoTen, email, tenPhongBan`.
- `GET /api/cuoc-hop` trả cuộc họp tôi tạo hoặc được mời: `maCuocHop, tieuDe, thoiGianBatDau, thoiGianKetThuc, trangThai, laNguoiTao, tenPhong`.
- `GET /api/cuoc-hop/{ma}` thêm: `noiDung, lyDoHuy, tenNguoiTao, dsNguoiThamDu[]` (`maNguoiDung, hoTen, vaiTroHop, trangThaiPhanHoi`), `datPhong` (`maDatPhong, maPhong, tenPhong, thoiGianNhanPhong, thoiGianTraPhong`, hoặc `null`).
- `maQrCheckin` chỉ trả cho **người tạo**. Trả cho mọi người thì ai cũng check-in được mà không cần đến họp.
- `POST /api/cuoc-hop/{ma}/nguoi-tham-du` gửi `[ { "maNguoiDung": 17, "vaiTroHop": "THANH_VIEN" } ]` (hoặc `THU_KY`), mời một hay nhiều người. Kiểm tra trùng lịch trước như khi tạo, có `boQuaCuocHop`. Có người đã ở trong cuộc họp: 409 `CH05`, không thêm ai.

### STT 9 – Phòng trống (UC13)

- `gioNhan`, `gioTra` bắt buộc; `soNguoi` (tính cả người tạo) và `viTri` có thể bỏ trống.
- Trả danh sách: `maPhong, tenPhong, viTri, sucChua, moTa, biHanChe, lyDoHanChe`.
- `biHanChe = true` thì hiện cảnh báo và khóa nút Đặt phòng.
- Backend gọi `sp_xem_phong_trong` (US38). Khung giờ hoặc số người sai: 400 `PT01`.

### STT 10 – Đặt phòng cho cuộc họp đã tạo (UC15)

Gửi: `{ "maPhong": 5, "thoiGianNhanPhong": "2027-01-05T08:45:00", "thoiGianTraPhong": "2027-01-05T10:15:00" }`. Trả về `{ "maDatPhong": 90 }`.

- `sp_dat_phong_hop` luôn tạo cuộc họp mới nên **không dùng được ở đây**. TV3 viết riêng bằng Java, trong 1 transaction, khóa dòng `phong_hop` trước khi kiểm tra.
- Kiểm tra cùng thứ tự và dùng lại mã lỗi DP06–DP12.
- Nếu cuộc họp chưa bắt đầu nhưng giờ nhận phòng đã qua theo giờ Việt Nam thì trả 400 `CH08` "Giờ nhận phòng đã qua".
- Mỗi cuộc họp chỉ giữ một phòng. Đang có lượt đặt `DA_DAT`: 409 `CH09`. Muốn đổi phòng thì hủy phòng cũ (STT 12) rồi đặt lại.
- Frontend: `datPhong` khác `null` thì hiện nút Hủy phòng, không hiện nút Đặt phòng.

### STT 11 – Sửa lịch họp (UC02)

Gửi: `{ "tieuDe": "...", "noiDung": "...", "thoiGianBatDau": "...", "thoiGianKetThuc": "..." }`.

- Đổi giờ thì gọi `kiem-tra-trung-lich` trước, có `boQuaCuocHop`. Giờ bắt đầu mới đã qua: 400 `CH08`.
- Đã đặt phòng mà giờ mới vượt khỏi giờ nhận – trả: 409 `CH06`.
- Lưu xong thì gửi thông báo `CAP_NHAT` cho người tham dự.

### STT 12, 13 – Hủy phòng (UC16), hủy cuộc họp (UC03)

Cả hai gửi `{ "lyDoHuy": "..." }`, tối đa 500 ký tự.

- Hủy phòng: chỉ đổi `dat_phong`, cuộc họp giữ nguyên. Lượt đặt đã hủy trước đó: 409 `CH07`.
- Hủy cuộc họp: trong 1 transaction, hủy luôn phòng và thiết bị, gửi thông báo `HUY_HOP`.

### STT 14 – Điểm danh (UC10, UC11, UC12)

Check-in và check-out cùng gửi `{ "maQrCheckin": "QR-..." }`. Trả về `{ "maCuocHop": 81, "tieuDe": "Họp tuần", "thoiGian": "2027-01-05T09:03:20" }`.

- Mã QR chứa đường dẫn trang frontend `/diem-danh?ma=QR-...`. Chưa đăng nhập thì đăng nhập xong quay lại trang này.
- Check-in: trong 15 phút từ giờ bắt đầu. Check-out: đã check-in, trong 15 phút từ giờ kết thúc. Ngoài khoảng này: 409 `DD03`.
- Bỏ trống mã QR: 400 `DL01`. Mã QR không đúng: 404 `DL02`. Không có trong danh sách tham dự: 403 `DD01`. Cuộc họp đã hủy, hoặc đã kết thúc khi check-in: 409 `CH02`.
- Bảng điểm danh: `maNguoiDung, hoTen, vaiTroHop, thoiGianCheckin, thoiGianCheckout, trangThaiDiemDanh` (`CO_MAT, VANG, CHUA_DEN, TU_CHOI, CUOC_HOP_HUY`), đọc từ view `v_diem_danh` nối với `nguoi_dung`. Không phải người tạo: 403 `CH01`.

## 4. Bảng mã lỗi

| Mã | HTTP | Nghĩa |
|---|---|---|
| DL01 / DL02 | 400 / 404 | Lỗi chung: dữ liệu gửi lên không hợp lệ / không tìm thấy |
| Q01 / Q02 | 401 / 403 | Lỗi chung: chưa đăng nhập / không có quyền hoặc thiếu mã CSRF |
| HT01 | 500 | Lỗi chung: hệ thống gặp lỗi |
| DN01 / DN02 / DN03 | 401 / 403 / 400 | Sai email hoặc mật khẩu / tài khoản bị khóa / bỏ trống |
| ND01 / ND02 / ND03 | 409 / 400 / 400 | Email đã có / vai trò không hợp lệ / thiếu thông tin |
| ND04 | 409 | Không được đổi vai trò của chính mình |
| ND05 | 400 | Mật khẩu hiện tại không đúng |
| ND06 | 409 | Không được đặt lại mật khẩu của chính mình |
| ND07 | 400 | Mật khẩu mới giống mật khẩu hiện tại |
| PH01 / PH02 | 409 / 400 | Tên phòng đã có / thông tin phòng không hợp lệ |
| PH03 | 409 | Phòng còn lượt đặt sắp tới, không ngừng sử dụng được |
| PT01 | 400 | Điều kiện tìm phòng trống không hợp lệ |
| CH01 | 403 | Không phải người tạo cuộc họp |
| CH02 | 409 | Cuộc họp không còn ở trạng thái cho phép |
| CH03 | 409 | Đã đến giờ họp, không hủy được |
| CH04 | 400 | Chưa nhập lý do hủy |
| CH05 | 409 | Người này đã có trong cuộc họp |
| CH06 | 409 | Giờ họp mới vượt khỏi giờ nhận – trả phòng |
| CH07 | 409 | Lượt đặt phòng này đã hủy |
| CH08 | 400 | Giờ bắt đầu đã qua / Giờ nhận phòng đã qua (tạo lịch kèm phòng hoặc đặt phòng cho cuộc họp đã tạo) |
| CH09 | 409 | Cuộc họp đã có phòng, cần hủy phòng cũ trước |
| DD01 | 403 | Không có trong danh sách tham dự |
| DD02 | 403 | Đã từ chối lời mời nên không được check-in |
| DD03 | 409 | Ngoài 15 phút cho phép |
| DD04 | 409 | Đã check-in hoặc check-out rồi |
| DD05 | 409 | Chưa check-in nên không check-out được |
| DP01, DP02, DP04, DP06, DP11, DP12 | 400 | Từ `sp_dat_phong_hop`: nhập thiếu hoặc sai |
| DP03, DP07 | 403 | Từ `sp_dat_phong_hop`: không đủ quyền, bị hạn chế phòng |
| DP05, DP08, DP09, DP10 | 409 | Từ `sp_dat_phong_hop`: người bị khóa, phòng không dùng được, thiếu chỗ, trùng giờ |

DN, ND, PH, PT, CH, DD là mã đề xuất mới. DP có sẵn trong Stored Procedure US39.

## 5. Trang React

| Đường dẫn | Trang | API dùng | Người làm |
|---|---|---|---|
| (khung chung) | Đầu trang, menu theo vai trò, bảng, form, ô báo lỗi | `/toi`, `/dang-xuat`, `/toi/mat-khau` | TV4 làm khung, TV5 nối đăng nhập |
| `/dang-nhap` | Đăng nhập | `/dang-nhap` | TV5 |
| `/` | Cuộc họp của tôi | `/cuoc-hop` | TV5 |
| `/cuoc-hop/tao` | Tạo lịch họp | `/nhan-vien`, `/kiem-tra-trung-lich`, `/cuoc-hop` | TV5 |
| `/cuoc-hop/:ma` | Chi tiết, mời thêm, hủy họp, điểm danh | `/cuoc-hop/{ma}` và các API con | TV5 |
| `/cuoc-hop/:ma/sua` | Sửa lịch họp | `PUT /cuoc-hop/{ma}` | TV5 |
| `/cuoc-hop/:ma/dat-phong` | Tìm phòng trống rồi đặt | `/phong-hop/trong`, `/dat-phong` | TV4 |
| `/phong-hop` | Danh sách phòng; ADMIN thêm, sửa, ngừng dùng | `/phong-hop` | TV4 |
| `/nguoi-dung` | Quản lý người dùng | `/nguoi-dung`, `/phong-ban`, `/vai-tro` | TV5 |
| `/diem-danh` | Check-in, check-out | `/diem-danh/*` | TV5 |

Nút Hủy phòng nằm ở trang chi tiết cuộc họp nhưng do TV4 làm (STT 12).

## 6. Đã chốt (30/12/2026)

| # | Chốt là | Mã lỗi | Backend | Frontend |
|---|---|---|---|---|
| 1 | Không cho tạo cuộc họp ở giờ đã qua | `CH08` | TV3 | TV5 |
| 2 | Phòng còn lượt đặt sắp tới thì không được ngừng sử dụng | `PH03` | TV2 | TV4 |
| 3 | Mỗi cuộc họp chỉ giữ một phòng, muốn đổi thì hủy rồi đặt lại | `CH09` | TV3 | TV4 |
| 4 | Trang xem thông báo làm sau 14 mục chính | – | Chưa phân công | Chưa phân công |

Trong lúc chưa có trang thông báo, STT 8, 11, 13 vẫn ghi vào bảng `thong_bao` như bình thường.

Để sau, chưa có trong bản này: xem thông báo, phản hồi lời mời (UC06), thiết bị, hạn chế đặt phòng, thống kê, khóa/mở tài khoản, lịch lặp lại (UC04).
