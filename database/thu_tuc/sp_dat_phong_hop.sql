-- ==========================================
-- US39.2 + US39.4 - SP DAT PHONG HOP (UC01, UC05, UC15)
-- Tao cuoc hop, moi nguoi tham du, dat phong neu can: ghi het hoac khong ghi gi.
-- Chay sau du lieu mau US37. Chay lai nhieu lan duoc.
-- File nay chi tao procedure, khong them du lieu.
-- ==========================================

SET NAMES utf8mb4;
USE quan_ly_lich_hop;

DROP PROCEDURE IF EXISTS sp_dat_phong_hop;

DELIMITER $$
CREATE PROCEDURE sp_dat_phong_hop(
    IN  p_ma_nguoi_tao INT,
    IN  p_tieu_de      VARCHAR(255),
    IN  p_noi_dung     TEXT,
    IN  p_bat_dau      DATETIME,
    IN  p_ket_thuc     DATETIME,
    IN  p_ds_nguoi_moi JSON,          -- vi du '[15, 16, 17]'; NULL neu khong moi ai
    IN  p_ma_phong     INT,           -- NULL neu cuoc hop khong can phong
    IN  p_gio_nhan     DATETIME,      -- NULL neu cuoc hop khong can phong
    IN  p_gio_tra      DATETIME,      -- NULL neu cuoc hop khong can phong
    OUT p_ma_cuoc_hop  INT,
    OUT p_canh_bao     TEXT           -- ai bi trung lich, gio nao; NULL neu khong ai trung
)
MODIFIES SQL DATA
BEGIN
    DECLARE v_co_phong      BOOLEAN DEFAULT FALSE;
    DECLARE v_trang_thai    VARCHAR(20);
    DECLARE v_suc_chua      INT;
    DECLARE v_so_nguoi      INT;
    DECLARE v_ma_moi        INT;
    DECLARE v_ten           VARCHAR(100);
    DECLARE v_ly_do         VARCHAR(500);
    DECLARE v_loi           VARCHAR(128);

    -- Loi bat ky (SIGNAL ben duoi hoac loi MySQL): huy toan bo roi bao lai dung loi do
    DECLARE EXIT HANDLER FOR SQLEXCEPTION
    BEGIN
        ROLLBACK;
        RESIGNAL;
    END;

    SET p_ma_cuoc_hop = NULL;
    SET p_canh_bao = NULL;
    SET p_ds_nguoi_moi = COALESCE(p_ds_nguoi_moi, JSON_ARRAY());
    SET v_co_phong = (p_ma_phong IS NOT NULL OR p_gio_nhan IS NOT NULL OR p_gio_tra IS NOT NULL);

    -- ===== US39.2: PHAN KIEM TRA =====
    START TRANSACTION;

    -- Khoa dong phong truoc moi cau SELECT khac: nguoi dat sau phai cho nguoi dat truoc xong
    IF p_ma_phong IS NOT NULL THEN
        SELECT trang_thai, suc_chua INTO v_trang_thai, v_suc_chua
        FROM phong_hop
        WHERE ma_phong = p_ma_phong
        FOR UPDATE;
    END IF;

    -- DP01 (UC01 - 5a)
    IF p_tieu_de IS NULL OR TRIM(p_tieu_de) = '' OR p_bat_dau IS NULL OR p_ket_thuc IS NULL THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'DP01: Vui lòng nhập đầy đủ tiêu đề, giờ bắt đầu và giờ kết thúc';
    END IF;

    -- DP02 (UC01 - 5b, RB08)
    IF p_ket_thuc <= p_bat_dau THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'DP02: Giờ kết thúc phải lớn hơn giờ bắt đầu. Vui lòng điều chỉnh lại thời gian';
    END IF;

    -- DP03 (RB31): tai khoan hoat dong, vai tro ADMIN hoac NGUOI_DAT_LICH dang su dung
    IF NOT EXISTS (
        SELECT 1
        FROM nguoi_dung nd
        JOIN vai_tro vt ON vt.ma_vai_tro = nd.ma_vai_tro
        WHERE nd.ma_nguoi_dung = p_ma_nguoi_tao
          AND nd.trang_thai = 1
          AND vt.trang_thai = 1
          AND vt.ten_vai_tro IN ('ADMIN', 'NGUOI_DAT_LICH')
    ) THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'DP03: Tài khoản không có quyền tạo lịch họp và đặt phòng';
    END IF;

    -- DP04: danh sach moi phai la mang JSON gom cac ma nguoi dung co that
    IF JSON_TYPE(p_ds_nguoi_moi) <> 'ARRAY' OR EXISTS (
        SELECT 1
        FROM JSON_TABLE(p_ds_nguoi_moi, '$[*]' COLUMNS (ma INT PATH '$')) ds
        LEFT JOIN nguoi_dung nd ON nd.ma_nguoi_dung = ds.ma
        WHERE nd.ma_nguoi_dung IS NULL
    ) THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'DP04: Danh sách người tham dự không hợp lệ';
    END IF;

    -- DP05 (UC05 - 4b): khong moi tai khoan da khoa
    SET v_ten = (
        SELECT MIN(nd.ho_ten)
        FROM JSON_TABLE(p_ds_nguoi_moi, '$[*]' COLUMNS (ma INT PATH '$')) ds
        JOIN nguoi_dung nd ON nd.ma_nguoi_dung = ds.ma
        WHERE nd.trang_thai = 0
    );
    IF v_ten IS NOT NULL THEN
        SET v_loi = LEFT(CONCAT('DP05: Tài khoản ', v_ten, ' đang ngừng hoạt động, không thể mời họp'), 128);
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = v_loi;
    END IF;

    IF v_co_phong THEN
        -- DP06 (UC15 - 3b): da dat phong thi phai du phong, gio nhan, gio tra
        IF p_ma_phong IS NULL OR p_gio_nhan IS NULL OR p_gio_tra IS NULL THEN
            SIGNAL SQLSTATE '45000'
                SET MESSAGE_TEXT = 'DP06: Vui lòng chọn phòng họp và nhập đầy đủ thời gian nhận – trả phòng';
        END IF;

        -- DP07 (UC15 - 4a, RB31): nguoi nay bi han che dat phong nay
        IF EXISTS (SELECT 1 FROM han_che_dat_phong
                   WHERE ma_nguoi_dung = p_ma_nguoi_tao AND ma_phong = p_ma_phong) THEN
            SET v_ly_do = (SELECT ly_do FROM han_che_dat_phong
                           WHERE ma_nguoi_dung = p_ma_nguoi_tao AND ma_phong = p_ma_phong);
            SET v_loi = LEFT(CONCAT('DP07: Bạn không được phép đặt phòng họp này',
                                    IF(v_ly_do IS NULL, '', CONCAT('. Lý do: ', v_ly_do))), 128);
            SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = v_loi;
        END IF;

        -- DP08 (UC15 - 5a, RB22)
        IF v_trang_thai IS NULL THEN
            SIGNAL SQLSTATE '45000'
                SET MESSAGE_TEXT = 'DP08: Phòng họp không tồn tại';
        END IF;
        IF v_trang_thai <> 'HOAT_DONG' THEN
            SIGNAL SQLSTATE '45000'
                SET MESSAGE_TEXT = 'DP08: Phòng họp hiện đang bảo trì hoặc ngừng sử dụng, không thể đặt';
        END IF;

        -- DP09 (UC15 - 5b, RB30): nguoi tao + nguoi duoc moi, moi nguoi tinh 1 lan
        SET v_so_nguoi = 1 + (
            SELECT COUNT(DISTINCT ds.ma)
            FROM JSON_TABLE(p_ds_nguoi_moi, '$[*]' COLUMNS (ma INT PATH '$')) ds
            WHERE ds.ma <> p_ma_nguoi_tao
        );
        IF v_suc_chua < v_so_nguoi THEN
            SIGNAL SQLSTATE '45000'
                SET MESSAGE_TEXT = 'DP09: Sức chứa phòng họp không đủ cho số lượng người tham dự của cuộc họp';
        END IF;

        -- DP10 (UC15 - 6a, RB28): tra phong dung luc luot sau nhan thi khong tinh trung
        IF EXISTS (
            SELECT 1
            FROM dat_phong dp
            WHERE dp.ma_phong = p_ma_phong
              AND dp.trang_thai = 'DA_DAT'
              AND p_gio_nhan < dp.thoi_gian_tra_phong
              AND p_gio_tra  > dp.thoi_gian_nhan_phong
        ) THEN
            SIGNAL SQLSTATE '45000'
                SET MESSAGE_TEXT = 'DP10: Phòng họp đã được đặt trong khung giờ này. Vui lòng chọn phòng hoặc khung giờ khác';
        END IF;

        -- DP11 (UC15 - 7a, RB09)
        IF p_gio_tra <= p_gio_nhan THEN
            SIGNAL SQLSTATE '45000'
                SET MESSAGE_TEXT = 'DP11: Thời gian trả phòng phải lớn hơn thời gian nhận phòng';
        END IF;

        -- DP12 (UC15 - 7b, RB29)
        IF p_gio_nhan > p_bat_dau OR p_gio_tra < p_ket_thuc THEN
            SIGNAL SQLSTATE '45000'
                SET MESSAGE_TEXT = 'DP12: Thời gian nhận – trả phòng phải bao trọn thời gian diễn ra cuộc họp';
        END IF;
    END IF;

    -- Trung lich nguoi tao va nguoi duoc moi (UC09): chi canh bao, van tao cuoc hop
    SET SESSION group_concat_max_len = 65535;
    SET p_canh_bao = (
        SELECT GROUP_CONCAT(
                   CONCAT(nd.ho_ten, ' bận ',
                          DATE_FORMAT(ch.thoi_gian_bat_dau, '%H:%i %d/%m'), ' - ',
                          DATE_FORMAT(ch.thoi_gian_ket_thuc, '%H:%i %d/%m'),
                          ' (', ch.tieu_de, ')')
                   ORDER BY nd.ma_nguoi_dung, ch.thoi_gian_bat_dau SEPARATOR '; ')
        FROM (
            SELECT p_ma_nguoi_tao AS ma
            UNION
            SELECT ds.ma FROM JSON_TABLE(p_ds_nguoi_moi, '$[*]' COLUMNS (ma INT PATH '$')) ds
        ) nguoi
        JOIN nguoi_dung nd     ON nd.ma_nguoi_dung = nguoi.ma
        JOIN nguoi_tham_du ntd ON ntd.ma_nguoi_dung = nguoi.ma
        JOIN cuoc_hop ch       ON ch.ma_cuoc_hop = ntd.ma_cuoc_hop
        WHERE ch.trang_thai <> 'DA_HUY'
          AND p_bat_dau  < ch.thoi_gian_ket_thuc
          AND p_ket_thuc > ch.thoi_gian_bat_dau
    );

    -- ===== US39.4: PHAN GHI DU LIEU =====
    -- 1. Cuoc hop, kem ma QR check-in duy nhat (RB04, RB15)
    INSERT INTO cuoc_hop (ma_nguoi_tao, tieu_de, noi_dung, thoi_gian_bat_dau, thoi_gian_ket_thuc,
                          trang_thai, loai_dinh_ky, ma_qr_checkin)
    VALUES (p_ma_nguoi_tao, TRIM(p_tieu_de), p_noi_dung, p_bat_dau, p_ket_thuc,
            'DA_LEN_LICH', 'KHONG', CONCAT('QR-', UUID()));
    SET v_ma_moi = LAST_INSERT_ID();

    -- 2. Nguoi tao la nguoi chu tri (RB17)
    INSERT INTO nguoi_tham_du (ma_cuoc_hop, ma_nguoi_dung, vai_tro_hop, trang_thai_phan_hoi, thoi_gian_phan_hoi)
    VALUES (v_ma_moi, p_ma_nguoi_tao, 'NGUOI_CHU_TRI', 'DONG_Y', NOW());

    -- 3. Nguoi duoc moi: ma lap lai hoac trung nguoi tao chi ghi 1 lan (UC05 - 4a)
    INSERT INTO nguoi_tham_du (ma_cuoc_hop, ma_nguoi_dung, vai_tro_hop, trang_thai_phan_hoi)
    SELECT DISTINCT v_ma_moi, ds.ma, 'THANH_VIEN', 'CHO_XAC_NHAN'
    FROM JSON_TABLE(p_ds_nguoi_moi, '$[*]' COLUMNS (ma INT PATH '$')) ds
    WHERE ds.ma <> p_ma_nguoi_tao;

    -- 4. Moi nguoi duoc moi 1 thong bao MOI_HOP (RB19 - RB21)
    INSERT INTO thong_bao (ma_nguoi_nhan, ma_cuoc_hop, loai_thong_bao, kenh_gui, tieu_de, noi_dung, da_doc)
    SELECT ntd.ma_nguoi_dung, v_ma_moi, 'MOI_HOP', 'CA_HAI',
           LEFT(CONCAT('Lời mời họp: ', TRIM(p_tieu_de)), 255),
           CONCAT('Bạn được mời tham dự cuộc họp lúc ', DATE_FORMAT(p_bat_dau, '%H:%i ngày %d/%m/%Y'), '.'),
           0
    FROM nguoi_tham_du ntd
    WHERE ntd.ma_cuoc_hop = v_ma_moi
      AND ntd.vai_tro_hop <> 'NGUOI_CHU_TRI';

    -- 5. Dat phong neu can (RB23)
    IF v_co_phong THEN
        INSERT INTO dat_phong (ma_cuoc_hop, ma_phong, ma_nguoi_dat, thoi_gian_nhan_phong, thoi_gian_tra_phong, trang_thai)
        VALUES (v_ma_moi, p_ma_phong, p_ma_nguoi_tao, p_gio_nhan, p_gio_tra, 'DA_DAT');
    END IF;

    COMMIT;
    SET p_ma_cuoc_hop = v_ma_moi;
END$$
DELIMITER ;
