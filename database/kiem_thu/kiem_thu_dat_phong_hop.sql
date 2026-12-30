-- ==========================================
-- US39.3 - KIEM THU SP DAT PHONG HOP + DAT KEM THIET BI
-- Chay sau sp_dat_phong_hop.sql va sp_dat_thiet_bi.sql, tren du lieu mau US37.
-- Chay ca file. Result 1: tung ca, cot ket_qua phai la DAT.
--               Result 2: tong ket. Result 3: du lieu CA01 da ghi.
-- Cuoc hop thu co tieu de bat dau bang [KT39], cuoi file tu xoa het. Chay lai nhieu lan duoc.
-- ==========================================

SET NAMES utf8mb4;
USE quan_ly_lich_hop;
SET @safe_cu = @@SQL_SAFE_UPDATES;
SET SQL_SAFE_UPDATES = 0;

-- @d = ngay cua cuoc hop 64: phong 3 co nguoi dat 08:45-10:15 va 10:15-11:45, may 1 dung 09:00-10:00
-- @x = ngay chua co cuoc hop nao
SELECT DATE(thoi_gian_bat_dau) INTO @d FROM cuoc_hop WHERE ma_cuoc_hop = 64;
SET @x = @d + INTERVAL 21 DAY;

DROP PROCEDURE IF EXISTS kt39_don_dep;
DROP PROCEDURE IF EXISTS kt39_dat_phong;
DROP PROCEDURE IF EXISTS kt39_dat_thiet_bi;
DROP TEMPORARY TABLE IF EXISTS kt39_ket_qua;

CREATE TEMPORARY TABLE kt39_ket_qua (
    ca        VARCHAR(5) PRIMARY KEY,
    noi_dung  VARCHAR(200),
    mong_doi  VARCHAR(100),
    thuc_te   VARCHAR(100),
    ket_qua   VARCHAR(3),
    chi_tiet  TEXT
);

DELIMITER $$
-- Xoa cac cuoc hop thu
CREATE PROCEDURE kt39_don_dep()
BEGIN
    DELETE t FROM dat_thiet_bi  t JOIN cuoc_hop c ON c.ma_cuoc_hop = t.ma_cuoc_hop WHERE c.tieu_de LIKE '[KT39]%';
    DELETE t FROM dat_phong     t JOIN cuoc_hop c ON c.ma_cuoc_hop = t.ma_cuoc_hop WHERE c.tieu_de LIKE '[KT39]%';
    DELETE t FROM thong_bao     t JOIN cuoc_hop c ON c.ma_cuoc_hop = t.ma_cuoc_hop WHERE c.tieu_de LIKE '[KT39]%';
    DELETE t FROM nguoi_tham_du t JOIN cuoc_hop c ON c.ma_cuoc_hop = t.ma_cuoc_hop WHERE c.tieu_de LIKE '[KT39]%';
    DELETE FROM cuoc_hop WHERE tieu_de LIKE '[KT39]%';
END$$

-- Goi sp_dat_phong_hop, bat loi, dem so dong 4 bang truoc va sau
-- p_mong_doi: ma loi (DP..) hoac 'cuoc_hop/nguoi_tham_du/dat_phong/thong_bao' = so dong phai them
CREATE PROCEDURE kt39_dat_phong(
    p_ca VARCHAR(5), p_mo_ta VARCHAR(200), p_mong_doi VARCHAR(100), p_canh_bao BOOLEAN,
    p_nguoi INT, p_td VARCHAR(255), p_bd DATETIME, p_kt DATETIME, p_moi JSON,
    p_phong INT, p_nhan DATETIME, p_tra DATETIME)
