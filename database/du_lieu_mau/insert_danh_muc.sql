-- ==========================================
-- US37.2 - DU LIEU MAU: 6 BANG DANH MUC
-- Chay sau create_database.sql, tren CSDL con trong. Chi chay 1 lan.
-- Dung chung cho STT 2 trong Ke hoach code (vai tro, phong ban).
-- So dong: phong_ban 7 | vai_tro 3 | nguoi_dung 32 | phong_hop 12 | thiet_bi 22 | han_che_dat_phong 5
-- Mat khau tai khoan mau da ma hoa BCrypt, hoi nhom truong de lay mat khau thu nghiem.
-- Ten va email la du lieu gia.
-- ==========================================

SET NAMES utf8mb4;
USE quan_ly_lich_hop;

START TRANSACTION;

SET @ngay_tao = '2026-08-20 08:00:00';

-- 1. PHONG_BAN
INSERT INTO phong_ban (ma_phong_ban, ten_phong_ban, mo_ta, ngay_tao) VALUES
(1, 'Ban Giám đốc', 'Điều hành chung', @ngay_tao),
(2, 'Phòng Công nghệ thông tin', 'Phát triển phần mềm và hạ tầng', @ngay_tao),
(3, 'Phòng Nhân sự', 'Tuyển dụng, đào tạo', @ngay_tao),
(4, 'Phòng Kinh doanh', 'Bán hàng, chăm sóc khách hàng', @ngay_tao),
(5, 'Phòng Marketing', 'Truyền thông, sự kiện', @ngay_tao),
(6, 'Phòng Kế toán', 'Tài chính, kế toán', @ngay_tao),
(7, 'Phòng Hành chính', 'Quản lý phòng họp, thiết bị, văn phòng', @ngay_tao);

-- 2. VAI_TRO (ten co dinh theo Ke hoach code)
INSERT INTO vai_tro (ma_vai_tro, ten_vai_tro, mo_ta, ngay_tao) VALUES
(1, 'ADMIN', 'Quản trị viên: toàn quyền', @ngay_tao),
(2, 'NGUOI_DAT_LICH', 'Người đặt lịch: tạo cuộc họp, đặt phòng, đặt thiết bị', @ngay_tao),
(3, 'NGUOI_THAM_DU', 'Người tham dự: xem lịch, phản hồi lời mời, điểm danh', @ngay_tao);

