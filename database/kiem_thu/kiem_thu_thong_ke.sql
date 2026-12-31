-- ==========================================
-- US41.3 - KIEM THU SO LIEU THONG KE
-- Chay sau du lieu mau US37, view_su_dung_phong.sql, thong_ke_hop.sql, lich_hop_cua_toi.sql. Chay ca file.
-- Result 1: tung ca, cot ket_qua phai la DAT.  Result 2: tong ket.
-- CA01-CA18: 8 cuoc hop thu trong thang 03/2020, so mong doi da dem tay (bang o duoi).
-- CA19-CA25: tren du lieu mau, dem lai truc tiep tu bang goc roi so voi View.
-- Du lieu thu nam trong 1 Transaction, cuoi file ROLLBACK nen khong de lai dong nao. Chay lai nhieu lan duoc.
-- ==========================================

SET NAMES utf8mb4;
USE quan_ly_lich_hop;

DROP PROCEDURE IF EXISTS kt41_ghi;
DROP PROCEDURE IF EXISTS kt41_tao;
DROP PROCEDURE IF EXISTS kt41_loi;
DROP TEMPORARY TABLE IF EXISTS kt41_ket_qua;

-- MEMORY: khong bi ROLLBACK xoa mat ket qua
CREATE TEMPORARY TABLE kt41_ket_qua (
    ca       VARCHAR(5) PRIMARY KEY,
    noi_dung VARCHAR(200),
    mong_doi VARCHAR(200),
    thuc_te  VARCHAR(200),
    ket_qua  VARCHAR(3)
) ENGINE = MEMORY;

DELIMITER $$
CREATE PROCEDURE kt41_ghi(p_ca VARCHAR(5), p_nd VARCHAR(200), p_md VARCHAR(200), p_tt VARCHAR(200))
BEGIN
    INSERT INTO kt41_ket_qua VALUES (p_ca, p_nd, p_md, p_tt, IF(p_md <=> p_tt, 'DAT', 'LOI'));
END$$

-- Nguoi tao 4 (co mat neu p_co_mat >= 1), 15 (co mat neu p_co_mat = 2), 16 luon tu choi
CREATE PROCEDURE kt41_tao(OUT p_ma INT, p_bd DATETIME, p_kt DATETIME, p_tt VARCHAR(20), p_ly_do VARCHAR(100), p_co_mat INT)
BEGIN
    INSERT INTO cuoc_hop (ma_nguoi_tao, tieu_de, thoi_gian_bat_dau, thoi_gian_ket_thuc, trang_thai, ly_do_huy)
    VALUES (4, '[KT41]', p_bd, p_kt, p_tt, p_ly_do);
    SET p_ma = LAST_INSERT_ID();
    INSERT INTO nguoi_tham_du (ma_cuoc_hop, ma_nguoi_dung, vai_tro_hop, trang_thai_phan_hoi, thoi_gian_checkin) VALUES
    (p_ma, 4,  'NGUOI_CHU_TRI', 'DONG_Y',  IF(p_co_mat >= 1, p_bd, NULL)),
    (p_ma, 15, 'THANH_VIEN',    'DONG_Y',  IF(p_co_mat >= 2, p_bd, NULL)),
    (p_ma, 16, 'THANH_VIEN',    'TU_CHOI', NULL);
END$$

CREATE PROCEDURE kt41_loi(p_ca VARCHAR(5), p_nd VARCHAR(200), p_ma INT, p_tu DATE, p_den DATE)
BEGIN
    DECLARE v_loi TEXT DEFAULT 'Không báo lỗi';
    BEGIN
        DECLARE CONTINUE HANDLER FOR SQLSTATE '45000' GET DIAGNOSTICS CONDITION 1 v_loi = MESSAGE_TEXT;
        CALL sp_lich_hop_cua_toi(p_ma, p_tu, p_den);
    END;
    CALL kt41_ghi(p_ca, p_nd, 'DL01', LEFT(v_loi, 4));
END$$
DELIMITER ;

START TRANSACTION;