BEGIN
    DECLARE v_msg TEXT; DECLARE v_cb TEXT; DECLARE v_ma INT;
    DECLARE a INT; DECLARE b INT; DECLARE c INT; DECLARE d INT;
    DECLARE v_dem VARCHAR(50); DECLARE v_thuc VARCHAR(100); DECLARE v_ok BOOLEAN;
    DECLARE CONTINUE HANDLER FOR SQLEXCEPTION GET DIAGNOSTICS CONDITION 1 v_msg = MESSAGE_TEXT;

    SELECT COUNT(*) INTO a FROM cuoc_hop;  SELECT COUNT(*) INTO b FROM nguoi_tham_du;
    SELECT COUNT(*) INTO c FROM dat_phong; SELECT COUNT(*) INTO d FROM thong_bao;
    CALL sp_dat_phong_hop(p_nguoi, p_td, NULL, p_bd, p_kt, p_moi, p_phong, p_nhan, p_tra, v_ma, v_cb);
    SET v_dem = CONCAT_WS('/', (SELECT COUNT(*) FROM cuoc_hop) - a,  (SELECT COUNT(*) FROM nguoi_tham_du) - b,
                               (SELECT COUNT(*) FROM dat_phong) - c, (SELECT COUNT(*) FROM thong_bao) - d);

    IF v_msg IS NULL THEN
        SET v_thuc = v_dem;
        SET v_ok = v_dem = p_mong_doi AND (v_cb IS NOT NULL) = p_canh_bao
               AND EXISTS (SELECT 1 FROM cuoc_hop ch JOIN nguoi_tham_du n ON n.ma_cuoc_hop = ch.ma_cuoc_hop
                           WHERE ch.ma_cuoc_hop = v_ma AND ch.trang_thai = 'DA_LEN_LICH' AND ch.ma_qr_checkin IS NOT NULL
                             AND n.ma_nguoi_dung = p_nguoi AND n.vai_tro_hop = 'NGUOI_CHU_TRI');
    ELSE
        SET v_thuc = LEFT(v_msg, 4);
        SET v_ok = v_thuc = p_mong_doi AND v_dem = '0/0/0/0';   -- loi thi khong bang nao duoc them dong
    END IF;
    SET @kt39_ma = v_ma;
    INSERT INTO kt39_ket_qua VALUES (p_ca, p_mo_ta, p_mong_doi, v_thuc, IF(v_ok, 'DAT', 'LOI'),
        COALESCE(v_msg, CONCAT('Cảnh báo: ', v_cb), 'Không có cảnh báo'));
END$$

-- Goi sp_dat_thiet_bi. p_mong_doi: ma loi (TB..) hoac so dong dat_thiet_bi phai them
CREATE PROCEDURE kt39_dat_thiet_bi(
    p_ca VARCHAR(5), p_mo_ta VARCHAR(200), p_mong_doi VARCHAR(100),
    p_nguoi INT, p_cuoc_hop INT, p_ds JSON)
BEGIN
    DECLARE v_msg TEXT; DECLARE a INT; DECLARE v_them INT; DECLARE v_thuc VARCHAR(100);
    DECLARE CONTINUE HANDLER FOR SQLEXCEPTION GET DIAGNOSTICS CONDITION 1 v_msg = MESSAGE_TEXT;

    SELECT COUNT(*) INTO a FROM dat_thiet_bi;
    CALL sp_dat_thiet_bi(p_nguoi, p_cuoc_hop, p_ds, NULL);
    SELECT COUNT(*) - a INTO v_them FROM dat_thiet_bi;
    SET v_thuc = IF(v_msg IS NULL, v_them, LEFT(v_msg, 4));
    INSERT INTO kt39_ket_qua VALUES (p_ca, p_mo_ta, p_mong_doi, v_thuc,
        IF(v_thuc = p_mong_doi AND (v_msg IS NULL OR v_them = 0), 'DAT', 'LOI'),
        COALESCE(v_msg, CONCAT('Thêm ', v_them, ' dòng dat_thiet_bi')));
END$$
DELIMITER ;

CALL kt39_don_dep();

-- ===== DAT PHONG HOP: THANH CONG (so dong them: cuoc_hop/nguoi_tham_du/dat_phong/thong_bao) =====
CALL kt39_dat_phong('CA01', 'Có đặt phòng, mời 3 người', '1/4/1/3', FALSE,
     4, '[KT39] Họp có phòng', TIMESTAMP(@x, '09:00:00'), TIMESTAMP(@x, '10:00:00'), '[15, 16, 17]',
     3, TIMESTAMP(@x, '08:45:00'), TIMESTAMP(@x, '10:15:00'));
SET @m1 = @kt39_ma;
CALL kt39_dat_phong('CA02', 'Không đặt phòng', '1/2/0/1', FALSE,
     4, '[KT39] Họp thử', TIMESTAMP(@x, '14:00:00'), TIMESTAMP(@x, '15:00:00'), '[15]',
     NULL, NULL, NULL);
