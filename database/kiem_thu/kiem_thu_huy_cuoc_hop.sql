-- ==========================================
-- US40.3 - KIEM THU HUY CUOC HOP + EVENT TRANG THAI
-- Chay sau du lieu mau US37, 2 file sp_ cua US39, sp_huy_cuoc_hop.sql, event_trang_thai_cuoc_hop.sql.
-- Dang nhap root (co tao trigger tam de gia loi giua chung). Chay ca file.
-- Result 1: tung ca, cot ket_qua phai la DAT.  Result 2: tong ket.
-- Result 3: cuoc hop CA01 sau khi huy.
-- Cuoc hop thu co tieu de bat dau bang [KT40], cuoi file tu xoa het. Chay lai nhieu lan duoc.
-- Luu y: phan Event cap nhat luon trang thai cac cuoc hop mau da toi gio, giong khi Event tu chay.
-- ==========================================

SET NAMES utf8mb4;
USE quan_ly_lich_hop;
SET @safe_cu = @@SQL_SAFE_UPDATES;
SET SQL_SAFE_UPDATES = 0;

DROP TRIGGER IF EXISTS kt40_gia_loi;
DROP PROCEDURE IF EXISTS kt40_don_dep;
DROP PROCEDURE IF EXISTS kt40_tao;
DROP PROCEDURE IF EXISTS kt40_huy;
DROP PROCEDURE IF EXISTS kt40_dat_lai;
DROP PROCEDURE IF EXISTS kt40_event;
DROP TEMPORARY TABLE IF EXISTS kt40_ket_qua;

CREATE TEMPORARY TABLE kt40_ket_qua (
    ca        VARCHAR(5) PRIMARY KEY,
    noi_dung  VARCHAR(200),
    mong_doi  VARCHAR(100),
    thuc_te   VARCHAR(100),
    ket_qua   VARCHAR(3),
    chi_tiet  TEXT
);

DELIMITER $$
CREATE PROCEDURE kt40_don_dep()
BEGIN
    DELETE t FROM dat_thiet_bi  t JOIN cuoc_hop c ON c.ma_cuoc_hop = t.ma_cuoc_hop WHERE c.tieu_de LIKE '[KT40]%';
    DELETE t FROM dat_phong     t JOIN cuoc_hop c ON c.ma_cuoc_hop = t.ma_cuoc_hop WHERE c.tieu_de LIKE '[KT40]%';
    DELETE t FROM thong_bao     t JOIN cuoc_hop c ON c.ma_cuoc_hop = t.ma_cuoc_hop WHERE c.tieu_de LIKE '[KT40]%';
    DELETE t FROM nguoi_tham_du t JOIN cuoc_hop c ON c.ma_cuoc_hop = t.ma_cuoc_hop WHERE c.tieu_de LIKE '[KT40]%';
    DELETE FROM cuoc_hop WHERE tieu_de LIKE '[KT40]%';
END$$

-- Tao cuoc hop thu: nguoi tao 4; tham du 4, 15, 16 va 17 (da tu choi)
CREATE PROCEDURE kt40_tao(
    OUT p_ma INT, p_td VARCHAR(255), p_bd DATETIME, p_kt DATETIME, p_tt VARCHAR(20),
    p_phong INT, p_may INT, p_checkin DATETIME)
