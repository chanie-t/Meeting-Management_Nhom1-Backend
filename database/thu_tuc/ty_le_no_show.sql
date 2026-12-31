-- ==========================================
-- NM3.4 - TY LE DAT MA KHONG DUNG (NO-SHOW)
-- Chay sau create_database.sql. Chay lai nhieu lan duoc.
-- Chi tao View va doc du lieu, khong sua bang nao.
-- Quy uoc:
--   No-show = luot dat phong DA_HUY co ly_do_huy bat dau bang TU_GIAI_PHONG
--             (Event NM1.4 tu huy khi qua 15 phut khong ai check-in).
--   Ty le   = so luot no-show / TONG luot dat, gom ca luot tu huy va luot sap toi.
--   Thang tinh theo gio NHAN phong.
-- ==========================================

SET NAMES utf8mb4;
USE quan_ly_lich_hop;

-- Moi luot dat phong 1 dong, cac thong ke ben duoi chi viec GROUP BY
CREATE OR REPLACE VIEW v_no_show AS
SELECT dp.ma_dat_phong,
       DATE_FORMAT(dp.thoi_gian_nhan_phong, '%Y-%m') AS thang,
       p.ma_phong,
       p.ten_phong,
       nd.ma_nguoi_dung,
       nd.ho_ten,
       dp.trang_thai = 'DA_HUY' AND COALESCE(dp.ly_do_huy, '') LIKE 'TU\_GIAI\_PHONG%' AS la_no_show
FROM dat_phong dp
JOIN phong_hop p   ON p.ma_phong = dp.ma_phong
JOIN nguoi_dung nd ON nd.ma_nguoi_dung = dp.ma_nguoi_dat;

-- Result 1: theo thang. Dong cuoi (thang = NULL) la tong cong
SELECT thang,
       COUNT(*)                                   AS tong_luot_dat,
       SUM(la_no_show)                            AS so_no_show,
       ROUND(100 * SUM(la_no_show) / COUNT(*), 1) AS ty_le_no_show
FROM v_no_show
GROUP BY thang WITH ROLLUP;

-- Result 2: theo phong
SELECT ma_phong, ten_phong,
       COUNT(*)                                   AS tong_luot_dat,
       SUM(la_no_show)                            AS so_no_show,
       ROUND(100 * SUM(la_no_show) / COUNT(*), 1) AS ty_le_no_show
FROM v_no_show
GROUP BY ma_phong, ten_phong
ORDER BY ty_le_no_show DESC, ma_phong;

-- Result 3: theo nguoi dat, chi hien nguoi tung no-show
SELECT ma_nguoi_dung, ho_ten,
       COUNT(*)                                   AS tong_luot_dat,
       SUM(la_no_show)                            AS so_no_show,
       ROUND(100 * SUM(la_no_show) / COUNT(*), 1) AS ty_le_no_show
FROM v_no_show
GROUP BY ma_nguoi_dung, ho_ten
HAVING so_no_show > 0
ORDER BY ty_le_no_show DESC, ma_nguoi_dung;