SET @m2 = @kt39_ma;
CALL kt39_dat_phong('CA03', 'Không mời ai', '1/1/1/0', FALSE,
     5, '[KT39] Họp thử', TIMESTAMP(@x, '09:00:00'), TIMESTAMP(@x, '10:00:00'), NULL,
     1, TIMESTAMP(@x, '09:00:00'), TIMESTAMP(@x, '10:00:00'));
CALL kt39_dat_phong('CA04', 'Người tham dự trùng lịch: có cảnh báo, vẫn tạo', '1/2/1/1', TRUE,
     5, '[KT39] Họp thử', TIMESTAMP(@d, '09:30:00'), TIMESTAMP(@d, '10:30:00'), '[15]',
     1, TIMESTAMP(@d, '09:15:00'), TIMESTAMP(@d, '10:45:00'));
SET @m4 = @kt39_ma;
CALL kt39_dat_phong('CA05', 'Trả phòng đúng lúc lượt sau nhận phòng', '1/2/1/1', FALSE,
     6, '[KT39] Họp thử', TIMESTAMP(@d, '07:30:00'), TIMESTAMP(@d, '08:30:00'), '[20]',
     3, TIMESTAMP(@d, '07:15:00'), TIMESTAMP(@d, '08:45:00'));
CALL kt39_dat_phong('CA06', 'Vừa đủ 4 chỗ; mã lặp lại và mã người tạo chỉ tính 1 lần', '1/4/1/3', FALSE,
     4, '[KT39] Họp thử', TIMESTAMP(@x, '16:00:00'), TIMESTAMP(@x, '17:00:00'), '[15, 15, 16, 17, 4]',
     1, TIMESTAMP(@x, '16:00:00'), TIMESTAMP(@x, '17:00:00'));
CALL kt39_dat_phong('CA07', 'Khung giờ có lượt đặt đã hủy', '1/2/1/1', FALSE,
     6, '[KT39] Họp thử', TIMESTAMP(@d + INTERVAL 3 DAY, '09:00:00'), TIMESTAMP(@d + INTERVAL 3 DAY, '10:00:00'), '[20]',
     4, TIMESTAMP(@d + INTERVAL 3 DAY, '08:45:00'), TIMESTAMP(@d + INTERVAL 3 DAY, '10:15:00'));
CALL kt39_dat_phong('CA08', 'Quản trị viên tạo cuộc họp', '1/2/1/1', FALSE,
     1, '[KT39] Họp thử', TIMESTAMP(@d, '10:00:00'), TIMESTAMP(@d, '11:00:00'), '[21]',
     2, TIMESTAMP(@d, '09:45:00'), TIMESTAMP(@d, '11:15:00'));
SET @m8 = @kt39_ma;

-- ===== DAT PHONG HOP: BI TU CHOI (khong bang nao duoc them dong) =====
CALL kt39_dat_phong('CA09', 'Thiếu tiêu đề', 'DP01', FALSE,
     4, '', TIMESTAMP(@x, '09:00:00'), TIMESTAMP(@x, '10:00:00'), '[15]',
     NULL, NULL, NULL);
CALL kt39_dat_phong('CA10', 'Giờ kết thúc bằng giờ bắt đầu', 'DP02', FALSE,
     4, '[KT39] Họp thử', TIMESTAMP(@x, '09:00:00'), TIMESTAMP(@x, '09:00:00'), '[15]',
     NULL, NULL, NULL);
CALL kt39_dat_phong('CA11', 'Người tạo chỉ là Người tham dự', 'DP03', FALSE,
     20, '[KT39] Họp thử', TIMESTAMP(@x, '09:00:00'), TIMESTAMP(@x, '10:00:00'), '[15]',
     NULL, NULL, NULL);
CALL kt39_dat_phong('CA12', 'Người tạo bị khóa tài khoản', 'DP03', FALSE,
     14, '[KT39] Họp thử', TIMESTAMP(@x, '09:00:00'), TIMESTAMP(@x, '10:00:00'), '[15]',
     NULL, NULL, NULL);