BEGIN
    INSERT INTO cuoc_hop (ma_nguoi_tao, tieu_de, thoi_gian_bat_dau, thoi_gian_ket_thuc, trang_thai, ly_do_huy)
    VALUES (4, CONCAT('[KT40] ', p_td), p_bd, p_kt, p_tt, IF(p_tt = 'DA_HUY', 'Lý do cũ', NULL));
    SET p_ma = LAST_INSERT_ID();
    INSERT INTO nguoi_tham_du (ma_cuoc_hop, ma_nguoi_dung, vai_tro_hop, trang_thai_phan_hoi, thoi_gian_checkin) VALUES
    (p_ma, 4, 'NGUOI_CHU_TRI', 'DONG_Y', p_checkin), (p_ma, 15, 'THANH_VIEN', 'DONG_Y', NULL),
    (p_ma, 16, 'THANH_VIEN', 'CHO_XAC_NHAN', NULL),  (p_ma, 17, 'THANH_VIEN', 'TU_CHOI', NULL);
    IF p_phong IS NOT NULL THEN
        INSERT INTO dat_phong (ma_cuoc_hop, ma_phong, ma_nguoi_dat, thoi_gian_nhan_phong, thoi_gian_tra_phong)
        VALUES (p_ma, p_phong, 4, p_bd, p_kt);
    END IF;
    IF p_may IS NOT NULL THEN
        INSERT INTO dat_thiet_bi (ma_cuoc_hop, ma_thiet_bi) VALUES (p_ma, p_may);
    END IF;
END$$

-- Goi sp_huy_cuoc_hop, bat loi, so sanh truoc va sau
-- p_mong_doi: ma loi, hoac 'trang thai/so phong con giu/so may con giu/so thong bao HUY_HOP'
CREATE PROCEDURE kt40_huy(
    p_ca VARCHAR(5), p_mo_ta VARCHAR(200), p_mong_doi VARCHAR(100),
    p_nguoi INT, p_ma INT, p_ly_do VARCHAR(500))
BEGIN
    DECLARE v_msg TEXT; DECLARE v_truoc TEXT; DECLARE v_sau TEXT; DECLARE v_thuc VARCHAR(100);
    DECLARE v_lan INT DEFAULT 1;
    DECLARE CONTINUE HANDLER FOR SQLEXCEPTION GET DIAGNOSTICS CONDITION 1 v_msg = MESSAGE_TEXT;

    WHILE v_lan <= 2 DO
        SET v_sau = COALESCE((
            SELECT CONCAT_WS('/', ch.trang_thai,
                (SELECT COUNT(*) FROM dat_phong    WHERE ma_cuoc_hop = p_ma AND trang_thai = 'DA_DAT'),
                (SELECT COUNT(*) FROM dat_thiet_bi WHERE ma_cuoc_hop = p_ma AND trang_thai IN ('DA_DAT', 'DANG_SU_DUNG')),
                (SELECT COUNT(*) FROM thong_bao    WHERE ma_cuoc_hop = p_ma AND loai_thong_bao = 'HUY_HOP'),
                COALESCE(ch.ly_do_huy, '-'))
            FROM cuoc_hop ch WHERE ch.ma_cuoc_hop = p_ma), 'khong co');
        IF v_lan = 1 THEN
            SET v_truoc = v_sau;
            CALL sp_huy_cuoc_hop(p_nguoi, p_ma, p_ly_do);
        END IF;
        SET v_lan = v_lan + 1;
    END WHILE;

    IF v_msg IS NULL THEN
        SET v_thuc = SUBSTRING_INDEX(v_sau, '/', 4);
        INSERT INTO kt40_ket_qua VALUES (p_ca, p_mo_ta, p_mong_doi, v_thuc,
            IF(v_thuc = p_mong_doi AND v_sau = CONCAT(v_thuc, '/', TRIM(p_ly_do)), 'DAT', 'LOI'), CONCAT('Lý do: ', TRIM(p_ly_do)));
    ELSE
        SET v_thuc = SUBSTRING_INDEX(v_msg, ':', 1);
        INSERT INTO kt40_ket_qua VALUES (p_ca, p_mo_ta, p_mong_doi, v_thuc,
            IF(v_thuc = p_mong_doi AND v_truoc = v_sau, 'DAT', 'LOI'),
            CONCAT(v_msg, IF(v_truoc = v_sau, ' | dữ liệu giữ nguyên', ' | DỮ LIỆU BỊ ĐỔI')));
    END IF;
END$$