-- Cuoc hop | ngay gio               | trang thai | phong            | co mat / vang
-- 1        | 02/03 09-10            | HOAN_THANH | 1 (08:45-10:15)  | 2 / 0
-- 2        | 03/03 09-11            | HOAN_THANH | 1 (09:00-11:00)  | 1 / 1
-- 3        | 04/03 14-15            | HOAN_THANH | khong dat phong  | 0 / 2
-- 4        | 05/03 09-10            | DA_HUY     | 1 (da huy)       | khong tinh, ly do "Trùng lịch"
-- 5        | 06/03 09-10            | DA_HUY     | khong dat phong  | khong tinh, ly do "Trùng lịch"
-- 6        | 09/03 09-10            | HOAN_THANH | 1 huy, doi sang 2 (09:00-09:50) | 2 / 0
-- 7        | 10/03 23:00 - 11/03 01:00 | HOAN_THANH | 2 (23:00-01:00) | 2 / 0
-- 8        | 12/03 09-10            | DA_HUY     | 2 (da huy)       | khong tinh, ly do "Khách hoãn"
CALL kt41_tao(@h1, '2020-03-02 09:00', '2020-03-02 10:00', 'HOAN_THANH', NULL, 2);
CALL kt41_tao(@h2, '2020-03-03 09:00', '2020-03-03 11:00', 'HOAN_THANH', NULL, 1);
CALL kt41_tao(@h3, '2020-03-04 14:00', '2020-03-04 15:00', 'HOAN_THANH', NULL, 0);
CALL kt41_tao(@h4, '2020-03-05 09:00', '2020-03-05 10:00', 'DA_HUY', 'Trùng lịch', 0);
CALL kt41_tao(@h5, '2020-03-06 09:00', '2020-03-06 10:00', 'DA_HUY', 'Trùng lịch', 0);
CALL kt41_tao(@h6, '2020-03-09 09:00', '2020-03-09 10:00', 'HOAN_THANH', NULL, 2);
CALL kt41_tao(@h7, '2020-03-10 23:00', '2020-03-11 01:00', 'HOAN_THANH', NULL, 2);
CALL kt41_tao(@h8, '2020-03-12 09:00', '2020-03-12 10:00', 'DA_HUY', 'Khách hoãn', 0);
INSERT INTO dat_phong (ma_cuoc_hop, ma_phong, ma_nguoi_dat, thoi_gian_nhan_phong, thoi_gian_tra_phong, trang_thai, ly_do_huy) VALUES
(@h1, 1, 4, '2020-03-02 08:45', '2020-03-02 10:15', 'DA_DAT', NULL),
(@h2, 1, 4, '2020-03-03 09:00', '2020-03-03 11:00', 'DA_DAT', NULL),
(@h4, 1, 4, '2020-03-05 09:00', '2020-03-05 10:00', 'DA_HUY', 'Hủy cuộc họp: Trùng lịch'),
(@h6, 1, 4, '2020-03-09 09:00', '2020-03-09 10:00', 'DA_HUY', 'Đổi phòng'),
(@h6, 2, 4, '2020-03-09 09:00', '2020-03-09 09:50', 'DA_DAT', NULL),
(@h7, 2, 4, '2020-03-10 23:00', '2020-03-11 01:00', 'DA_DAT', NULL),
(@h8, 2, 4, '2020-03-12 09:00', '2020-03-12 10:00', 'DA_HUY', 'Hủy cuộc họp: Khách hoãn');

-- ===== US41.1 =====
CALL kt41_ghi('CA01', 'Phòng 1: 2 lượt, 1,5 + 2 giờ; lượt đã hủy không tính', '2 | 3.50',
    (SELECT CONCAT(so_luot_dat, ' | ', tong_gio_su_dung) FROM v_su_dung_phong WHERE thang = '2020-03' AND ma_phong = 1));
CALL kt41_ghi('CA02', 'Phòng 2: 50 phút + 2 giờ qua nửa đêm', '2 | 2.83',
    (SELECT CONCAT(so_luot_dat, ' | ', tong_gio_su_dung) FROM v_su_dung_phong WHERE thang = '2020-03' AND ma_phong = 2));
CALL kt41_ghi('CA03', 'Phòng 3 không ai đặt vẫn hiện, số lượt = 0', '0 | 0.00',
    (SELECT CONCAT(so_luot_dat, ' | ', tong_gio_su_dung) FROM v_su_dung_phong WHERE thang = '2020-03' AND ma_phong = 3));
CALL kt41_ghi('CA04', 'Trong tháng hiện đủ mọi phòng, mỗi phòng 1 dòng', (SELECT COUNT(*) FROM phong_hop),
    (SELECT COUNT(*) FROM v_su_dung_phong WHERE thang = '2020-03'));

