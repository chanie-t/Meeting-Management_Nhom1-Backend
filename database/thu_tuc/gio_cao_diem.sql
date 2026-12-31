-- ==========================================
-- NM3.2 - BANG GIO CAO DIEM (THU x KHUNG GIO)
-- Chay sau create_database.sql. Chay lai nhieu lan duoc.
-- Chi tao View va doc du lieu, khong sua bang nao.
-- Quy uoc:
--   Dem cuoc hop khong bi huy (khac DA_HUY), ke ca cuoc hop khong dat phong.
--   Moi cuoc hop tinh 1 lan, theo GIO BAT DAU. Vi du hop luc 9:30 nam o khung 9h (9:00 - 9:59).
-- ==========================================

SET NAMES utf8mb4;
USE quan_ly_lich_hop;

CREATE OR REPLACE VIEW v_gio_cao_diem AS
SELECT DATE_FORMAT(thoi_gian_bat_dau, '%Y-%m') AS thang,
       DAYOFWEEK(thoi_gian_bat_dau)            AS thu,        -- 1 = Chu nhat, 2 = thu Hai ... 7 = thu Bay
       HOUR(thoi_gian_bat_dau)                 AS gio,
       COUNT(*)                                AS so_cuoc_hop
FROM cuoc_hop
WHERE trang_thai <> 'DA_HUY'
GROUP BY DATE_FORMAT(thoi_gian_bat_dau, '%Y-%m'), DAYOFWEEK(thoi_gian_bat_dau), HOUR(thoi_gian_bat_dau);

-- Result 1: bang thu x khung gio, ca giai doan. Khung gio khong co cuoc hop van hien, bang 0
WITH RECURSIVE khung AS (
    SELECT MIN(gio) AS gio, MAX(gio) AS gio_cuoi FROM v_gio_cao_diem
    UNION ALL
    SELECT gio + 1, gio_cuoi FROM khung WHERE gio < gio_cuoi
)
SELECT CONCAT(k.gio, 'h')                             AS khung_gio,
       COALESCE(SUM(IF(v.thu = 2, v.so_cuoc_hop, 0)), 0) AS thu_2,
       COALESCE(SUM(IF(v.thu = 3, v.so_cuoc_hop, 0)), 0) AS thu_3,
       COALESCE(SUM(IF(v.thu = 4, v.so_cuoc_hop, 0)), 0) AS thu_4,
       COALESCE(SUM(IF(v.thu = 5, v.so_cuoc_hop, 0)), 0) AS thu_5,
       COALESCE(SUM(IF(v.thu = 6, v.so_cuoc_hop, 0)), 0) AS thu_6,
       COALESCE(SUM(IF(v.thu = 7, v.so_cuoc_hop, 0)), 0) AS thu_7,
       COALESCE(SUM(IF(v.thu = 1, v.so_cuoc_hop, 0)), 0) AS chu_nhat,
       COALESCE(SUM(v.so_cuoc_hop), 0)                   AS tong
FROM khung k
LEFT JOIN v_gio_cao_diem v ON v.gio = k.gio
WHERE k.gio IS NOT NULL
GROUP BY k.gio
ORDER BY k.gio;

-- Result 2: 5 o dong nhat
SELECT IF(thu = 1, 'Chủ nhật', CONCAT('Thứ ', thu)) AS ngay_trong_tuan,
       CONCAT(gio, 'h')                             AS khung_gio,
       SUM(so_cuoc_hop)                             AS so_cuoc_hop
FROM v_gio_cao_diem
GROUP BY thu, gio
ORDER BY so_cuoc_hop DESC, v_gio_cao_diem.thu, v_gio_cao_diem.gio
LIMIT 5;