-- Dat lai dung phong, dung may, dung gio cua cuoc hop vua huy
CREATE PROCEDURE kt40_dat_lai(p_ca VARCHAR(5), p_mo_ta VARCHAR(200), p_bd DATETIME, p_kt DATETIME, p_phong INT, p_may INT)
BEGIN
    DECLARE v_msg TEXT; DECLARE v_ma INT; DECLARE v_cb TEXT;
    DECLARE CONTINUE HANDLER FOR SQLEXCEPTION GET DIAGNOSTICS CONDITION 1 v_msg = MESSAGE_TEXT;
    CALL sp_dat_phong_hop(5, '[KT40] Đặt lại', NULL, p_bd, p_kt, '[20]', p_phong, p_bd, p_kt, v_ma, v_cb);
    CALL sp_dat_thiet_bi(5, v_ma, JSON_ARRAY(p_may), NULL);
    INSERT INTO kt40_ket_qua VALUES (p_ca, p_mo_ta, 'Đặt được', IF(v_msg IS NULL, 'Đặt được', LEFT(v_msg, 100)),
        IF(v_msg IS NULL, 'DAT', 'LOI'), NULL);
END$$

CREATE PROCEDURE kt40_event(p_ca VARCHAR(5), p_mo_ta VARCHAR(200), p_mong_doi VARCHAR(100), p_ma INT)
BEGIN
    DECLARE v_thuc VARCHAR(100);
    SELECT trang_thai INTO v_thuc FROM cuoc_hop WHERE ma_cuoc_hop = p_ma;
    INSERT INTO kt40_ket_qua VALUES (p_ca, p_mo_ta, p_mong_doi, v_thuc, IF(v_thuc = p_mong_doi, 'DAT', 'LOI'), NULL);
END$$

-- Gia loi giua chung: buoc cuoi (ghi thong bao) bi loi voi cuoc hop ten "Loi giua chung"
CREATE TRIGGER kt40_gia_loi BEFORE INSERT ON thong_bao FOR EACH ROW
BEGIN
    IF NEW.tieu_de = 'Hủy cuộc họp: [KT40] Lỗi giữa chừng' THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'GIALOI: lỗi giả khi ghi thông báo';
    END IF;
END$$
DELIMITER ;

CALL kt40_don_dep();

SET @n  = NOW();
SET @bd = TIMESTAMP(CURDATE() + INTERVAL 60 DAY, '09:00:00');
SET @kt = TIMESTAMP(CURDATE() + INTERVAL 60 DAY, '10:00:00');

-- ===== PHAN 1: HUY CUOC HOP =====
CALL kt40_tao(@m1, 'Có phòng, có máy',  @bd, @kt, 'DA_LEN_LICH', 3, 2, NULL);
CALL kt40_tao(@m2, 'Không có phòng',    @bd, @kt, 'DA_LEN_LICH', NULL, NULL, NULL);
CALL kt40_tao(@m3, 'Lỗi giữa chừng',    @bd, @kt, 'DA_LEN_LICH', 5, 5, NULL);
CALL kt40_tao(@m4, 'Đang diễn ra',      @n - INTERVAL 10 MINUTE, @n + INTERVAL 50 MINUTE, 'DANG_DIEN_RA', 5, 5, @n - INTERVAL 5 MINUTE);
CALL kt40_tao(@m5, 'Đã hoàn thành',     @n - INTERVAL 3 HOUR, @n - INTERVAL 2 HOUR, 'HOAN_THANH', 5, NULL, NULL);
CALL kt40_tao(@m6, 'Đã tới giờ, chưa đổi trạng thái', @n - INTERVAL 1 MINUTE, @n + INTERVAL 1 HOUR, 'DA_LEN_LICH', 5, NULL, NULL);
CALL kt40_tao(@m7, 'Từng hủy phòng, đã trả máy', @bd, @kt, 'DA_LEN_LICH', 4, 6, NULL);
INSERT INTO dat_phong (ma_cuoc_hop, ma_phong, ma_nguoi_dat, thoi_gian_nhan_phong, thoi_gian_tra_phong, trang_thai, ly_do_huy)
VALUES (@m7, 1, 4, @bd, @kt, 'DA_HUY', 'Đổi phòng');
INSERT INTO dat_thiet_bi (ma_cuoc_hop, ma_thiet_bi, trang_thai) VALUES (@m7, 7, 'DA_TRA');

