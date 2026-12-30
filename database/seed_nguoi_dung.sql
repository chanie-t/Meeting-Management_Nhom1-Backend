
-- Them 3 vai tro bat buoc
INSERT INTO vai_tro (ten_vai_tro, mo_ta, trang_thai)
VALUES
    ('ADMIN', 'Quan tri vien he thong', 1),
    ('NGUOI_DAT_LICH', 'Nguoi co quyen dat lich hop', 1),
    ('NGUOI_THAM_DU', 'Nguoi tham gia cac cuoc hop', 1)
ON DUPLICATE KEY UPDATE
    mo_ta = VALUES(mo_ta),
    trang_thai = VALUES(trang_thai);

-- Them mot so phong ban mau
INSERT INTO phong_ban (ten_phong_ban, mo_ta, trang_thai)
VALUES
    ('Phong Cong nghe thong tin', 'Phu trach cong nghe va he thong', 1),
    ('Phong Nhan su', 'Phu trach nhan su', 1),
    ('Phong Ke toan', 'Phu trach tai chinh va ke toan', 1),
    ('Phong Hanh chinh', 'Phu trach cong tac hanh chinh', 1)
ON DUPLICATE KEY UPDATE
    mo_ta = VALUES(mo_ta),
    trang_thai = VALUES(trang_thai);
