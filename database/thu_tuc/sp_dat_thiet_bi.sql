-- ==========================================
-- US39.5 - SP DAT KEM THIET BI (UC22, UC24, RB32)
-- Dat nhieu may cho cuoc hop da co phong: dat duoc het hoac khong dat may nao.
-- Chay sau du lieu mau US37. Chay lai nhieu lan duoc.
-- File nay chi tao procedure, khong them du lieu.
-- ==========================================

SET NAMES utf8mb4;
USE quan_ly_lich_hop;

DROP PROCEDURE IF EXISTS sp_dat_thiet_bi;

DELIMITER $$
CREATE PROCEDURE sp_dat_thiet_bi(
    IN p_ma_nguoi_dat INT,
    IN p_ma_cuoc_hop  INT,
    IN p_ds_thiet_bi  JSON,          -- vi du '[1, 6]'
    IN p_ghi_chu      VARCHAR(500)   -- NULL neu khong co
)
MODIFIES SQL DATA
BEGIN
    DECLARE v_ma_tb      INT;
    DECLARE v_khoa       INT;
    DECLARE v_nguoi_tao  INT;
    DECLARE v_trang_thai VARCHAR(20);
    DECLARE v_bat_dau    DATETIME;
    DECLARE v_ket_thuc   DATETIME;
    DECLARE v_ten        VARCHAR(255);
    DECLARE v_loi        VARCHAR(128);

    DECLARE EXIT HANDLER FOR SQLEXCEPTION
    BEGIN
        ROLLBACK;
        RESIGNAL;
    END;

    START TRANSACTION;

    -- TB01 (UC22 - 4a)
    IF p_ds_thiet_bi IS NULL OR JSON_TYPE(p_ds_thiet_bi) <> 'ARRAY' OR JSON_LENGTH(p_ds_thiet_bi) = 0 THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'TB01: Vui lòng chọn ít nhất một thiết bị cần đặt';
    END IF;

    -- Khoa cuoc hop, roi khoa tung may theo ma tang dan (tranh 2 nguoi khoa cheo nhau).
    -- Khoa het truoc, kiem tra sau.
    SELECT ma_nguoi_tao, trang_thai, thoi_gian_bat_dau, thoi_gian_ket_thuc
    INTO v_nguoi_tao, v_trang_thai, v_bat_dau, v_ket_thuc
    FROM cuoc_hop
    WHERE ma_cuoc_hop = p_ma_cuoc_hop
    FOR UPDATE;

    SET v_ma_tb = (SELECT MIN(ds.ma) FROM JSON_TABLE(p_ds_thiet_bi, '$[*]' COLUMNS (ma INT PATH '$')) ds);
    WHILE v_ma_tb IS NOT NULL DO
        SELECT COUNT(*) INTO v_khoa FROM thiet_bi WHERE ma_thiet_bi = v_ma_tb FOR UPDATE;
        SET v_ma_tb = (SELECT MIN(ds.ma)
                       FROM JSON_TABLE(p_ds_thiet_bi, '$[*]' COLUMNS (ma INT PATH '$')) ds
                       WHERE ds.ma > v_ma_tb);
    END WHILE;

    -- TB02 (UC22 - 2a): dung nguoi tao, con quyen, cuoc hop DA_LEN_LICH
    IF v_nguoi_tao IS NULL OR p_ma_nguoi_dat IS NULL
       OR v_nguoi_tao <> p_ma_nguoi_dat OR v_trang_thai <> 'DA_LEN_LICH'
       OR NOT EXISTS (
            SELECT 1
            FROM nguoi_dung nd
            JOIN vai_tro vt ON vt.ma_vai_tro = nd.ma_vai_tro
            WHERE nd.ma_nguoi_dung = p_ma_nguoi_dat
              AND nd.trang_thai = 1
              AND vt.trang_thai = 1
              AND vt.ten_vai_tro IN ('ADMIN', 'NGUOI_DAT_LICH')
       ) THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'TB02: Chỉ người tạo cuộc họp mới được đặt kèm thiết bị cho cuộc họp đang ở trạng thái Đã lên lịch';
    END IF;

    -- TB03: UC22 mo rong tu UC15 nen cuoc hop phai dang giu phong
    IF NOT EXISTS (SELECT 1 FROM dat_phong
                   WHERE ma_cuoc_hop = p_ma_cuoc_hop AND trang_thai = 'DA_DAT') THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'TB03: Cuộc họp chưa đặt phòng nên chưa thể đặt kèm thiết bị';
    END IF;

    -- TB04: ma thiet bi khong co that
    IF EXISTS (
        SELECT 1
        FROM JSON_TABLE(p_ds_thiet_bi, '$[*]' COLUMNS (ma INT PATH '$')) ds
        LEFT JOIN thiet_bi tb ON tb.ma_thiet_bi = ds.ma
        WHERE tb.ma_thiet_bi IS NULL
    ) THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'TB04: Danh sách thiết bị không hợp lệ';
    END IF;

    -- TB05 (UC22 - 5a): may BAO_TRI hoac HU_HONG
    SET v_ten = (
        SELECT MIN(tb.ten_thiet_bi)
        FROM JSON_TABLE(p_ds_thiet_bi, '$[*]' COLUMNS (ma INT PATH '$')) ds
        JOIN thiet_bi tb ON tb.ma_thiet_bi = ds.ma
        WHERE tb.trang_thai <> 'HOAT_DONG'
    );
    IF v_ten IS NOT NULL THEN
        SET v_loi = LEFT(CONCAT('TB05: Thiết bị ', v_ten, ' hiện đang bảo trì/hư hỏng, không thể đặt'), 128);
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = v_loi;
    END IF;

    -- TB06 (UC22 - 5b): may da dat cho chinh cuoc hop nay
    SET v_ten = (
        SELECT MIN(tb.ten_thiet_bi)
        FROM JSON_TABLE(p_ds_thiet_bi, '$[*]' COLUMNS (ma INT PATH '$')) ds
        JOIN thiet_bi tb      ON tb.ma_thiet_bi = ds.ma
        JOIN dat_thiet_bi dtb ON dtb.ma_thiet_bi = tb.ma_thiet_bi
        WHERE dtb.ma_cuoc_hop = p_ma_cuoc_hop
          AND dtb.trang_thai IN ('DA_DAT', 'DANG_SU_DUNG')
    );
    IF v_ten IS NOT NULL THEN
        SET v_loi = LEFT(CONCAT('TB06: Thiết bị ', v_ten, ' đã được đặt cho chính cuộc họp này'), 128);
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = v_loi;
    END IF;

    -- TB07 (UC22 - 5b): may trung gio voi cuoc hop khac chua huy, so theo GIO HOP
    SET v_ten = (
        SELECT MIN(tb.ten_thiet_bi)
        FROM JSON_TABLE(p_ds_thiet_bi, '$[*]' COLUMNS (ma INT PATH '$')) ds
        JOIN thiet_bi tb      ON tb.ma_thiet_bi = ds.ma
        JOIN dat_thiet_bi dtb ON dtb.ma_thiet_bi = tb.ma_thiet_bi
        JOIN cuoc_hop ch      ON ch.ma_cuoc_hop = dtb.ma_cuoc_hop
        WHERE dtb.ma_cuoc_hop <> p_ma_cuoc_hop
          AND dtb.trang_thai IN ('DA_DAT', 'DANG_SU_DUNG')
          AND ch.trang_thai <> 'DA_HUY'
          AND v_bat_dau  < ch.thoi_gian_ket_thuc
          AND v_ket_thuc > ch.thoi_gian_bat_dau
    );
    IF v_ten IS NOT NULL THEN
        SET v_loi = LEFT(CONCAT('TB07: Thiết bị ', v_ten, ' đã được đặt trong khung giờ này. Vui lòng chọn thiết bị khác'), 128);
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = v_loi;
    END IF;

    -- Moi may 1 dong; ma lap lai trong danh sach chi ghi 1 lan
    INSERT INTO dat_thiet_bi (ma_cuoc_hop, ma_thiet_bi, trang_thai, ghi_chu)
    SELECT DISTINCT p_ma_cuoc_hop, ds.ma, 'DA_DAT', p_ghi_chu
    FROM JSON_TABLE(p_ds_thiet_bi, '$[*]' COLUMNS (ma INT PATH '$')) ds;

    COMMIT;
END$$
DELIMITER ;
