-- ==========================================
-- US38.3 - KIEM THU XEM PHONG TRONG
-- Chay sau xem_phong_trong.sql, tren du lieu mau US37 chua bi sua.
-- Moi ca la 1 bang ket qua, dung thu tu: Result 1 = CA01 ... Result 15 = CA15.
-- So cot ma_phong voi dong "Mong doi".
-- ==========================================

SET NAMES utf8mb4;
USE quan_ly_lich_hop;

-- @d = ngay cua cuoc hop 64. Ngay nay phong 3 co 2 luot noi tiep: 08:45-10:15 va 10:15-11:45
SELECT DATE(thoi_gian_bat_dau) INTO @d FROM cuoc_hop WHERE ma_cuoc_hop = 64;

-- CA01: khung gio khong ai dat; phong BAO_TRI (10, 11) va NGUNG_SU_DUNG (12) bi loai
-- Mong doi: 1, 2, 3, 4, 5, 7, 6, 8, 9
CALL sp_xem_phong_trong(NULL, TIMESTAMP(@d, '07:00:00'), TIMESTAMP(@d, '08:00:00'), NULL, NULL);

-- CA02: trung khit voi luot da dat cua phong 3
-- Mong doi: 1, 2, 4, 5, 7, 6, 8, 9
CALL sp_xem_phong_trong(NULL, TIMESTAMP(@d, '08:45:00'), TIMESTAMP(@d, '10:15:00'), NULL, NULL);

-- CA03: tra phong dung luc luot sau nhan (08:45) -> khong trung
-- Mong doi: 1, 2, 3, 4, 5, 7, 6, 8, 9
CALL sp_xem_phong_trong(NULL, TIMESTAMP(@d, '07:45:00'), TIMESTAMP(@d, '08:45:00'), NULL, NULL);

-- CA04: nhan phong dung luc luot truoc tra (11:45) -> khong trung
-- Mong doi: 1, 2, 3, 4, 5, 7, 6, 8, 9
CALL sp_xem_phong_trong(NULL, TIMESTAMP(@d, '11:45:00'), TIMESTAMP(@d, '12:45:00'), NULL, NULL);

-- CA05: lan 1 phut vao luot truoc -> trung, mat phong 3
-- Mong doi: 1, 2, 4, 5, 7, 6, 8, 9
CALL sp_xem_phong_trong(NULL, TIMESTAMP(@d, '11:44:00'), TIMESTAMP(@d, '12:45:00'), NULL, NULL);

-- CA06: khung tim nam gon ben trong luot da dat
-- Mong doi: 1, 2, 4, 5, 7, 6, 8, 9
CALL sp_xem_phong_trong(NULL, TIMESTAMP(@d, '09:00:00'), TIMESTAMP(@d, '09:30:00'), NULL, NULL);

-- CA07: khung tim bao trum ca 2 luot da dat
-- Mong doi: 1, 2, 4, 5, 7, 6, 8, 9
CALL sp_xem_phong_trong(NULL, TIMESTAMP(@d, '08:00:00'), TIMESTAMP(@d, '12:00:00'), NULL, NULL);

-- CA08: luot cua phong 4 da DA_HUY vi huy cuoc hop 76 -> phong 4 trong lai
-- Mong doi: 1, 2, 3, 4, 5, 7, 6, 8, 9
CALL sp_xem_phong_trong(NULL, TIMESTAMP(@d + INTERVAL 3 DAY, '08:45:00'), TIMESTAMP(@d + INTERVAL 3 DAY, '10:15:00'), NULL, NULL);

-- CA09: luot cua phong 3 bi TU_GIAI_PHONG (cuoc hop 50) -> phong 3 trong lai
-- Mong doi: 1, 2, 3, 4, 5, 7, 6, 8, 9
CALL sp_xem_phong_trong(NULL, '2026-12-11 08:45:00', '2026-12-11 10:15:00', NULL, NULL);

-- CA10: 12 nguoi -> phong dung 12 cho van duoc
-- Mong doi: 5, 7, 6, 8, 9
CALL sp_xem_phong_trong(NULL, TIMESTAMP(@d, '07:00:00'), TIMESTAMP(@d, '08:00:00'), 12, NULL);

-- CA11: 13 nguoi -> phong 12 cho bi loai
-- Mong doi: 6, 8, 9
CALL sp_xem_phong_trong(NULL, TIMESTAMP(@d, '07:00:00'), TIMESTAMP(@d, '08:00:00'), 13, NULL);

-- CA12: 51 nguoi -> khong phong nao du (ngoai le 5a)
-- Mong doi: 0 dong
CALL sp_xem_phong_trong(NULL, TIMESTAMP(@d, '07:00:00'), TIMESTAMP(@d, '08:00:00'), 51, NULL);

-- CA13: nguoi dung 12 bi han che phong 7 va 9 -> van hien, bi_han_che = 1 o dung 2 phong do
-- Mong doi: 1, 2, 3, 4, 5, 7(*), 6, 8, 9(*)
CALL sp_xem_phong_trong(12, TIMESTAMP(@d, '07:00:00'), TIMESTAMP(@d, '08:00:00'), NULL, NULL);

-- CA14: loc vi tri 'Tòa nhà B' (phong 10, 11 cung toa B nhung dang bao tri)
-- Mong doi: 8, 9
CALL sp_xem_phong_trong(NULL, TIMESTAMP(@d, '07:00:00'), TIMESTAMP(@d, '08:00:00'), NULL, 'Tòa nhà B');

-- CA15: ket hop: 2 phong dang ban cung luc (2, 7) va can 6 cho
-- Mong doi: 3, 4, 5, 6, 8, 9
CALL sp_xem_phong_trong(NULL, TIMESTAMP(@d + INTERVAL 2 DAY, '09:45:00'), TIMESTAMP(@d + INTERVAL 2 DAY, '11:15:00'), 6, NULL);

-- ==========================================
-- CA BAO LOI: bo dau "-- " o dau dong CALL roi chay TUNG DONG (dat con tro vao dong, Ctrl+Enter).
-- Mong doi: Error Code 1644 kem dung thong bao.
-- ==========================================
-- CA16: thieu gio tra -> "Vui lòng nhập đầy đủ khung giờ..."
-- CALL sp_xem_phong_trong(NULL, '2027-01-04 09:00:00', NULL, NULL, NULL);
-- CA17: gio tra bang gio nhan -> "Vui lòng nhập đầy đủ khung giờ..."
-- CALL sp_xem_phong_trong(NULL, '2027-01-04 09:00:00', '2027-01-04 09:00:00', NULL, NULL);
-- CA18: gio tra truoc gio nhan -> "Vui lòng nhập đầy đủ khung giờ..."
-- CALL sp_xem_phong_trong(NULL, '2027-01-04 09:00:00', '2027-01-04 08:00:00', NULL, NULL);
-- CA19: suc chua 0 -> "Sức chứa tối thiểu phải là số nguyên dương lớn hơn 0"
-- CALL sp_xem_phong_trong(NULL, '2027-01-04 09:00:00', '2027-01-04 10:00:00', 0, NULL);
