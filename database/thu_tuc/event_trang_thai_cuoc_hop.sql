-- ==========================================
-- US40.4 - EVENT TU CHUYEN TRANG THAI CUOC HOP THEO GIO
-- Moi 5 phut:
--   DA_LEN_LICH                 -> DANG_DIEN_RA : dang trong gio hop va da co nguoi check-in
--   DA_LEN_LICH / DANG_DIEN_RA  -> HOAN_THANH   : da qua gio ket thuc
-- Khong dung cuoc hop DA_HUY, khong chuyen nguoc.
-- Chay sau create_database.sql. Chay lai nhieu lan duoc.
-- CHU Y: chay xong la Event hoat dong ngay tren du lieu dang co.
-- ==========================================

SET NAMES utf8mb4;
USE quan_ly_lich_hop;

DROP EVENT IF EXISTS ev_trang_thai_cuoc_hop;
DROP PROCEDURE IF EXISTS sp_cap_nhat_trang_thai_cuoc_hop;

DELIMITER $$
-- Phan viec cua Event de trong procedure, de kiem thu goi thang, khong phai cho 5 phut
CREATE PROCEDURE sp_cap_nhat_trang_thai_cuoc_hop()
MODIFIES SQL DATA
BEGIN
    DECLARE v_bay_gio DATETIME DEFAULT NOW();

    DECLARE EXIT HANDLER FOR SQLEXCEPTION
    BEGIN
        ROLLBACK;
        RESIGNAL;
    END;

    START TRANSACTION;

    -- 1. Qua gio ket thuc -> HOAN_THANH
    -- Cuoc hop ngan (duoi 25 phut) con giu phong ma chua ai check-in: doi them, de Event
    -- tu giai phong phong (NM1.4, chi xet DA_LEN_LICH) kip chay. Qua 25 phut thi khong doi nua.
    UPDATE cuoc_hop ch
    SET ch.trang_thai = 'HOAN_THANH'
    WHERE ch.trang_thai IN ('DA_LEN_LICH', 'DANG_DIEN_RA')
      AND ch.thoi_gian_ket_thuc <= v_bay_gio
      AND NOT (
            ch.trang_thai = 'DA_LEN_LICH'
            AND v_bay_gio < ch.thoi_gian_bat_dau + INTERVAL 25 MINUTE
            AND EXISTS (SELECT 1 FROM dat_phong dp
                        WHERE dp.ma_cuoc_hop = ch.ma_cuoc_hop AND dp.trang_thai = 'DA_DAT')
            AND NOT EXISTS (SELECT 1 FROM nguoi_tham_du ntd
                            WHERE ntd.ma_cuoc_hop = ch.ma_cuoc_hop AND ntd.thoi_gian_checkin IS NOT NULL)
          );

    -- 2. Dang trong gio hop va co nguoi check-in -> DANG_DIEN_RA
    -- Chua ai check-in thi giu DA_LEN_LICH cho Event NM1.4 xet
    UPDATE cuoc_hop ch
    SET ch.trang_thai = 'DANG_DIEN_RA'
    WHERE ch.trang_thai = 'DA_LEN_LICH'
      AND ch.thoi_gian_bat_dau <= v_bay_gio
      AND ch.thoi_gian_ket_thuc > v_bay_gio
      AND EXISTS (SELECT 1 FROM nguoi_tham_du ntd
                  WHERE ntd.ma_cuoc_hop = ch.ma_cuoc_hop AND ntd.thoi_gian_checkin IS NOT NULL);

    COMMIT;
END$$
DELIMITER ;

CREATE EVENT ev_trang_thai_cuoc_hop
ON SCHEDULE EVERY 5 MINUTE
STARTS CURRENT_TIMESTAMP
DO CALL sp_cap_nhat_trang_thai_cuoc_hop();

-- Mong doi: bo_hen_gio = ON, trang_thai = ENABLED
-- Neu bo_hen_gio la OFF: dang nhap root, chay  SET GLOBAL event_scheduler = ON;
SELECT @@event_scheduler AS bo_hen_gio, event_name AS ten_event, status AS trang_thai,
       interval_value AS so_phut
FROM information_schema.events
WHERE event_schema = DATABASE() AND event_name = 'ev_trang_thai_cuoc_hop';