CALL kt39_dat_phong('CA13', 'Mời mã người dùng không có thật', 'DP04', FALSE,
     4, '[KT39] Họp thử', TIMESTAMP(@x, '09:00:00'), TIMESTAMP(@x, '10:00:00'), '[15, 999]',
     NULL, NULL, NULL);
CALL kt39_dat_phong('CA14', 'Mời người bị khóa tài khoản', 'DP05', FALSE,
     4, '[KT39] Họp thử', TIMESTAMP(@x, '09:00:00'), TIMESTAMP(@x, '10:00:00'), '[15, 32]',
     NULL, NULL, NULL);
CALL kt39_dat_phong('CA15', 'Chọn phòng nhưng thiếu giờ trả', 'DP06', FALSE,
     4, '[KT39] Họp thử', TIMESTAMP(@x, '09:00:00'), TIMESTAMP(@x, '10:00:00'), '[15]',
     5, TIMESTAMP(@x, '09:00:00'), NULL);
CALL kt39_dat_phong('CA16', 'Người đặt bị hạn chế phòng 7', 'DP07', FALSE,
     9, '[KT39] Họp thử', TIMESTAMP(@x, '09:00:00'), TIMESTAMP(@x, '10:00:00'), '[15]',
     7, TIMESTAMP(@x, '09:00:00'), TIMESTAMP(@x, '10:00:00'));
CALL kt39_dat_phong('CA17', 'Phòng đang bảo trì', 'DP08', FALSE,
     4, '[KT39] Họp thử', TIMESTAMP(@x, '09:00:00'), TIMESTAMP(@x, '10:00:00'), '[15]',
     10, TIMESTAMP(@x, '09:00:00'), TIMESTAMP(@x, '10:00:00'));
CALL kt39_dat_phong('CA18', 'Phòng ngừng sử dụng', 'DP08', FALSE,
     4, '[KT39] Họp thử', TIMESTAMP(@x, '09:00:00'), TIMESTAMP(@x, '10:00:00'), '[15]',
     12, TIMESTAMP(@x, '09:00:00'), TIMESTAMP(@x, '10:00:00'));
CALL kt39_dat_phong('CA19', 'Phòng 4 chỗ, họp 5 người (tính cả người tạo)', 'DP09', FALSE,
     4, '[KT39] Họp thử', TIMESTAMP(@x, '11:00:00'), TIMESTAMP(@x, '12:00:00'), '[15, 16, 17, 18]',
     1, TIMESTAMP(@x, '11:00:00'), TIMESTAMP(@x, '12:00:00'));
CALL kt39_dat_phong('CA20', 'Trùng 1 phút với lượt đặt khác', 'DP10', FALSE,
     6, '[KT39] Họp thử', TIMESTAMP(@d, '07:30:00'), TIMESTAMP(@d, '08:30:00'), '[20]',
     3, TIMESTAMP(@d, '07:15:00'), TIMESTAMP(@d, '08:46:00'));
CALL kt39_dat_phong('CA21', 'Giờ trả phòng trước giờ nhận', 'DP11', FALSE,
     4, '[KT39] Họp thử', TIMESTAMP(@x, '09:00:00'), TIMESTAMP(@x, '10:00:00'), '[15]',
     5, TIMESTAMP(@x, '10:00:00'), TIMESTAMP(@x, '09:00:00'));
CALL kt39_dat_phong('CA22', 'Nhận phòng sau khi họp đã bắt đầu', 'DP12', FALSE,
     4, '[KT39] Họp thử', TIMESTAMP(@x, '09:00:00'), TIMESTAMP(@x, '10:00:00'), '[15]',
     5, TIMESTAMP(@x, '09:15:00'), TIMESTAMP(@x, '10:00:00'));
CALL kt39_dat_phong('CA23', 'Trả phòng trước khi họp kết thúc', 'DP12', FALSE,
     4, '[KT39] Họp thử', TIMESTAMP(@x, '09:00:00'), TIMESTAMP(@x, '10:00:00'), '[15]',
     5, TIMESTAMP(@x, '09:00:00'), TIMESTAMP(@x, '09:45:00'));