-- 3. NGUOI_DUNG: 1-2 ADMIN, 3-14 NGUOI_DAT_LICH, 15-32 NGUOI_THAM_DU
--    Tai khoan bi khoa (trang_thai = 0): 14 va 32
SET @mat_khau = '$2a$10$4HzCjWw/D85UaHFzWR01LuwbQ0.wJZXqnN.48fRGXKDGprxloBpHe';
INSERT INTO nguoi_dung (ma_nguoi_dung, ma_phong_ban, ma_vai_tro, ho_ten, email, mat_khau, so_dien_thoai, trang_thai, ngay_tao) VALUES
(1, 2, 1, 'Lê Minh Hoàng', 'hoang.lm@example.com', @mat_khau, '0900000001', 1, @ngay_tao),
(2, 7, 1, 'Trần Thu Hà', 'ha.tt@example.com', @mat_khau, '0900000002', 1, @ngay_tao),
(3, 1, 2, 'Phạm Quốc Bảo', 'bao.pq@example.com', @mat_khau, '0900000003', 1, @ngay_tao),
(4, 2, 2, 'Vũ Ngọc Lan', 'lan.vn@example.com', @mat_khau, '0900000004', 1, @ngay_tao),
(5, 2, 2, 'Đỗ Đức Mạnh', 'manh.dd@example.com', @mat_khau, '0900000005', 1, @ngay_tao),
(6, 3, 2, 'Hoàng Thị Yến', 'yen.ht@example.com', @mat_khau, '0900000006', 1, @ngay_tao),
(7, 4, 2, 'Ngô Văn Khải', 'khai.nv@example.com', @mat_khau, '0900000007', 1, @ngay_tao),
(8, 4, 2, 'Đặng Phương Thảo', 'thao.dp@example.com', @mat_khau, '0900000008', 1, @ngay_tao),
(9, 5, 2, 'Bùi Gia Huy', 'huy.bg@example.com', @mat_khau, '0900000009', 1, @ngay_tao),
(10, 6, 2, 'Lý Thanh Mai', 'mai.lt@example.com', @mat_khau, '0900000010', 1, @ngay_tao),
(11, 7, 2, 'Nguyễn Hữu Phúc', 'phuc.nh@example.com', @mat_khau, '0900000011', 1, @ngay_tao),
(12, 5, 2, 'Trịnh Văn Sơn', 'son.tv@example.com', @mat_khau, '0900000012', 1, @ngay_tao),
(13, 3, 2, 'Phan Thị Bích Ngọc', 'ngoc.ptb@example.com', @mat_khau, '0900000013', 1, @ngay_tao),
(14, 4, 2, 'Mai Xuân Trường', 'truong.mx@example.com', @mat_khau, '0900000014', 0, @ngay_tao),
(15, 2, 3, 'Nguyễn Văn An', 'an.nv@example.com', @mat_khau, '0900000015', 1, @ngay_tao),
(16, 2, 3, 'Lê Thị Bình', 'binh.lt@example.com', @mat_khau, '0900000016', 1, @ngay_tao),
(17, 2, 3, 'Trần Quang Chiến', 'chien.tq@example.com', @mat_khau, '0900000017', 1, @ngay_tao),
(18, 2, 3, 'Phạm Thùy Dung', 'dung.pt@example.com', @mat_khau, '0900000018', 1, @ngay_tao),
(19, 2, 3, 'Hồ Sỹ Đạt', 'dat.hs@example.com', @mat_khau, '0900000019', 1, @ngay_tao),
(20, 3, 3, 'Vương Thị Hằng', 'hang.vt@example.com', @mat_khau, '0900000020', 1, @ngay_tao),
(21, 3, 3, 'Đinh Công Khánh', 'khanh.dc@example.com', @mat_khau, '0900000021', 1, @ngay_tao),
(22, 4, 3, 'Tạ Thị Loan', 'loan.tt@example.com', @mat_khau, '0900000022', 1, @ngay_tao),
(23, 4, 3, 'Cao Văn Nam', 'nam.cv@example.com', @mat_khau, '0900000023', 1, @ngay_tao),
(24, 4, 3, 'Lương Thị Oanh', 'oanh.lt@example.com', @mat_khau, '0900000024', 1, @ngay_tao),
(25, 4, 3, 'Dương Minh Quang', 'quang.dm@example.com', @mat_khau, '0900000025', 1, @ngay_tao),
(26, 5, 3, 'Hà Thị Thanh', 'thanh.ht@example.com', @mat_khau, '0900000026', 1, @ngay_tao),
(27, 5, 3, 'Tô Anh Tú', 'tu.ta@example.com', @mat_khau, '0900000027', 1, @ngay_tao),
(28, 6, 3, 'Chu Thị Uyên', 'uyen.ct@example.com', @mat_khau, '0900000028', 1, @ngay_tao),
(29, 6, 3, 'Kiều Văn Việt', 'viet.kv@example.com', @mat_khau, '0900000029', 1, @ngay_tao),
(30, 7, 3, 'Đào Thị Xuân', 'xuan.dt@example.com', @mat_khau, '0900000030', 1, @ngay_tao),
(31, 7, 3, 'Nghiêm Văn Phong', 'phong.nv@example.com', @mat_khau, '0900000031', 1, @ngay_tao),
(32, 5, 3, 'Quách Thị Diễm', 'diem.qt@example.com', @mat_khau, '0900000032', 0, @ngay_tao);