CALL kt40_huy('CA01', 'Hủy hợp lệ: trả phòng, trả máy, 4 thông báo', 'DA_HUY/0/0/4', 4, @m1, '  Giám đốc bận  ');
CALL kt40_dat_lai('CA02', 'Đặt lại đúng phòng, máy, giờ vừa hủy', @bd, @kt, 3, 2);
CALL kt40_huy('CA03', 'Hủy cuộc họp không có phòng', 'DA_HUY/0/0/4', 4, @m2, 'Dời lịch');
CALL kt40_huy('CA04', 'Cuộc họp đã hủy trước đó', 'CH02', 4, @m1, 'Hủy lần 2');
CALL kt40_huy('CA05', 'Người tham dự hủy, không phải người tạo', 'CH01', 15, @m3, 'Thử hủy');
CALL kt40_huy('CA06', 'Quản trị viên hủy, không phải người tạo', 'CH01', 1, @m3, 'Thử hủy');
CALL kt40_huy('CA07', 'Cuộc họp đang diễn ra', 'CH02', 4, @m4, 'Thử hủy');
CALL kt40_huy('CA08', 'Cuộc họp đã hoàn thành', 'CH02', 4, @m5, 'Thử hủy');
CALL kt40_huy('CA09', 'Đã tới giờ họp, trạng thái chưa kịp đổi', 'CH03', 4, @m6, 'Thử hủy');
CALL kt40_huy('CA10', 'Không nhập lý do (NULL)', 'CH04', 4, @m3, NULL);
CALL kt40_huy('CA11', 'Lý do chỉ có khoảng trắng', 'CH04', 4, @m3, '   ');
CALL kt40_huy('CA12', 'Mã cuộc họp không có thật', 'DL02', 4, 999999, 'Thử hủy');
CALL kt40_huy('CA13', 'Lỗi giữa chừng: ROLLBACK, cuộc họp, phòng, máy giữ nguyên', 'GIALOI', 4, @m3, 'Thử hủy');
CALL kt40_huy('CA14', 'Lý do dài đúng 500 ký tự', 'DA_HUY/0/0/4', 4, @m7, REPEAT('ă', 500));
INSERT INTO kt40_ket_qua
SELECT 'CA15', 'Lượt phòng hủy từ trước giữ lý do cũ, máy đã trả giữ nguyên', 'Đổi phòng/DA_TRA', t.x,
       IF(t.x = 'Đổi phòng/DA_TRA', 'DAT', 'LOI'), NULL
FROM (SELECT CONCAT((SELECT ly_do_huy  FROM dat_phong    WHERE ma_cuoc_hop = @m7 AND ma_phong = 1), '/',
                    (SELECT trang_thai FROM dat_thiet_bi WHERE ma_cuoc_hop = @m7 AND ma_thiet_bi = 7)) AS x) t;

-- ===== PHAN 2: EVENT TRANG THAI (goi thang phan viec cua Event) =====
CALL kt40_tao(@e1, 'Event 1', @n - INTERVAL 5 MINUTE,  @n + INTERVAL 55 MINUTE, 'DA_LEN_LICH', 5, NULL, @n - INTERVAL 2 MINUTE);
CALL kt40_tao(@e2, 'Event 2', @n - INTERVAL 5 MINUTE,  @n + INTERVAL 55 MINUTE, 'DA_LEN_LICH', 5, NULL, NULL);
CALL kt40_tao(@e3, 'Event 3', @n - INTERVAL 70 MINUTE, @n - INTERVAL 10 MINUTE, 'DANG_DIEN_RA', 5, NULL, @n - INTERVAL 65 MINUTE);
CALL kt40_tao(@e4, 'Event 4', @n - INTERVAL 70 MINUTE, @n - INTERVAL 10 MINUTE, 'DA_LEN_LICH', NULL, NULL, NULL);
CALL kt40_tao(@e5, 'Event 5', @n - INTERVAL 70 MINUTE, @n - INTERVAL 10 MINUTE, 'DA_HUY', NULL, NULL, NULL);
CALL kt40_tao(@e6, 'Event 6', @bd, @kt, 'DA_LEN_LICH', NULL, NULL, NULL);
CALL kt40_tao(@e7, 'Event 7', @n - INTERVAL 16 MINUTE, @n - INTERVAL 1 MINUTE, 'DA_LEN_LICH', 5, NULL, NULL);
CALL kt40_tao(@e8, 'Event 8', @n - INTERVAL 26 MINUTE, @n - INTERVAL 11 MINUTE, 'DA_LEN_LICH', 5, NULL, NULL);
CALL kt40_tao(@e9, 'Event 9', @n - INTERVAL 70 MINUTE, @n + INTERVAL 10 MINUTE, 'HOAN_THANH', NULL, NULL, @n - INTERVAL 65 MINUTE);

