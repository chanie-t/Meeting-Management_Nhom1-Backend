-- ==========================================
-- US38.1 + US38.2 - XEM PHONG TRONG (UC13, UC18)
-- Chay sau du lieu mau US37. Chay lai nhieu lan duoc.
-- Chi doc du lieu (SELECT), khong sua bang nao.
-- ==========================================

SET NAMES utf8mb4;
USE quan_ly_lich_hop;

-- ------------------------------------------
-- PHAN 1 (US38.1): TRUY VAN THEO KHUNG GIO
-- Vi du: 08:45 - 10:15 ngay cua cuoc hop 64 (phong A201 da co nguoi dat)
-- ------------------------------------------
SELECT TIMESTAMP(DATE(thoi_gian_bat_dau), '08:45:00'),
       TIMESTAMP(DATE(thoi_gian_bat_dau), '10:15:00')
INTO @gio_nhan, @gio_tra
FROM cuoc_hop
WHERE ma_cuoc_hop = 64;

SELECT p.ma_phong, p.ten_phong, p.vi_tri, p.suc_chua
FROM phong_hop p
WHERE p.trang_thai = 'HOAT_DONG'                      -- RB22
  AND NOT EXISTS (                                    -- RB28: khong co luot DA_DAT nao giao khoang
        SELECT 1
        FROM dat_phong dp
        WHERE dp.ma_phong = p.ma_phong
          AND dp.trang_thai = 'DA_DAT'
          AND @gio_nhan < dp.thoi_gian_tra_phong
          AND @gio_tra  > dp.thoi_gian_nhan_phong
      );

-- ------------------------------------------
-- PHAN 2 (US38.2): BAN HOAN CHINH, CO THAM SO
--   p_ma_nguoi_dung : nguoi dang tim, de gan canh bao han che (RB31); NULL = khong gan
--   p_gio_nhan, p_gio_tra : bat buoc, gio tra > gio nhan (RB09)
--   p_so_nguoi : so nguoi hop, TINH CA NGUOI TAO (RB30); NULL = khong loc
--   p_vi_tri   : mot phan vi tri, vi du 'Tầng 1'; NULL hoac '' = khong loc
-- ------------------------------------------
DROP PROCEDURE IF EXISTS sp_xem_phong_trong;

DELIMITER $$
CREATE PROCEDURE sp_xem_phong_trong(
    IN p_ma_nguoi_dung INT,
    IN p_gio_nhan      DATETIME,
    IN p_gio_tra       DATETIME,
    IN p_so_nguoi      INT,
    IN p_vi_tri        VARCHAR(150)
)
READS SQL DATA
BEGIN
    -- UC13, ngoai le 4a
    IF p_gio_nhan IS NULL OR p_gio_tra IS NULL OR p_gio_tra <= p_gio_nhan THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Vui lòng nhập đầy đủ khung giờ và đảm bảo thời gian trả phòng lớn hơn thời gian nhận phòng';
    END IF;

    -- UC13, ngoai le 4b
    IF p_so_nguoi <= 0 THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Sức chứa tối thiểu phải là số nguyên dương lớn hơn 0';
    END IF;

    SELECT p.ma_phong,
           p.ten_phong,
           p.vi_tri,
           p.suc_chua,
           p.mo_ta,
           IF(hc.ma_phong IS NULL, 0, 1) AS bi_han_che,   -- 1: hien canh bao, khong cho bam Dat phong
           hc.ly_do                      AS ly_do_han_che
    FROM phong_hop p
    LEFT JOIN han_che_dat_phong hc
           ON hc.ma_phong = p.ma_phong
          AND hc.ma_nguoi_dung = p_ma_nguoi_dung
    WHERE p.trang_thai = 'HOAT_DONG'
      AND (p_so_nguoi IS NULL OR p.suc_chua >= p_so_nguoi)
      AND (p_vi_tri IS NULL OR p_vi_tri = '' OR LOCATE(p_vi_tri, p.vi_tri) > 0)
      AND NOT EXISTS (
            SELECT 1
            FROM dat_phong dp
            WHERE dp.ma_phong = p.ma_phong
              AND dp.trang_thai = 'DA_DAT'
              AND p_gio_nhan < dp.thoi_gian_tra_phong
              AND p_gio_tra  > dp.thoi_gian_nhan_phong
          )
    ORDER BY p.suc_chua, p.ten_phong;
END$$
DELIMITER ;

-- Goi thu: nguoi dung 9, 12 nguoi hop. Phong Ban Giam doc co bi_han_che = 1.
CALL sp_xem_phong_trong(9, @gio_nhan, @gio_tra, 12, NULL);