-- 4. PHONG_HOP: 1-9 HOAT_DONG, 10-11 BAO_TRI, 12 NGUNG_SU_DUNG
INSERT INTO phong_hop (ma_phong, ten_phong, vi_tri, suc_chua, mo_ta, trang_thai, ngay_tao) VALUES
(1, 'Phòng họp A101', 'Tầng 1 - Tòa nhà A', 4, 'Phòng nhỏ, bảng kính', 'HOAT_DONG', @ngay_tao),
(2, 'Phòng họp A102', 'Tầng 1 - Tòa nhà A', 6, 'Có màn hình 43 inch', 'HOAT_DONG', @ngay_tao),
(3, 'Phòng họp A201', 'Tầng 2 - Tòa nhà A', 8, 'Có bảng trắng cố định', 'HOAT_DONG', @ngay_tao),
(4, 'Phòng họp A202', 'Tầng 2 - Tòa nhà A', 10, 'Có cửa kính cách âm', 'HOAT_DONG', @ngay_tao),
(5, 'Phòng họp A301', 'Tầng 3 - Tòa nhà A', 12, 'Có máy chiếu cố định', 'HOAT_DONG', @ngay_tao),
(6, 'Phòng họp A302', 'Tầng 3 - Tòa nhà A', 15, 'Bàn chữ U', 'HOAT_DONG', @ngay_tao),
(7, 'Phòng họp Ban Giám đốc', 'Tầng 5 - Tòa nhà A', 12, 'Chỉ cấp quản lý được đặt', 'HOAT_DONG', @ngay_tao),
(8, 'Phòng đào tạo B101', 'Tầng 1 - Tòa nhà B', 30, 'Bàn ghế di động', 'HOAT_DONG', @ngay_tao),
(9, 'Hội trường B201', 'Tầng 2 - Tòa nhà B', 50, 'Có sân khấu, âm thanh', 'HOAT_DONG', @ngay_tao),
(10, 'Phòng họp B102', 'Tầng 1 - Tòa nhà B', 10, 'Đang sửa điều hòa', 'BAO_TRI', @ngay_tao),
(11, 'Phòng họp B202', 'Tầng 2 - Tòa nhà B', 20, 'Đang thay máy chiếu', 'BAO_TRI', @ngay_tao),
(12, 'Phòng họp C101', 'Tầng 1 - Tòa nhà C', 8, 'Đã chuyển thành kho', 'NGUNG_SU_DUNG', @ngay_tao);

