-- ==========================================
-- US41.4 - LICH HOP CUA TOI THEO NGAY, THEO TUAN (UC08, UC27)
-- Chay sau du lieu mau US37. Chay lai nhieu lan duoc.
-- Chi tao View, Procedure va doc du lieu, khong sua bang nao.
-- Hien ca cuoc hop khong dat phong. Bo cuoc hop DA_HUY va loi moi da TU_CHOI.
-- ==========================================

SET NAMES utf8mb4;
USE quan_ly_lich_hop;

-- Moi nguoi, moi cuoc hop con hieu luc 1 dong
CREATE OR REPLACE VIEW v_lich_hop_cua_toi AS
SELECT ntd.ma_nguoi_dung,
       ch.ma_cuoc_hop,
       ch.tieu_de,
       ch.thoi_gian_bat_dau,
       ch.thoi_gian_ket_thuc,
       ch.trang_thai,
       ch.ma_nguoi_tao = ntd.ma_nguoi_dung AS la_nguoi_tao,
       ntd.vai_tro_hop,
       ntd.trang_thai_phan_hoi,
       p.ten_phong,
       p.vi_tri
FROM nguoi_tham_du ntd
JOIN cuoc_hop ch       ON ch.ma_cuoc_hop = ntd.ma_cuoc_hop
LEFT JOIN dat_phong dp ON dp.ma_cuoc_hop = ch.ma_cuoc_hop AND dp.trang_thai = 'DA_DAT'
LEFT JOIN phong_hop p  ON p.ma_phong = dp.ma_phong
WHERE ch.trang_thai <> 'DA_HUY'
  AND ntd.trang_thai_phan_hoi <> 'TU_CHOI';

DROP PROCEDURE IF EXISTS sp_lich_hop_cua_toi;

DELIMITER $$
-- Xem theo ngay: tu ngay = den ngay. Xem theo tuan: thu Hai den Chu nhat.
-- Tinh ca ngay cuoi. Cuoc hop keo dai qua nua dem hien o ca 2 ngay.
CREATE PROCEDURE sp_lich_hop_cua_toi(
    IN p_ma_nguoi_dung INT,
    IN p_tu_ngay       DATE,
    IN p_den_ngay      DATE
)
READS SQL DATA
BEGIN
    IF p_ma_nguoi_dung IS NULL OR p_tu_ngay IS NULL OR p_den_ngay IS NULL OR p_den_ngay < p_tu_ngay THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'DL01: Vui lòng nhập đủ từ ngày, đến ngày và đến ngày không trước từ ngày';
    END IF;

    SELECT ma_cuoc_hop, tieu_de, thoi_gian_bat_dau, thoi_gian_ket_thuc, trang_thai,
           la_nguoi_tao, vai_tro_hop, trang_thai_phan_hoi, ten_phong, vi_tri
    FROM v_lich_hop_cua_toi
    WHERE ma_nguoi_dung = p_ma_nguoi_dung
      AND thoi_gian_bat_dau < p_den_ngay + INTERVAL 1 DAY
      AND thoi_gian_ket_thuc > p_tu_ngay
    ORDER BY thoi_gian_bat_dau, ma_cuoc_hop;
END$$
DELIMITER ;

-- Goi thu voi nguoi dung 4 va tuan co cuoc hop 64 (tuan sau trong du lieu mau)
SELECT DATE(thoi_gian_bat_dau),
       DATE(thoi_gian_bat_dau) - INTERVAL WEEKDAY(thoi_gian_bat_dau) DAY,
       DATE(thoi_gian_bat_dau) + INTERVAL (6 - WEEKDAY(thoi_gian_bat_dau)) DAY
INTO @ngay, @thu_hai, @chu_nhat
FROM cuoc_hop
WHERE ma_cuoc_hop = 64;

-- Result 1: theo ngay
CALL sp_lich_hop_cua_toi(4, @ngay, @ngay);
-- Result 2: theo tuan
CALL sp_lich_hop_cua_toi(4, @thu_hai, @chu_nhat);
