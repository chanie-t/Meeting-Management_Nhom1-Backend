-- ==========================================
-- NM3.1 - VIEW TY LE SU DUNG PHONG THEO GIO HANH CHINH
-- Chay sau create_database.sql. Chay lai nhieu lan duoc.
-- Chi tao View va doc du lieu, khong sua bang nao.
-- Quy uoc:
--   Gio hanh chinh: 8:00 - 17:30, thu Hai den thu Sau = 9,5 gio moi ngay. Chua tru ngay le.
--   Ty le = gio phong duoc giu TRONG gio hanh chinh / tong gio hanh chinh cua thang.
--   Chi tinh luot DA_DAT (gio nhan -> gio tra), gom ca luot sap toi.
--   Phan nam ngoai gio hanh chinh (som, muon, cuoi tuan) bi cat bo, nen ty le khong bao gio qua 100%.
--   Khac US41.1: US41.1 tinh ca gio ngoai hanh chinh.
-- ==========================================

SET NAMES utf8mb4;
USE quan_ly_lich_hop;

CREATE OR REPLACE VIEW v_ty_le_su_dung_phong AS
WITH RECURSIVE so AS (
    SELECT 0 AS n
    UNION ALL
    SELECT n + 1 FROM so WHERE n < 30
),
-- Cac thang co luot dat. Lay ca thang tra phong, vi luot dat co the keo qua thang sau
thang_co_dat AS (
    SELECT CAST(DATE_FORMAT(thoi_gian_nhan_phong, '%Y-%m-01') AS DATE) AS ngay_dau
    FROM dat_phong WHERE trang_thai = 'DA_DAT'
    UNION
    SELECT CAST(DATE_FORMAT(thoi_gian_tra_phong, '%Y-%m-01') AS DATE)
    FROM dat_phong WHERE trang_thai = 'DA_DAT'
),
-- Moi ngay lam viec 1 dong, kem gio mo va gio dong
ngay_lam AS (
    SELECT DATE_FORMAT(t.ngay_dau, '%Y-%m')                          AS thang,
           t.ngay_dau + INTERVAL so.n DAY + INTERVAL 8 HOUR          AS gio_mo,
           t.ngay_dau + INTERVAL so.n DAY + INTERVAL 1050 MINUTE     AS gio_dong   -- 1050 phut = 17:30
    FROM thang_co_dat t
    JOIN so ON t.ngay_dau + INTERVAL so.n DAY <= LAST_DAY(t.ngay_dau)
    WHERE WEEKDAY(t.ngay_dau + INTERVAL so.n DAY) < 5                             -- 0 = thu Hai, 4 = thu Sau
)
SELECT nl.thang,
       p.ma_phong,
       p.ten_phong,
       p.trang_thai,
       COUNT(DISTINCT nl.gio_mo) * 9.5 AS gio_hanh_chinh,
       ROUND(COALESCE(SUM(TIMESTAMPDIFF(MINUTE,
             GREATEST(dp.thoi_gian_nhan_phong, nl.gio_mo),
             LEAST(dp.thoi_gian_tra_phong, nl.gio_dong))), 0) / 60, 2) AS gio_su_dung,
       ROUND(100 * COALESCE(SUM(TIMESTAMPDIFF(MINUTE,
             GREATEST(dp.thoi_gian_nhan_phong, nl.gio_mo),
             LEAST(dp.thoi_gian_tra_phong, nl.gio_dong))), 0) / 60
             / (COUNT(DISTINCT nl.gio_mo) * 9.5), 2) AS ty_le_phan_tram
FROM ngay_lam nl
CROSS JOIN phong_hop p
LEFT JOIN dat_phong dp
       ON dp.ma_phong = p.ma_phong
      AND dp.trang_thai = 'DA_DAT'
      AND dp.thoi_gian_nhan_phong < nl.gio_dong
      AND dp.thoi_gian_tra_phong  > nl.gio_mo
GROUP BY nl.thang, p.ma_phong, p.ten_phong, p.trang_thai;

-- Result 1: tung thang, phong dung nhieu nhat len truoc
SELECT * FROM v_ty_le_su_dung_phong
ORDER BY thang, ty_le_phan_tram DESC, ma_phong;

-- Result 2: ca giai doan theo phong (cong gio roi moi chia, khong lay trung binh cua cac ty le)
SELECT ma_phong, ten_phong, trang_thai,
       SUM(gio_su_dung)    AS gio_su_dung,
       SUM(gio_hanh_chinh) AS gio_hanh_chinh,
       ROUND(100 * SUM(gio_su_dung) / SUM(gio_hanh_chinh), 2) AS ty_le_phan_tram
FROM v_ty_le_su_dung_phong
GROUP BY ma_phong, ten_phong, trang_thai
ORDER BY ty_le_phan_tram DESC, ma_phong;
