-- ==========================================
-- US40.1 + US40.2 - SP HUY CUOC HOP (UC03, RB11, RB33, RB35)
-- Huy cuoc hop, tra phong, tra thiet bi, bao cho nguoi tham du: lam het hoac khong lam gi.
-- Chon Procedure, khong dung Trigger: Trigger khong biet AI dang huy nen khong kiem tra
-- duoc nguoi tao; Procedure nhan ma nguoi huy va gom moi buoc trong 1 Transaction.
-- Chay sau create_database.sql. Chay lai nhieu lan duoc.
-- File nay chi tao procedure, khong huy cuoc hop nao.
-- Ma loi trung voi bang ma loi trong docs/Danh_sach_API.md cua backend.
-- ==========================================

SET NAMES utf8mb4;
USE quan_ly_lich_hop;

DROP PROCEDURE IF EXISTS sp_huy_cuoc_hop;

DELIMITER $$
CREATE PROCEDURE sp_huy_cuoc_hop(
    IN p_ma_nguoi_huy INT,
    IN p_ma_cuoc_hop  INT,
    IN p_ly_do_huy    VARCHAR(500)
)
MODIFIES SQL DATA
BEGIN
    DECLARE v_nguoi_tao  INT;
    DECLARE v_trang_thai VARCHAR(20);
    DECLARE v_bat_dau    DATETIME;
    DECLARE v_tieu_de    VARCHAR(255);
    DECLARE v_ly_do      VARCHAR(500);

    -- Loi bat ky: huy toan bo roi bao lai dung loi do
    DECLARE EXIT HANDLER FOR SQLEXCEPTION
    BEGIN
        ROLLBACK;
        RESIGNAL;
    END;

    SET v_ly_do = TRIM(p_ly_do_huy);

    START TRANSACTION;

    -- Khoa cuoc hop: 2 lan bam Huy cung luc thi lan sau phai cho, roi bi bao CH02
    SELECT ma_nguoi_tao, trang_thai, thoi_gian_bat_dau, tieu_de
    INTO v_nguoi_tao, v_trang_thai, v_bat_dau, v_tieu_de
    FROM cuoc_hop
    WHERE ma_cuoc_hop = p_ma_cuoc_hop
    FOR UPDATE;

    -- ===== KIEM TRA (dung thu tu trong Sequence US36.5) =====
    IF v_nguoi_tao IS NULL THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'DL02: Không tìm thấy cuộc họp';
    END IF;

    IF p_ma_nguoi_huy IS NULL OR v_nguoi_tao <> p_ma_nguoi_huy THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'CH01: Chỉ người tạo cuộc họp mới có quyền hủy cuộc họp này';
    END IF;

    IF v_trang_thai = 'DA_HUY' THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'CH02: Cuộc họp này đã được hủy trước đó';
    END IF;

    IF v_trang_thai <> 'DA_LEN_LICH' THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'CH02: Không thể hủy cuộc họp đang diễn ra hoặc đã kết thúc';
    END IF;

    -- Da toi gio hop nhung trang thai chua kip chuyen
    IF NOW() >= v_bat_dau THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'CH03: Đã đến giờ họp, không thể hủy cuộc họp';
    END IF;

    -- RB11
    IF v_ly_do IS NULL OR v_ly_do = '' THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'CH04: Vui lòng nhập lý do hủy cuộc họp';
    END IF;

    -- ===== GHI DU LIEU =====
    -- 1. Cuoc hop
    UPDATE cuoc_hop
    SET trang_thai = 'DA_HUY', ly_do_huy = v_ly_do
    WHERE ma_cuoc_hop = p_ma_cuoc_hop;

    -- 2. Tra phong (RB33, RB35). Luot da huy truoc do giu nguyen ly do cu
    UPDATE dat_phong
    SET trang_thai = 'DA_HUY', ly_do_huy = LEFT(CONCAT('Hủy cuộc họp: ', v_ly_do), 500)
    WHERE ma_cuoc_hop = p_ma_cuoc_hop
      AND trang_thai = 'DA_DAT';

    -- 3. Tra thiet bi (RB33). May da tra (DA_TRA) giu nguyen
    UPDATE dat_thiet_bi
    SET trang_thai = 'DA_HUY'
    WHERE ma_cuoc_hop = p_ma_cuoc_hop
      AND trang_thai IN ('DA_DAT', 'DANG_SU_DUNG');

    -- 4. Thong bao cho tung nguoi tham du
    INSERT INTO thong_bao (ma_nguoi_nhan, ma_cuoc_hop, loai_thong_bao, kenh_gui, tieu_de, noi_dung, da_doc)
    SELECT ma_nguoi_dung, p_ma_cuoc_hop, 'HUY_HOP', 'CA_HAI',
           LEFT(CONCAT('Hủy cuộc họp: ', v_tieu_de), 255),
           CONCAT('Cuộc họp đã bị hủy. Lý do: ', v_ly_do), 0
    FROM nguoi_tham_du
    WHERE ma_cuoc_hop = p_ma_cuoc_hop;

    COMMIT;
END$$
DELIMITER ;
