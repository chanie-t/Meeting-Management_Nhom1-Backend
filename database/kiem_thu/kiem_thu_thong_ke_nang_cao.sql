-- ==========================================
-- NM3.5 - KIEM THU SO LIEU THONG KE NANG CAO
-- Chay sau du lieu mau US37 va 4 file: view_ty_le_su_dung_phong.sql, gio_cao_diem.sql,
-- phong_sai_co.sql, ty_le_no_show.sql. Chay ca file.
-- Result 1: tung ca, cot ket_qua phai la DAT.  Result 2: tong ket.
-- CA01-CA18: 10 cuoc hop thu trong thang 03/2020, so mong doi da dem tay (bang o duoi).
-- CA19-CA24: tren du lieu mau, tinh lai truc tiep tu bang goc roi so voi View.
-- Du lieu thu nam trong 1 Transaction, cuoi file ROLLBACK nen khong de lai dong nao. Chay lai nhieu lan duoc.
-- ==========================================

SET NAMES utf8mb4;
USE quan_ly_lich_hop;

DROP PROCEDURE IF EXISTS kt3_ghi;
DROP PROCEDURE IF EXISTS kt3_tao;
DROP TEMPORARY TABLE IF EXISTS kt3_ket_qua;

-- MEMORY: khong bi ROLLBACK xoa mat ket qua
CREATE TEMPORARY TABLE kt3_ket_qua (
    ca       VARCHAR(5) PRIMARY KEY,
    noi_dung VARCHAR(200),
    mong_doi VARCHAR(200),
    thuc_te  VARCHAR(200),
    ket_qua  VARCHAR(3)
) ENGINE = MEMORY;

DELIMITER $$
CREATE PROCEDURE kt3_ghi(p_ca VARCHAR(5), p_nd VARCHAR(200), p_md VARCHAR(200), p_tt VARCHAR(200))
BEGIN
    INSERT INTO kt3_ket_qua VALUES (p_ca, p_nd, p_md, p_tt, IF(p_md <=> p_tt, 'DAT', 'LOI'));
END$$

-- Tao 1 cuoc hop 3 nguoi (4 la nguoi tao, 15, 16 tu choi) va 1 luot dat phong.
-- Co ly do huy thi luot dat phong la DA_HUY
CREATE PROCEDURE kt3_tao(p_bd DATETIME, p_kt DATETIME, p_tt VARCHAR(20), p_phong INT, p_nhan DATETIME, p_tra DATETIME, p_ly_do VARCHAR(100))
BEGIN
    DECLARE v_ma INT;
    INSERT INTO cuoc_hop (ma_nguoi_tao, tieu_de, thoi_gian_bat_dau, thoi_gian_ket_thuc, trang_thai, ly_do_huy)
    VALUES (4, '[KT3]', p_bd, p_kt, p_tt, IF(p_tt = 'DA_HUY', p_ly_do, NULL));
    SET v_ma = LAST_INSERT_ID();
    INSERT INTO nguoi_tham_du (ma_cuoc_hop, ma_nguoi_dung, vai_tro_hop, trang_thai_phan_hoi, thoi_gian_checkin) VALUES
    (v_ma, 4,  'NGUOI_CHU_TRI', 'DONG_Y',  IF(p_ly_do IS NULL, p_bd, NULL)),
    (v_ma, 15, 'THANH_VIEN',    'DONG_Y',  NULL),
    (v_ma, 16, 'THANH_VIEN',    'TU_CHOI', NULL);
    INSERT INTO dat_phong (ma_cuoc_hop, ma_phong, ma_nguoi_dat, thoi_gian_nhan_phong, thoi_gian_tra_phong, trang_thai, ly_do_huy)
    VALUES (v_ma, p_phong, 4, p_nhan, p_tra, IF(p_ly_do IS NULL, 'DA_DAT', 'DA_HUY'), p_ly_do);
END$$
DELIMITER ;

START TRANSACTION;

