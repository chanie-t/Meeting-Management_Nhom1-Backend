-- ==========================================
-- US41.2 - THONG KE CUOC HOP VA HUY HOP (UC34)
-- Theo thang, theo phong ban cua nguoi tao, theo phong; ly do huy hay gap.
-- Chay sau create_database.sql (can View v_diem_danh). Chay lai nhieu lan duoc.
-- Chi tao View va doc du lieu, khong sua bang nao.
-- Quy uoc:
--   Thang tinh theo gio BAT DAU hop.
--   Ty le huy     = so cuoc hop DA_HUY / tong so cuoc hop.
--   Ty le tham du = CO_MAT / (CO_MAT + VANG), chi tinh cuoc hop HOAN_THANH.
--                   Nguoi TU_CHOI dem rieng, khong tinh la vang.
--   Phong cua cuoc hop = phong dang giu; khong con giu thi lay luot dat gan nhat
--                   (vi huy cuoc hop thi luot dat phong cung DA_HUY). Moi cuoc hop chi tinh 1 phong.
-- ==========================================

SET NAMES utf8mb4;
USE quan_ly_lich_hop;

-- Moi cuoc hop 1 dong, cac thong ke ben duoi chi viec GROUP BY
CREATE OR REPLACE VIEW v_thong_ke_cuoc_hop AS
SELECT ch.ma_cuoc_hop,
       DATE_FORMAT(ch.thoi_gian_bat_dau, '%Y-%m') AS thang,
       pb.ma_phong_ban,
       pb.ten_phong_ban,
       p.ma_phong,
       COALESCE(p.ten_phong, 'Không đặt phòng')   AS ten_phong,
       ch.trang_thai,
       ch.trang_thai = 'DA_HUY'                   AS bi_huy,
       ch.ly_do_huy,
       COALESCE(dd.so_co_mat, 0)                  AS so_co_mat,
       COALESCE(dd.so_vang, 0)                    AS so_vang,
       COALESCE(dd.so_tu_choi, 0)                 AS so_tu_choi
FROM cuoc_hop ch
JOIN nguoi_dung nd ON nd.ma_nguoi_dung = ch.ma_nguoi_tao
JOIN phong_ban pb  ON pb.ma_phong_ban = nd.ma_phong_ban
LEFT JOIN (
    SELECT ma_cuoc_hop,
           COALESCE(MAX(IF(trang_thai = 'DA_DAT', ma_dat_phong, NULL)), MAX(ma_dat_phong)) AS ma_dat_phong
    FROM dat_phong
    GROUP BY ma_cuoc_hop
) cuoi ON cuoi.ma_cuoc_hop = ch.ma_cuoc_hop
LEFT JOIN dat_phong dp ON dp.ma_dat_phong = cuoi.ma_dat_phong
LEFT JOIN phong_hop p  ON p.ma_phong = dp.ma_phong
LEFT JOIN (
    SELECT ma_cuoc_hop,
           SUM(trang_thai_diem_danh = 'CO_MAT')  AS so_co_mat,
           SUM(trang_thai_diem_danh = 'VANG')    AS so_vang,
           SUM(trang_thai_diem_danh = 'TU_CHOI') AS so_tu_choi
    FROM v_diem_danh
    GROUP BY ma_cuoc_hop
) dd ON dd.ma_cuoc_hop = ch.ma_cuoc_hop AND ch.trang_thai = 'HOAN_THANH';

-- Result 1: theo thang
SELECT thang,
       COUNT(*)                                  AS tong_cuoc_hop,
       SUM(trang_thai = 'HOAN_THANH')            AS hoan_thanh,
       SUM(bi_huy)                               AS da_huy,
       ROUND(100 * SUM(bi_huy) / COUNT(*), 1)    AS ty_le_huy_phan_tram,
       ROUND(100 * SUM(so_co_mat) / NULLIF(SUM(so_co_mat + so_vang), 0), 1) AS ty_le_tham_du_phan_tram
FROM v_thong_ke_cuoc_hop
GROUP BY thang
ORDER BY thang;

-- Result 2: theo thang va phong ban cua nguoi tao
SELECT thang, ten_phong_ban,
       COUNT(*)                                  AS tong_cuoc_hop,
       SUM(bi_huy)                               AS da_huy,
       ROUND(100 * SUM(bi_huy) / COUNT(*), 1)    AS ty_le_huy_phan_tram,
       SUM(so_co_mat)                            AS luot_co_mat,
       SUM(so_vang)                              AS luot_vang,
       SUM(so_tu_choi)                           AS luot_tu_choi,
       ROUND(100 * SUM(so_co_mat) / NULLIF(SUM(so_co_mat + so_vang), 0), 1) AS ty_le_tham_du_phan_tram
FROM v_thong_ke_cuoc_hop
GROUP BY thang, ma_phong_ban, ten_phong_ban
ORDER BY thang, tong_cuoc_hop DESC, ten_phong_ban;

-- Result 3: huy hop theo thang va phong, gom ca cuoc hop khong dat phong
SELECT thang, ten_phong,
       COUNT(*)                                  AS tong_cuoc_hop,
       SUM(bi_huy)                               AS da_huy,
       ROUND(100 * SUM(bi_huy) / COUNT(*), 1)    AS ty_le_huy_phan_tram
FROM v_thong_ke_cuoc_hop
GROUP BY thang, ma_phong, ten_phong
ORDER BY thang, da_huy DESC, tong_cuoc_hop DESC, ten_phong;

-- Result 4: ly do huy hay gap
SELECT ly_do_huy, COUNT(*) AS so_lan
FROM v_thong_ke_cuoc_hop
WHERE bi_huy
GROUP BY ly_do_huy
ORDER BY so_lan DESC, ly_do_huy;