-- ===== US41.2 =====
CALL kt41_ghi('CA05', 'Theo tháng: tổng | hủy | tỷ lệ hủy', '8 | 3 | 37.5',
    (SELECT CONCAT(COUNT(*), ' | ', SUM(bi_huy), ' | ', ROUND(100 * SUM(bi_huy) / COUNT(*), 1))
     FROM v_thong_ke_cuoc_hop WHERE thang = '2020-03'));
CALL kt41_ghi('CA06', 'Tham dự: có mặt | vắng | từ chối (bỏ cuộc họp đã hủy)', '7 | 3 | 5',
    (SELECT CONCAT(SUM(so_co_mat), ' | ', SUM(so_vang), ' | ', SUM(so_tu_choi)) FROM v_thong_ke_cuoc_hop WHERE thang = '2020-03'));
CALL kt41_ghi('CA07', 'Tỷ lệ tham dự = 7 / 10', '70.0',
    (SELECT ROUND(100 * SUM(so_co_mat) / NULLIF(SUM(so_co_mat + so_vang), 0), 1) FROM v_thong_ke_cuoc_hop WHERE thang = '2020-03'));
CALL kt41_ghi('CA08', 'Phòng ban lấy theo người tạo',
    (SELECT pb.ten_phong_ban FROM nguoi_dung nd JOIN phong_ban pb USING (ma_phong_ban) WHERE nd.ma_nguoi_dung = 4),
    (SELECT GROUP_CONCAT(DISTINCT ten_phong_ban) FROM v_thong_ke_cuoc_hop WHERE thang = '2020-03'));
CALL kt41_ghi('CA09', 'Phòng 1: 3 cuộc họp, 1 hủy', '3 | 1',
    (SELECT CONCAT(COUNT(*), ' | ', SUM(bi_huy)) FROM v_thong_ke_cuoc_hop WHERE thang = '2020-03' AND ma_phong = 1));
CALL kt41_ghi('CA10', 'Phòng 2: 3 cuộc họp, 1 hủy; cuộc họp đổi phòng chỉ tính phòng mới', '3 | 1',
    (SELECT CONCAT(COUNT(*), ' | ', SUM(bi_huy)) FROM v_thong_ke_cuoc_hop WHERE thang = '2020-03' AND ma_phong = 2));
CALL kt41_ghi('CA11', 'Không đặt phòng: vẫn được tính, 2 cuộc họp, 1 hủy', '2 | 1',
    (SELECT CONCAT(COUNT(*), ' | ', SUM(bi_huy)) FROM v_thong_ke_cuoc_hop WHERE thang = '2020-03' AND ten_phong = 'Không đặt phòng'));
CALL kt41_ghi('CA12', 'Lý do hủy hay gặp nhất', 'Trùng lịch x2',
    (SELECT CONCAT(ly_do_huy, ' x', COUNT(*)) FROM v_thong_ke_cuoc_hop WHERE thang = '2020-03' AND bi_huy
     GROUP BY ly_do_huy ORDER BY COUNT(*) DESC LIMIT 1));

-- ===== US41.4 =====
CALL kt41_ghi('CA13', 'Lịch cả tháng của người tạo: bỏ 3 cuộc họp đã hủy', CONCAT_WS(',', @h1, @h2, @h3, @h6, @h7),
    (SELECT GROUP_CONCAT(ma_cuoc_hop ORDER BY thoi_gian_bat_dau) FROM v_lich_hop_cua_toi
     WHERE ma_nguoi_dung = 4 AND thoi_gian_bat_dau < '2020-04-01' AND thoi_gian_ket_thuc > '2020-03-01'));
CALL kt41_ghi('CA14', 'Người đã từ chối không thấy cuộc họp nào', '0',
    (SELECT COUNT(*) FROM v_lich_hop_cua_toi WHERE ma_nguoi_dung = 16 AND thoi_gian_bat_dau < '2020-04-01'));
CALL kt41_ghi('CA15', 'Cuộc họp không đặt phòng vẫn hiện, tên phòng để trống', '1 | 1',
    (SELECT CONCAT(COUNT(*), ' | ', SUM(ten_phong IS NULL)) FROM v_lich_hop_cua_toi WHERE ma_nguoi_dung = 15 AND ma_cuoc_hop = @h3));
CALL kt41_ghi('CA16', 'Cuộc họp đổi phòng chỉ hiện 1 dòng', '1',
    (SELECT COUNT(*) FROM v_lich_hop_cua_toi WHERE ma_nguoi_dung = 4 AND ma_cuoc_hop = @h6));