-- Thang 03/2020 co 22 ngay lam viec = 209 gio hanh chinh. Moi cuoc hop 3 nguoi.
-- Hop | Gio hop           | Phong (suc chua) | Giu phong         | Gio hanh chinh | Ghi chu
-- 1   | T2 02/03 09-10    | 1 (4)            | 08:45-10:15       | 1,5            |
-- 2   | T3 03/03 17-18    | 1                | 16:45-18:15       | 0,75           | qua gio lam
-- 3   | T4 04/03 07-08    | 1                | 07:00-08:30       | 0,5            | truoc gio lam
-- 4   | T7 07/03 09-10    | 1                | 08:45-10:15       | 0              | cuoi tuan
-- 5   | T5 05/03 16-17    | 1                | 16:00-09:00 (T6)  | 1,5 + 1 = 2,5  | giu qua dem
-- 6   | T2 09/03 09-10    | 9 (50)           | 08:45-10:15       | 1,5            | sai co 6%
-- 7   | T2 09/03 09-10    | 1                | 08:45-10:15       | 1,5            | cung gio voi 6, nen goi y cho 6 la phong 2
-- 8   | T3 10/03 09-10    | 1                | da huy            | 0              | no-show, cuoc hop HOAN_THANH
-- 9   | T4 11/03 09-10    | 1                | da huy            | 0              | huy cuoc hop, khong phai no-show
-- 10  | T2 16/03 09:30-10 | 2 (6)            | 09:30-10:00       | 0,5            | dung 50%, khong tinh sai co
CALL kt3_tao('2020-03-02 09:00', '2020-03-02 10:00', 'HOAN_THANH', 1, '2020-03-02 08:45', '2020-03-02 10:15', NULL);
CALL kt3_tao('2020-03-03 17:00', '2020-03-03 18:00', 'HOAN_THANH', 1, '2020-03-03 16:45', '2020-03-03 18:15', NULL);
CALL kt3_tao('2020-03-04 07:00', '2020-03-04 08:00', 'HOAN_THANH', 1, '2020-03-04 07:00', '2020-03-04 08:30', NULL);
CALL kt3_tao('2020-03-07 09:00', '2020-03-07 10:00', 'HOAN_THANH', 1, '2020-03-07 08:45', '2020-03-07 10:15', NULL);
CALL kt3_tao('2020-03-05 16:00', '2020-03-05 17:00', 'HOAN_THANH', 1, '2020-03-05 16:00', '2020-03-06 09:00', NULL);
CALL kt3_tao('2020-03-09 09:00', '2020-03-09 10:00', 'HOAN_THANH', 9, '2020-03-09 08:45', '2020-03-09 10:15', NULL);
CALL kt3_tao('2020-03-09 09:00', '2020-03-09 10:00', 'HOAN_THANH', 1, '2020-03-09 08:45', '2020-03-09 10:15', NULL);
CALL kt3_tao('2020-03-10 09:00', '2020-03-10 10:00', 'HOAN_THANH', 1, '2020-03-10 08:45', '2020-03-10 10:15', 'TU_GIAI_PHONG: không check-in sau 15 phút');
CALL kt3_tao('2020-03-11 09:00', '2020-03-11 10:00', 'DA_HUY',     1, '2020-03-11 08:45', '2020-03-11 10:15', 'Trùng lịch');
CALL kt3_tao('2020-03-16 09:30', '2020-03-16 10:00', 'HOAN_THANH', 2, '2020-03-16 09:30', '2020-03-16 10:00', NULL);

-- ----- NM3.1 -----
CALL kt3_ghi('CA01', 'Tháng 03/2020 có 209 giờ hành chính, đủ mọi phòng',
    (SELECT CONCAT('209.0 | ', COUNT(*)) FROM phong_hop),
    (SELECT CONCAT(MAX(gio_hanh_chinh), ' | ', COUNT(*)) FROM v_ty_le_su_dung_phong WHERE thang = '2020-03' AND gio_hanh_chinh = 209));
CALL kt3_ghi('CA02', 'Phòng 1: cắt giờ sớm, giờ muộn, cuối tuần, qua đêm; bỏ lượt hủy: 1,5+0,75+0,5+0+2,5+1,5',
    '6.75', (SELECT gio_su_dung FROM v_ty_le_su_dung_phong WHERE thang = '2020-03' AND ma_phong = 1));
