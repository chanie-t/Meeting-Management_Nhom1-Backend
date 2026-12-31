-- ==========================================
-- NM3.3 - PHONG DUNG SAI CO (PHONG TO CHO HOP NHO)
-- Chay sau create_database.sql (can View v_diem_danh). Chay lai nhieu lan duoc.
-- Chi tao View va doc du lieu, khong sua bang nao.
-- Quy uoc:
--   Chi tinh luot DA_DAT.
--   So nguoi = tat ca nguoi trong nguoi_tham_du, gom nguoi tao (giong cach kiem tra suc chua RB30).
--   Sai co   = so nguoi / suc chua DUOI 50%. Dung 50% khong tinh.
--   Phong goi y = phong nho hon, du cho, HOAT_DONG, trong trong khung gio do,
--                 nguoi dat khong bi han che. Nhieu phong thi lay phong nho nhat. NULL = khong co.
-- Dung cho US26 (Goi y phong).
-- ==========================================

SET NAMES utf8mb4;
USE quan_ly_lich_hop;

CREATE OR REPLACE VIEW v_phong_sai_co AS
SELECT l.*,
       (SELECT p2.ten_phong
        FROM phong_hop p2
        WHERE p2.trang_thai = 'HOAT_DONG'
          AND p2.suc_chua >= l.so_nguoi
          AND p2.suc_chua <  l.suc_chua
          AND NOT EXISTS (SELECT 1 FROM dat_phong d2
                          WHERE d2.ma_phong = p2.ma_phong
                            AND d2.trang_thai = 'DA_DAT'
                            AND l.thoi_gian_nhan_phong < d2.thoi_gian_tra_phong
                            AND l.thoi_gian_tra_phong  > d2.thoi_gian_nhan_phong)
          AND NOT EXISTS (SELECT 1 FROM han_che_dat_phong hc
                          WHERE hc.ma_phong = p2.ma_phong AND hc.ma_nguoi_dung = l.ma_nguoi_dat)
        ORDER BY p2.suc_chua, p2.ma_phong
        LIMIT 1) AS phong_goi_y
FROM (
    SELECT dp.ma_dat_phong,
           ch.ma_cuoc_hop,
           ch.tieu_de,
           dp.ma_nguoi_dat,
           dp.thoi_gian_nhan_phong,
           dp.thoi_gian_tra_phong,
           p.ten_phong,
           p.suc_chua,
           COUNT(dd.ma_nguoi_dung)                              AS so_nguoi,
           ROUND(100 * COUNT(dd.ma_nguoi_dung) / p.suc_chua, 1) AS ty_le_lap_day,
           -- So nguoi den that, chi co khi cuoc hop da hoan thanh
           IF(ch.trang_thai = 'HOAN_THANH', SUM(dd.trang_thai_diem_danh = 'CO_MAT'), NULL) AS so_co_mat
    FROM dat_phong dp
    JOIN phong_hop p         ON p.ma_phong = dp.ma_phong
    JOIN cuoc_hop ch         ON ch.ma_cuoc_hop = dp.ma_cuoc_hop
    LEFT JOIN v_diem_danh dd ON dd.ma_cuoc_hop = dp.ma_cuoc_hop
    WHERE dp.trang_thai = 'DA_DAT'
    GROUP BY dp.ma_dat_phong, ch.ma_cuoc_hop, ch.tieu_de, ch.trang_thai, dp.ma_nguoi_dat,
             dp.thoi_gian_nhan_phong, dp.thoi_gian_tra_phong, p.ten_phong, p.suc_chua
    HAVING COUNT(dd.ma_nguoi_dung) * 2 < p.suc_chua
) l;

-- Result 1: cac luot dung sai co, lang phi nhat len truoc
SELECT ma_cuoc_hop, tieu_de, thoi_gian_nhan_phong, ten_phong, suc_chua, so_nguoi, ty_le_lap_day, so_co_mat, phong_goi_y
FROM v_phong_sai_co
ORDER BY ty_le_lap_day, thoi_gian_nhan_phong;

-- Result 2: phong nao hay bi dung sai co
SELECT p.ten_phong, p.suc_chua,
       COUNT(*)               AS so_luot_dat,
       COUNT(v.ma_dat_phong)  AS so_luot_sai_co,
       ROUND(100 * COUNT(v.ma_dat_phong) / COUNT(*), 1) AS ty_le_sai_co
FROM dat_phong dp
JOIN phong_hop p           ON p.ma_phong = dp.ma_phong
LEFT JOIN v_phong_sai_co v ON v.ma_dat_phong = dp.ma_dat_phong
WHERE dp.trang_thai = 'DA_DAT'
GROUP BY p.ma_phong, p.ten_phong, p.suc_chua
ORDER BY so_luot_sai_co DESC, ty_le_sai_co DESC, p.ma_phong;
