-- ==========================================
-- US39.3 - CA37: HAI NGUOI DAT CUNG PHONG, CUNG GIO, CUNG LUC
-- Can 2 cua so ket noi (o man hinh Home cua Workbench, bam ket noi MySQL them 1 lan nua).
-- Mo file nay o ca 2 cua so. KHONG chay ca file: boi den tung phan roi bam tia set.
-- ==========================================

-- ---------- PHAN 1: chay o CUA SO 1 (giu khoa phong 5 trong 15 giay roi moi dat) ----------
USE quan_ly_lich_hop;
SELECT DATE(thoi_gian_bat_dau) + INTERVAL 28 DAY INTO @y FROM cuoc_hop WHERE ma_cuoc_hop = 64;
START TRANSACTION;
SELECT ma_phong, ten_phong FROM phong_hop WHERE ma_phong = 5 FOR UPDATE;
DO SLEEP(15);
CALL sp_dat_phong_hop(4, '[KT39] Người thứ nhất', NULL, TIMESTAMP(@y, '09:00:00'), TIMESTAMP(@y, '10:00:00'),
                      '[15]', 5, TIMESTAMP(@y, '09:00:00'), TIMESTAMP(@y, '10:00:00'), @ma, @canh_bao);

-- ---------- PHAN 2: chay o CUA SO 2, trong luc cua so 1 dang chay (se phai cho) ----------
USE quan_ly_lich_hop;
SELECT DATE(thoi_gian_bat_dau) + INTERVAL 28 DAY INTO @y FROM cuoc_hop WHERE ma_cuoc_hop = 64;
CALL sp_dat_phong_hop(6, '[KT39] Người thứ hai', NULL, TIMESTAMP(@y, '09:00:00'), TIMESTAMP(@y, '10:00:00'),
                      '[20]', 5, TIMESTAMP(@y, '09:00:00'), TIMESTAMP(@y, '10:00:00'), @ma, @canh_bao);

-- Mong doi: mot cua so chay duoc, cua so kia bao Error 1644 "DP10: Phong hop da duoc dat..."

-- ---------- PHAN 3: chay o cua so nao cung duoc, sau khi ca 2 da xong ----------
-- Mong doi: dung 1 dong
SELECT ch.ma_cuoc_hop, ch.tieu_de, dp.ma_phong, dp.thoi_gian_nhan_phong, dp.thoi_gian_tra_phong
FROM cuoc_hop ch JOIN dat_phong dp ON dp.ma_cuoc_hop = ch.ma_cuoc_hop
WHERE ch.tieu_de LIKE '[KT39] Người thứ%';

-- ---------- PHAN 4: xoa cuoc hop thu ----------
SET @safe_cu = @@SQL_SAFE_UPDATES;
SET SQL_SAFE_UPDATES = 0;
DELETE t FROM dat_phong     t JOIN cuoc_hop c ON c.ma_cuoc_hop = t.ma_cuoc_hop WHERE c.tieu_de LIKE '[KT39] Người thứ%';
DELETE t FROM thong_bao     t JOIN cuoc_hop c ON c.ma_cuoc_hop = t.ma_cuoc_hop WHERE c.tieu_de LIKE '[KT39] Người thứ%';
DELETE t FROM nguoi_tham_du t JOIN cuoc_hop c ON c.ma_cuoc_hop = t.ma_cuoc_hop WHERE c.tieu_de LIKE '[KT39] Người thứ%';
DELETE FROM cuoc_hop WHERE tieu_de LIKE '[KT39] Người thứ%';
SET SQL_SAFE_UPDATES = @safe_cu;