CALL kt3_ghi('CA03', 'Phòng 1: 6,75 / 209', '3.23',
    (SELECT ty_le_phan_tram FROM v_ty_le_su_dung_phong WHERE thang = '2020-03' AND ma_phong = 1));
CALL kt3_ghi('CA04', 'Phòng 9: 1,5 giờ; phòng 2: 0,5 giờ', '1.50 | 0.50',
    (SELECT GROUP_CONCAT(gio_su_dung ORDER BY ma_phong DESC SEPARATOR ' | ') FROM v_ty_le_su_dung_phong WHERE thang = '2020-03' AND ma_phong IN (2, 9)));
CALL kt3_ghi('CA05', 'Phòng 3 không ai đặt: vẫn hiện, bằng 0', '0.00 | 0.00',
    (SELECT CONCAT(gio_su_dung, ' | ', ty_le_phan_tram) FROM v_ty_le_su_dung_phong WHERE thang = '2020-03' AND ma_phong = 3));

-- ----- NM3.2 -----
CALL kt3_ghi('CA06', 'Thứ 2, khung 9h: cuộc họp 1, 6, 7 và 10 (bắt đầu 9:30)', '4',
    (SELECT so_cuoc_hop FROM v_gio_cao_diem WHERE thang = '2020-03' AND thu = 2 AND gio = 9));
CALL kt3_ghi('CA07', 'Thứ 4, khung 9h: cuộc họp 9 đã hủy, không đếm', '0',
    (SELECT COUNT(*) FROM v_gio_cao_diem WHERE thang = '2020-03' AND thu = 4 AND gio = 9));
CALL kt3_ghi('CA08', 'Thứ 3, khung 9h: cuộc họp 8 mất phòng nhưng không hủy, vẫn đếm', '1',
    (SELECT so_cuoc_hop FROM v_gio_cao_diem WHERE thang = '2020-03' AND thu = 3 AND gio = 9));
CALL kt3_ghi('CA09', 'Thứ 7, khung 9h: cuộc họp 4', '1',
    (SELECT so_cuoc_hop FROM v_gio_cao_diem WHERE thang = '2020-03' AND thu = 7 AND gio = 9));
CALL kt3_ghi('CA10', 'Cả tháng: 10 cuộc họp, bỏ 1 cuộc họp hủy', '9',
    (SELECT SUM(so_cuoc_hop) FROM v_gio_cao_diem WHERE thang = '2020-03'));

-- ----- NM3.3 -----
CALL kt3_ghi('CA11', 'Chỉ cuộc họp 6 là sai cỡ', '1',
    (SELECT COUNT(*) FROM v_phong_sai_co WHERE tieu_de = '[KT3]'));
CALL kt3_ghi('CA12', 'Cuộc họp 6: 3 người / 50 chỗ, 1 người có mặt', '3 | 50 | 6.0 | 1',
    (SELECT CONCAT_WS(' | ', so_nguoi, suc_chua, ty_le_lap_day, so_co_mat) FROM v_phong_sai_co WHERE tieu_de = '[KT3]'));
CALL kt3_ghi('CA13', 'Gợi ý cho cuộc họp 6: phòng 1 đang bận nên là phòng 2',
    (SELECT ten_phong FROM phong_hop WHERE ma_phong = 2),
    (SELECT phong_goi_y FROM v_phong_sai_co WHERE tieu_de = '[KT3]'));
INSERT INTO han_che_dat_phong (ma_nguoi_dung, ma_phong, ly_do) VALUES (4, 2, '[KT3]');
CALL kt3_ghi('CA14', 'Người đặt bị hạn chế phòng 2: gợi ý chuyển sang phòng 3',
    (SELECT ten_phong FROM phong_hop WHERE ma_phong = 3),
    (SELECT phong_goi_y FROM v_phong_sai_co WHERE tieu_de = '[KT3]'));
CALL kt3_ghi('CA15', 'Đúng 50% (3 người / 6 chỗ): không tính là sai cỡ', '0',
    (SELECT COUNT(*) FROM v_phong_sai_co WHERE tieu_de = '[KT3]' AND suc_chua = 6));