CALL kt39_dat_phong('CA24', 'Vừa bị hạn chế vừa trùng giờ: báo hạn chế trước', 'DP07', FALSE,
     12, '[KT39] Họp thử', TIMESTAMP(@d + INTERVAL 7 DAY, '10:00:00'), TIMESTAMP(@d + INTERVAL 7 DAY, '11:00:00'), '[15]',
     9, TIMESTAMP(@d + INTERVAL 7 DAY, '09:45:00'), TIMESTAMP(@d + INTERVAL 7 DAY, '11:15:00'));

-- ===== DAT KEM THIET BI =====
-- @m1: cuoc hop CA01 | @m2: CA02, khong co phong | @m4: CA04, trung gio cuoc hop 64 | @m8: CA08, bat dau dung luc cuoc hop 64 ket thuc
CALL kt39_dat_thiet_bi('CA25', 'Đặt 2 máy trống', '2', 4, @m1, '[2, 6]');
CALL kt39_dat_thiet_bi('CA26', 'Mã máy lặp lại chỉ ghi 1 lần', '1', 4, @m1, '[5, 5]');
CALL kt39_dat_thiet_bi('CA27', 'Máy 1 vừa hết giờ ở cuộc họp trước', '1', 1, @m8, '[1]');
CALL kt39_dat_thiet_bi('CA28', 'Chưa chọn máy nào', 'TB01', 4, @m1, '[]');
CALL kt39_dat_thiet_bi('CA29', 'Không phải người tạo cuộc họp', 'TB02', 5, @m1, '[7]');
CALL kt39_dat_thiet_bi('CA30', 'Cuộc họp đã hủy', 'TB02', 9, 76, '[7]');
CALL kt39_dat_thiet_bi('CA31', 'Cuộc họp chưa đặt phòng', 'TB03', 4, @m2, '[7]');
CALL kt39_dat_thiet_bi('CA32', 'Mã thiết bị không có thật', 'TB04', 4, @m1, '[7, 999]');
CALL kt39_dat_thiet_bi('CA33', '1 máy tốt + 1 máy bảo trì: không đặt máy nào', 'TB05', 4, @m1, '[7, 4]');
CALL kt39_dat_thiet_bi('CA34', 'Máy hư hỏng', 'TB05', 4, @m1, '[9]');
CALL kt39_dat_thiet_bi('CA35', 'Máy đã đặt cho chính cuộc họp này', 'TB06', 4, @m1, '[7, 2]');
CALL kt39_dat_thiet_bi('CA36', '1 máy trống + 1 máy trùng giờ: không đặt máy nào', 'TB07', 5, @m4, '[7, 1]');

-- ===== KET QUA =====
SELECT * FROM kt39_ket_qua ORDER BY ca;
SELECT COUNT(*) AS tong_so_ca, SUM(ket_qua = 'DAT') AS dat, SUM(ket_qua <> 'DAT') AS loi FROM kt39_ket_qua;

SELECT ch.ma_cuoc_hop, ch.tieu_de, ch.trang_thai, ch.ma_qr_checkin,
       nd.ho_ten, ntd.vai_tro_hop, ntd.trang_thai_phan_hoi,
       ph.ten_phong, dp.thoi_gian_nhan_phong, dp.thoi_gian_tra_phong, dp.trang_thai AS trang_thai_dat_phong,
       tb.loai_thong_bao, tb.noi_dung
FROM cuoc_hop ch
JOIN nguoi_tham_du ntd ON ntd.ma_cuoc_hop = ch.ma_cuoc_hop
JOIN nguoi_dung nd     ON nd.ma_nguoi_dung = ntd.ma_nguoi_dung
JOIN dat_phong dp      ON dp.ma_cuoc_hop = ch.ma_cuoc_hop
JOIN phong_hop ph      ON ph.ma_phong = dp.ma_phong
LEFT JOIN thong_bao tb ON tb.ma_cuoc_hop = ch.ma_cuoc_hop AND tb.ma_nguoi_nhan = ntd.ma_nguoi_dung
WHERE ch.ma_cuoc_hop = @m1
ORDER BY ntd.ma_nguoi_dung;

-- ===== DON DEP: tra du lieu mau ve nhu cu =====
CALL kt39_don_dep();
DROP PROCEDURE kt39_don_dep;
DROP PROCEDURE kt39_dat_phong;
DROP PROCEDURE kt39_dat_thiet_bi;
DROP TEMPORARY TABLE kt39_ket_qua;
SET SQL_SAFE_UPDATES = @safe_cu;
