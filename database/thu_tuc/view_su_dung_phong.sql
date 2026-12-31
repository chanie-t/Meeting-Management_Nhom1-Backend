-- ==========================================
-- US41.1 - VIEW BAO CAO SU DUNG PHONG THEO THANG, THEO PHONG (UC33)
-- Chay sau create_database.sql. Chay lai nhieu lan duoc.
-- Chi tao View va doc du lieu, khong sua bang nao.
-- Quy uoc:
--   Chi tinh luot DA_DAT, gom ca luot sap toi. Luot DA_HUY khong tinh.
--   Thang tinh theo gio NHAN phong. Gio tinh tu luc nhan den luc tra phong.
--   Moi thang co luot dat deu hien du moi phong, phong khong ai dat thi so luot = 0.
-- ==========================================

SET NAMES utf8mb4;
USE quan_ly_lich_hop;

CREATE OR REPLACE VIEW v_su_dung_phong AS
SELECT t.thang,
       p.ma_phong,
       p.ten_phong,
       p.vi_tri,
       p.suc_chua,
       p.trang_thai,
       COUNT(dp.ma_dat_phong) AS so_luot_dat,
       ROUND(COALESCE(SUM(TIMESTAMPDIFF(MINUTE, dp.thoi_gian_nhan_phong, dp.thoi_gian_tra_phong)), 0) / 60, 2)
           AS tong_gio_su_dung
FROM phong_hop p
-- Ghep moi phong voi moi thang. LEFT JOIN: chua co luot dat nao thi van hien phong (thang = NULL)
LEFT JOIN (
    SELECT DISTINCT DATE_FORMAT(thoi_gian_nhan_phong, '%Y-%m') AS thang
    FROM dat_phong
    WHERE trang_thai = 'DA_DAT'
) t ON TRUE
LEFT JOIN dat_phong dp
       ON dp.ma_phong = p.ma_phong
      AND dp.trang_thai = 'DA_DAT'
      AND DATE_FORMAT(dp.thoi_gian_nhan_phong, '%Y-%m') = t.thang
GROUP BY t.thang, p.ma_phong, p.ten_phong, p.vi_tri, p.suc_chua, p.trang_thai;

-- Result 1: tung thang, phong dung nhieu nhat len truoc
SELECT * FROM v_su_dung_phong
ORDER BY thang, tong_gio_su_dung DESC, ma_phong;

-- Result 2: cong ca giai doan theo phong
SELECT ma_phong, ten_phong, trang_thai,
       SUM(so_luot_dat)      AS so_luot_dat,
       SUM(tong_gio_su_dung) AS tong_gio_su_dung
FROM v_su_dung_phong
GROUP BY ma_phong, ten_phong, trang_thai
ORDER BY tong_gio_su_dung DESC, ma_phong;