-- ----- NM3.4 -----
CALL kt3_ghi('CA16', 'Tháng 03/2020: 10 lượt đặt, 1 no-show', '10 | 1',
    (SELECT CONCAT(COUNT(*), ' | ', SUM(la_no_show)) FROM v_no_show WHERE thang = '2020-03'));
CALL kt3_ghi('CA17', 'Phòng 1: 1 / 8 lượt', '12.5',
    (SELECT ROUND(100 * SUM(la_no_show) / COUNT(*), 1) FROM v_no_show WHERE thang = '2020-03' AND ma_phong = 1));
CALL kt3_ghi('CA18', 'Lượt hủy vì lý do khác không phải no-show', '1',
    (SELECT COUNT(*) FROM v_no_show v JOIN dat_phong d USING (ma_dat_phong)
     WHERE v.thang = '2020-03' AND d.trang_thai = 'DA_HUY' AND v.la_no_show = 0));

ROLLBACK;

-- ----- Du lieu mau: tinh lai tu bang goc -----
CALL kt3_ghi('CA19', 'ROLLBACK: không còn cuộc họp thử nào', '0', (SELECT COUNT(*) FROM cuoc_hop WHERE tieu_de = '[KT3]'));
-- Du lieu mau thang 9-11 khong co luot nao ngoai gio hanh chinh, nen phai bang tong gio cong thang
CALL kt3_ghi('CA20', 'Tháng 9 – 11/2026: tổng giờ, cộng thẳng từ dat_phong',
    (SELECT ROUND(SUM(TIME_TO_SEC(TIMEDIFF(thoi_gian_tra_phong, thoi_gian_nhan_phong))) / 3600, 2) FROM dat_phong
     WHERE trang_thai = 'DA_DAT' AND thoi_gian_nhan_phong >= '2026-09-01' AND thoi_gian_nhan_phong < '2026-12-01'),
    (SELECT SUM(gio_su_dung) FROM v_ty_le_su_dung_phong WHERE thang BETWEEN '2026-09' AND '2026-11'));
CALL kt3_ghi('CA21', 'Giờ hành chính tháng 9, 10, 11/2026: 22, 22, 21 ngày × 9,5', '209.0 | 209.0 | 199.5',
    (SELECT GROUP_CONCAT(g ORDER BY thang SEPARATOR ' | ') FROM
        (SELECT thang, MAX(gio_hanh_chinh) AS g FROM v_ty_le_su_dung_phong WHERE thang BETWEEN '2026-09' AND '2026-11' GROUP BY thang) x));
CALL kt3_ghi('CA22', 'Giờ cao điểm: tổng mọi ô = số cuộc họp không hủy',
    (SELECT COUNT(*) FROM cuoc_hop WHERE trang_thai <> 'DA_HUY'), (SELECT SUM(so_cuoc_hop) FROM v_gio_cao_diem));
CALL kt3_ghi('CA23', 'Phòng sai cỡ: đếm lại từ dat_phong và nguoi_tham_du',
    (SELECT COUNT(*) FROM dat_phong d JOIN phong_hop p USING (ma_phong)
     WHERE d.trang_thai = 'DA_DAT' AND (SELECT COUNT(*) FROM nguoi_tham_du n WHERE n.ma_cuoc_hop = d.ma_cuoc_hop) / p.suc_chua < 0.5),
    (SELECT COUNT(*) FROM v_phong_sai_co));
CALL kt3_ghi('CA24', 'No-show: tổng lượt đặt | số lượt no-show',
    (SELECT CONCAT(COUNT(*), ' | ', COUNT(IF(LEFT(ly_do_huy, 13) = 'TU_GIAI_PHONG', 1, NULL))) FROM dat_phong),
    (SELECT CONCAT(COUNT(*), ' | ', SUM(la_no_show)) FROM v_no_show));

-- ===== KET QUA =====
SELECT * FROM kt3_ket_qua ORDER BY ca;
SELECT COUNT(*) AS tong_so_ca, SUM(ket_qua = 'DAT') AS dat, SUM(ket_qua <> 'DAT') AS loi FROM kt3_ket_qua;

DROP PROCEDURE kt3_ghi;
DROP PROCEDURE kt3_tao;
DROP TEMPORARY TABLE kt3_ket_qua;