-- 5. THIET_BI: moi dong la 1 may; bang trang khong co so_serial
INSERT INTO thiet_bi (ma_thiet_bi, ten_thiet_bi, loai_thiet_bi, so_serial, trang_thai, vi_tri_luu_tru, mo_ta, ngay_cap_nhat, ngay_tao) VALUES
(1, 'Máy chiếu Epson X05 #01', 'Máy chiếu', 'MC-001', 'HOAT_DONG', 'Kho tầng 3', 'Full HD, kèm cáp HDMI', @ngay_tao, @ngay_tao),
(2, 'Máy chiếu Epson X05 #02', 'Máy chiếu', 'MC-002', 'HOAT_DONG', 'Kho tầng 3', 'Full HD, kèm cáp HDMI', @ngay_tao, @ngay_tao),
(3, 'Máy chiếu Sony DX221 #01', 'Máy chiếu', 'MC-003', 'HOAT_DONG', 'Kho tầng 1', 'Kèm điều khiển', @ngay_tao, @ngay_tao),
(4, 'Máy chiếu Sony DX221 #02', 'Máy chiếu', 'MC-004', 'BAO_TRI', 'Kho tầng 1', 'Đang thay bóng đèn', @ngay_tao, @ngay_tao),
(5, 'Máy chiếu mini Anker #01', 'Máy chiếu', 'MC-005', 'HOAT_DONG', 'Kho tầng 1', 'Pin 2,5 giờ', @ngay_tao, @ngay_tao),
(6, 'TV Samsung 55 inch #01', 'TV', 'TV-001', 'HOAT_DONG', 'Kho tầng 2', 'Có chân di động', @ngay_tao, @ngay_tao),
(7, 'TV Samsung 55 inch #02', 'TV', 'TV-002', 'HOAT_DONG', 'Kho tầng 2', 'Có chân di động', @ngay_tao, @ngay_tao),
(8, 'TV LG 65 inch #01', 'TV', 'TV-003', 'HOAT_DONG', 'Kho tầng 2', 'Có chân di động', @ngay_tao, @ngay_tao),
(9, 'TV LG 65 inch #02', 'TV', 'TV-004', 'HU_HONG', 'Kho tầng 2', 'Vỡ màn hình', @ngay_tao, @ngay_tao),
(10, 'Bảng trắng di động #01', 'Bảng trắng', NULL, 'HOAT_DONG', 'Kho tầng 1', 'Kích thước 1,2 x 1,8 m', @ngay_tao, @ngay_tao),
(11, 'Bảng trắng di động #02', 'Bảng trắng', NULL, 'HOAT_DONG', 'Kho tầng 1', 'Kích thước 1,2 x 1,8 m', @ngay_tao, @ngay_tao),
(12, 'Bảng trắng di động #03', 'Bảng trắng', NULL, 'HOAT_DONG', 'Kho tầng 3', 'Kích thước 1 x 1,5 m', @ngay_tao, @ngay_tao),
(13, 'Micro không dây Shure #01', 'Micro', 'MIC-001', 'HOAT_DONG', 'Kho tầng 2', 'Kèm 2 pin', @ngay_tao, @ngay_tao),
(14, 'Micro không dây Shure #02', 'Micro', 'MIC-002', 'HOAT_DONG', 'Kho tầng 2', 'Kèm 2 pin', @ngay_tao, @ngay_tao),
(15, 'Micro không dây Shure #03', 'Micro', 'MIC-003', 'BAO_TRI', 'Kho tầng 2', 'Đang sửa bộ thu', @ngay_tao, @ngay_tao),
(16, 'Micro để bàn TOA #01', 'Micro', 'MIC-004', 'HOAT_DONG', 'Kho tầng 2', 'Dùng cho hội trường', @ngay_tao, @ngay_tao),
(17, 'Loa hội nghị Jabra #01', 'Loa', 'LOA-001', 'HOAT_DONG', 'Kho tầng 1', 'Kết nối USB, Bluetooth', @ngay_tao, @ngay_tao),
(18, 'Loa hội nghị Jabra #02', 'Loa', 'LOA-002', 'HOAT_DONG', 'Kho tầng 1', 'Kết nối USB, Bluetooth', @ngay_tao, @ngay_tao),
(19, 'Loa kéo JBL #01', 'Loa', 'LOA-003', 'HU_HONG', 'Kho tầng 2', 'Hỏng nguồn', @ngay_tao, @ngay_tao),
(20, 'Webcam Logitech C930 #01', 'Webcam', 'WC-001', 'HOAT_DONG', 'Kho tầng 3', 'Full HD', @ngay_tao, @ngay_tao),
(21, 'Webcam Logitech C930 #02', 'Webcam', 'WC-002', 'HOAT_DONG', 'Kho tầng 3', 'Full HD', @ngay_tao, @ngay_tao),
(22, 'Webcam Logitech Rally #01', 'Webcam', 'WC-003', 'HOAT_DONG', 'Kho tầng 3', '4K, góc rộng', @ngay_tao, @ngay_tao);

-- 6. HAN_CHE_DAT_PHONG
INSERT INTO han_che_dat_phong (ma_nguoi_dung, ma_phong, ly_do, ngay_tao) VALUES
(9, 7, 'Phòng họp Ban Giám đốc, chỉ cấp quản lý được đặt', @ngay_tao),
(12, 7, 'Phòng họp Ban Giám đốc, chỉ cấp quản lý được đặt', @ngay_tao),
(13, 7, 'Phòng họp Ban Giám đốc, chỉ cấp quản lý được đặt', @ngay_tao),
(12, 9, 'Nhiều lần đặt hội trường nhưng không sử dụng', @ngay_tao),
(8, 8, 'Trả phòng đào tạo trễ giờ nhiều lần', @ngay_tao);

COMMIT;