CALL kt41_loi('CA17', 'Đến ngày trước từ ngày: báo lỗi', 4, '2020-03-02', '2020-03-01');
CALL kt41_loi('CA18', 'Thiếu ngày: báo lỗi', 4, NULL, '2020-03-01');

ROLLBACK;

-- ===== DU LIEU MAU: dem lai tu bang goc =====
CALL kt41_ghi('CA19', 'Tổng lượt DA_DAT', (SELECT COUNT(*) FROM dat_phong WHERE trang_thai = 'DA_DAT'),
    (SELECT SUM(so_luot_dat) FROM v_su_dung_phong));
CALL kt41_ghi('CA20', 'Phòng 1 tháng 09/2026: số lượt | số phút',
    (SELECT CONCAT(COUNT(*), ' | ', COALESCE(SUM(TIME_TO_SEC(TIMEDIFF(thoi_gian_tra_phong, thoi_gian_nhan_phong))) DIV 60, 0))
     FROM dat_phong WHERE ma_phong = 1 AND trang_thai = 'DA_DAT'
       AND thoi_gian_nhan_phong >= '2026-09-01' AND thoi_gian_nhan_phong < '2026-10-01'),
    (SELECT CONCAT(so_luot_dat, ' | ', ROUND(tong_gio_su_dung * 60)) FROM v_su_dung_phong WHERE thang = '2026-09' AND ma_phong = 1));
CALL kt41_ghi('CA21', 'Mỗi cuộc họp đúng 1 dòng, không nhân đôi', (SELECT CONCAT(COUNT(*), ' | ', COUNT(*)) FROM cuoc_hop),
    (SELECT CONCAT(COUNT(*), ' | ', COUNT(DISTINCT ma_cuoc_hop)) FROM v_thong_ke_cuoc_hop));
CALL kt41_ghi('CA22', 'Tháng 10/2026: tổng | hủy',
    (SELECT CONCAT(COUNT(*), ' | ', COUNT(IF(trang_thai = 'DA_HUY', 1, NULL))) FROM cuoc_hop
     WHERE thoi_gian_bat_dau >= '2026-10-01' AND thoi_gian_bat_dau < '2026-11-01'),
    (SELECT CONCAT(COUNT(*), ' | ', SUM(bi_huy)) FROM v_thong_ke_cuoc_hop WHERE thang = '2026-10'));
CALL kt41_ghi('CA23', 'Tổng lượt có mặt ở cuộc họp đã hoàn thành',
    (SELECT COUNT(*) FROM nguoi_tham_du n JOIN cuoc_hop c USING (ma_cuoc_hop)
     WHERE c.trang_thai = 'HOAN_THANH' AND n.thoi_gian_checkin IS NOT NULL AND n.trang_thai_phan_hoi <> 'TU_CHOI'),
    (SELECT SUM(so_co_mat) FROM v_thong_ke_cuoc_hop));
CALL kt41_ghi('CA24', 'Không đặt phòng: đếm cuộc họp chưa từng có lượt đặt',
    (SELECT COUNT(*) FROM cuoc_hop c WHERE NOT EXISTS (SELECT 1 FROM dat_phong d WHERE d.ma_cuoc_hop = c.ma_cuoc_hop)),
    (SELECT COUNT(*) FROM v_thong_ke_cuoc_hop WHERE ma_phong IS NULL));
CALL kt41_ghi('CA25', 'Lịch của người dùng 15: đủ số cuộc họp, không trùng dòng',
    (SELECT CONCAT(COUNT(*), ' | ', COUNT(*)) FROM cuoc_hop c WHERE c.trang_thai <> 'DA_HUY' AND EXISTS
        (SELECT 1 FROM nguoi_tham_du n WHERE n.ma_cuoc_hop = c.ma_cuoc_hop AND n.ma_nguoi_dung = 15 AND n.trang_thai_phan_hoi <> 'TU_CHOI')),
    (SELECT CONCAT(COUNT(*), ' | ', COUNT(DISTINCT ma_cuoc_hop)) FROM v_lich_hop_cua_toi WHERE ma_nguoi_dung = 15));

-- ===== KET QUA =====
SELECT * FROM kt41_ket_qua ORDER BY ca;
SELECT COUNT(*) AS tong_so_ca, SUM(ket_qua = 'DAT') AS dat, SUM(ket_qua <> 'DAT') AS loi FROM kt41_ket_qua;

DROP PROCEDURE kt41_ghi;
DROP PROCEDURE kt41_tao;
DROP PROCEDURE kt41_loi;
DROP TEMPORARY TABLE kt41_ket_qua;