CALL sp_cap_nhat_trang_thai_cuoc_hop();

CALL kt40_event('CA16', 'Tới giờ, có người check-in', 'DANG_DIEN_RA', @e1);
CALL kt40_event('CA17', 'Tới giờ, chưa ai check-in: giữ nguyên', 'DA_LEN_LICH', @e2);
CALL kt40_event('CA18', 'Đang diễn ra, đã qua giờ kết thúc', 'HOAN_THANH', @e3);
CALL kt40_event('CA19', 'Đã lên lịch, qua giờ kết thúc', 'HOAN_THANH', @e4);
CALL kt40_event('CA20', 'Cuộc họp đã hủy không bị đổi', 'DA_HUY', @e5);
CALL kt40_event('CA21', 'Chưa tới giờ: giữ nguyên', 'DA_LEN_LICH', @e6);
CALL kt40_event('CA22', 'Họp 15 phút, không ai đến: chờ Event giải phóng phòng', 'DA_LEN_LICH', @e7);
CALL kt40_event('CA23', 'Như CA22 nhưng đã quá 25 phút: không chờ nữa', 'HOAN_THANH', @e8);
CALL kt40_event('CA24', 'Đã hoàn thành không chuyển ngược', 'HOAN_THANH', @e9);

-- ===== KET QUA =====
SELECT * FROM kt40_ket_qua ORDER BY ca;
SELECT COUNT(*) AS tong_so_ca, SUM(ket_qua = 'DAT') AS dat, SUM(ket_qua <> 'DAT') AS loi FROM kt40_ket_qua;

SELECT ch.ma_cuoc_hop, ch.tieu_de, ch.trang_thai, ch.ly_do_huy,
       dp.trang_thai AS trang_thai_phong, dp.ly_do_huy AS ly_do_huy_phong, dtb.trang_thai AS trang_thai_may,
       nd.ho_ten AS nguoi_nhan, tb.loai_thong_bao, tb.noi_dung
FROM cuoc_hop ch
JOIN dat_phong dp     ON dp.ma_cuoc_hop = ch.ma_cuoc_hop
JOIN dat_thiet_bi dtb ON dtb.ma_cuoc_hop = ch.ma_cuoc_hop
JOIN thong_bao tb     ON tb.ma_cuoc_hop = ch.ma_cuoc_hop
JOIN nguoi_dung nd    ON nd.ma_nguoi_dung = tb.ma_nguoi_nhan
WHERE ch.ma_cuoc_hop = @m1
ORDER BY tb.ma_nguoi_nhan;

-- ===== DON DEP =====
CALL kt40_don_dep();
DROP TRIGGER kt40_gia_loi;
DROP PROCEDURE kt40_don_dep;
DROP PROCEDURE kt40_tao;
DROP PROCEDURE kt40_huy;
DROP PROCEDURE kt40_dat_lai;
DROP PROCEDURE kt40_event;
DROP TEMPORARY TABLE kt40_ket_qua;
SET SQL_SAFE_UPDATES = @safe_cu;
