-- ==========================================
-- US37.4 - KIEM TRA DU LIEU MAU
-- Chi doc, khong sua du lieu. Chay NGAY SAU insert_nghiep_vu.sql (cac dong 3.x phu thuoc gio hien tai).
-- Cot ket_qua: DAT / LOI
-- ==========================================

SET NAMES utf8mb4;
USE quan_ly_lich_hop;

-- PHAN 1. SO LUONG (COUNT(*) tung bang so voi ke hoach US37.1)
SELECT bang, toi_thieu, thuc_te, IF(thuc_te >= toi_thieu, 'DAT', 'LOI') AS ket_qua
FROM (
    SELECT 'phong_ban' AS bang, 5 AS toi_thieu, (SELECT COUNT(*) FROM phong_ban) AS thuc_te
    UNION ALL SELECT 'vai_tro', 3, (SELECT COUNT(*) FROM vai_tro)
    UNION ALL SELECT 'nguoi_dung', 30, (SELECT COUNT(*) FROM nguoi_dung)
    UNION ALL SELECT 'phong_hop', 10, (SELECT COUNT(*) FROM phong_hop)
    UNION ALL SELECT 'thiet_bi', 20, (SELECT COUNT(*) FROM thiet_bi)
    UNION ALL SELECT 'han_che_dat_phong', 3, (SELECT COUNT(*) FROM han_che_dat_phong)
    UNION ALL SELECT 'cuoc_hop', 50, (SELECT COUNT(*) FROM cuoc_hop)
    UNION ALL SELECT 'nguoi_tham_du', 200, (SELECT COUNT(*) FROM nguoi_tham_du)
    UNION ALL SELECT 'dat_phong', 40, (SELECT COUNT(*) FROM dat_phong)
    UNION ALL SELECT 'dat_thiet_bi', 20, (SELECT COUNT(*) FROM dat_thiet_bi)
    UNION ALL SELECT 'thong_bao', 200, (SELECT COUNT(*) FROM thong_bao)
) t;

-- PHAN 2. QUY TAC NGHIEP VU: so dong vi pham phai bang 0
SELECT ma, noi_dung, vi_pham, IF(vi_pham = 0, 'DAT', 'LOI') AS ket_qua
FROM (
    SELECT 'RB28' AS ma, 'Hai lượt DA_DAT cùng phòng giao giờ' AS noi_dung,
        (SELECT COUNT(*) FROM dat_phong a JOIN dat_phong b ON a.ma_phong = b.ma_phong AND a.ma_dat_phong < b.ma_dat_phong
         WHERE a.trang_thai = 'DA_DAT' AND b.trang_thai = 'DA_DAT'
           AND a.thoi_gian_nhan_phong < b.thoi_gian_tra_phong AND a.thoi_gian_tra_phong > b.thoi_gian_nhan_phong) AS vi_pham
    UNION ALL SELECT 'RB29', 'Khung đặt phòng không bao trọn giờ họp',
        (SELECT COUNT(*) FROM dat_phong dp JOIN cuoc_hop ch USING (ma_cuoc_hop)
         WHERE dp.thoi_gian_nhan_phong > ch.thoi_gian_bat_dau OR dp.thoi_gian_tra_phong < ch.thoi_gian_ket_thuc)
    UNION ALL SELECT 'RB30', 'Số người (gồm người tạo) vượt sức chứa phòng đang giữ',
        (SELECT COUNT(*) FROM dat_phong dp JOIN phong_hop p USING (ma_phong)
         WHERE dp.trang_thai = 'DA_DAT' AND p.suc_chua < (SELECT COUNT(*) FROM nguoi_tham_du n WHERE n.ma_cuoc_hop = dp.ma_cuoc_hop))
    UNION ALL SELECT 'RB31', 'Người tạo/người đặt không phải ADMIN, NGUOI_DAT_LICH',
        (SELECT COUNT(*) FROM cuoc_hop ch JOIN nguoi_dung u ON u.ma_nguoi_dung = ch.ma_nguoi_tao JOIN vai_tro v USING (ma_vai_tro)
         WHERE v.ten_vai_tro NOT IN ('ADMIN', 'NGUOI_DAT_LICH'))
        + (SELECT COUNT(*) FROM dat_phong dp JOIN nguoi_dung u ON u.ma_nguoi_dung = dp.ma_nguoi_dat JOIN vai_tro v USING (ma_vai_tro)
         WHERE v.ten_vai_tro NOT IN ('ADMIN', 'NGUOI_DAT_LICH'))
    UNION ALL SELECT 'RB31', 'Người đặt nằm trong han_che_dat_phong của phòng đó',
        (SELECT COUNT(*) FROM dat_phong dp JOIN han_che_dat_phong h ON h.ma_nguoi_dung = dp.ma_nguoi_dat AND h.ma_phong = dp.ma_phong)
    UNION ALL SELECT 'RB31', 'Tài khoản bị khóa có cuộc họp chưa diễn ra',
        (SELECT COUNT(*) FROM cuoc_hop ch JOIN nguoi_dung u ON u.ma_nguoi_dung = ch.ma_nguoi_tao
         WHERE u.trang_thai = 0 AND ch.trang_thai IN ('DA_LEN_LICH', 'DANG_DIEN_RA'))
    UNION ALL SELECT 'RB22', 'Lượt DA_DAT vào phòng không HOAT_DONG',
        (SELECT COUNT(*) FROM dat_phong dp JOIN phong_hop p USING (ma_phong) WHERE dp.trang_thai = 'DA_DAT' AND p.trang_thai <> 'HOAT_DONG')
    UNION ALL SELECT 'RB32', 'Đặt thiết bị không HOAT_DONG',
        (SELECT COUNT(*) FROM dat_thiet_bi d JOIN thiet_bi t USING (ma_thiet_bi) WHERE d.trang_thai IN ('DA_DAT', 'DANG_SU_DUNG') AND t.trang_thai <> 'HOAT_DONG')
    UNION ALL SELECT 'RB32', 'Cùng một máy ở hai cuộc họp giao giờ (hoặc hai lần trong một cuộc họp)',
        (SELECT COUNT(*) FROM dat_thiet_bi a JOIN dat_thiet_bi b ON a.ma_thiet_bi = b.ma_thiet_bi AND a.ma_dat_thiet_bi < b.ma_dat_thiet_bi
         JOIN cuoc_hop x ON x.ma_cuoc_hop = a.ma_cuoc_hop JOIN cuoc_hop y ON y.ma_cuoc_hop = b.ma_cuoc_hop
         WHERE a.trang_thai <> 'DA_HUY' AND b.trang_thai <> 'DA_HUY'
           AND x.thoi_gian_bat_dau < y.thoi_gian_ket_thuc AND x.thoi_gian_ket_thuc > y.thoi_gian_bat_dau)
    UNION ALL SELECT 'RB33', 'Cuộc họp DA_HUY còn giữ phòng hoặc thiết bị',
        (SELECT COUNT(*) FROM dat_phong dp JOIN cuoc_hop ch USING (ma_cuoc_hop) WHERE ch.trang_thai = 'DA_HUY' AND dp.trang_thai = 'DA_DAT')
        + (SELECT COUNT(*) FROM dat_thiet_bi d JOIN cuoc_hop ch USING (ma_cuoc_hop) WHERE ch.trang_thai = 'DA_HUY' AND d.trang_thai IN ('DA_DAT', 'DANG_SU_DUNG'))
    UNION ALL SELECT 'RB34', 'Buổi con trỏ tới cuộc họp gốc không phải lịch định kỳ',
        (SELECT COUNT(*) FROM cuoc_hop c JOIN cuoc_hop g ON g.ma_cuoc_hop = c.ma_cuoc_hop_goc
         WHERE c.ma_cuoc_hop = g.ma_cuoc_hop OR g.loai_dinh_ky NOT IN ('HANG_TUAN', 'HANG_THANG'))
    UNION ALL SELECT 'RB36', 'Check-in ngoài khoảng [bắt đầu, bắt đầu + 15 phút]',
        (SELECT COUNT(*) FROM nguoi_tham_du n JOIN cuoc_hop ch USING (ma_cuoc_hop)
         WHERE n.thoi_gian_checkin < ch.thoi_gian_bat_dau OR n.thoi_gian_checkin > ch.thoi_gian_bat_dau + INTERVAL 15 MINUTE)
    UNION ALL SELECT 'RB37', 'Check-out ngoài khoảng [kết thúc, kết thúc + 15 phút]',
        (SELECT COUNT(*) FROM nguoi_tham_du n JOIN cuoc_hop ch USING (ma_cuoc_hop)
         WHERE n.thoi_gian_checkout < ch.thoi_gian_ket_thuc OR n.thoi_gian_checkout > ch.thoi_gian_ket_thuc + INTERVAL 15 MINUTE)
    UNION ALL SELECT 'RB38', 'Người TU_CHOI vẫn có check-in',
        (SELECT COUNT(*) FROM nguoi_tham_du WHERE trang_thai_phan_hoi = 'TU_CHOI' AND thoi_gian_checkin IS NOT NULL)
    UNION ALL SELECT 'CT', 'Cuộc họp không có đúng 1 NGUOI_CHU_TRI là người tạo',
        (SELECT COUNT(*) FROM cuoc_hop ch WHERE 1 <> (SELECT COUNT(*) FROM nguoi_tham_du n
         WHERE n.ma_cuoc_hop = ch.ma_cuoc_hop AND n.vai_tro_hop = 'NGUOI_CHU_TRI' AND n.ma_nguoi_dung = ch.ma_nguoi_tao))
    UNION ALL SELECT 'TG', 'Cuộc họp đã qua hơn 1 ngày nhưng chưa HOAN_THANH/DA_HUY',
        (SELECT COUNT(*) FROM cuoc_hop WHERE thoi_gian_ket_thuc < NOW() - INTERVAL 1 DAY AND trang_thai NOT IN ('HOAN_THANH', 'DA_HUY'))
    UNION ALL SELECT 'TG', 'Ngày tạo, phản hồi hoặc thông báo nằm ở tương lai, hoặc tạo sau giờ họp',
        (SELECT COUNT(*) FROM cuoc_hop WHERE ngay_tao > NOW() OR ngay_cap_nhat > NOW() OR ngay_tao > thoi_gian_bat_dau)
        + (SELECT COUNT(*) FROM nguoi_tham_du WHERE thoi_gian_phan_hoi > NOW() OR thoi_gian_checkin > NOW() OR thoi_gian_checkout > NOW())
        + (SELECT COUNT(*) FROM thong_bao WHERE thoi_gian_gui > NOW())
    UNION ALL SELECT 'TG', 'Cuộc họp rơi vào thứ Bảy, Chủ nhật (trừ nhóm G chạy theo giờ hiện tại)',
        (SELECT COUNT(*) FROM cuoc_hop WHERE WEEKDAY(thoi_gian_bat_dau) >= 5 AND ma_cuoc_hop NOT BETWEEN 60 AND 63)
) t;

-- PHAN 3. TINH HUONG CAN CO (US37.1): so dong phai >= 1
SELECT ma, dung_cho, tinh_huong, so_dong, IF(so_dong >= can_co, 'DAT', 'LOI') AS ket_qua
FROM (
    SELECT 'TH01' AS ma, 'US38.1' AS dung_cho, 'Phòng HOAT_DONG còn trống lúc 09:00-10:00 thứ Hai tuần sau' AS tinh_huong, 1 AS can_co,
        (SELECT COUNT(*) FROM phong_hop p WHERE p.trang_thai = 'HOAT_DONG' AND NOT EXISTS (SELECT 1 FROM dat_phong d
          WHERE d.ma_phong = p.ma_phong AND d.trang_thai = 'DA_DAT'
            AND d.thoi_gian_nhan_phong < TIMESTAMP(CURDATE() + INTERVAL (7 - WEEKDAY(CURDATE())) DAY, '10:00:00')
            AND d.thoi_gian_tra_phong > TIMESTAMP(CURDATE() + INTERVAL (7 - WEEKDAY(CURDATE())) DAY, '09:00:00'))) AS so_dong
    UNION ALL SELECT 'TH02', 'US38.1, US39.3', 'Phòng đã có người đặt cùng khung giờ trên', 1,
        (SELECT COUNT(DISTINCT ma_phong) FROM dat_phong d WHERE d.trang_thai = 'DA_DAT'
            AND d.thoi_gian_nhan_phong < TIMESTAMP(CURDATE() + INTERVAL (7 - WEEKDAY(CURDATE())) DAY, '10:00:00')
            AND d.thoi_gian_tra_phong > TIMESTAMP(CURDATE() + INTERVAL (7 - WEEKDAY(CURDATE())) DAY, '09:00:00'))
    UNION ALL SELECT 'TH03', 'US38.3', 'Hai lượt nối tiếp: trả phòng đúng lúc lượt sau nhận phòng', 1,
        (SELECT COUNT(*) FROM dat_phong a JOIN dat_phong b ON a.ma_phong = b.ma_phong AND a.thoi_gian_tra_phong = b.thoi_gian_nhan_phong
         WHERE a.trang_thai = 'DA_DAT' AND b.trang_thai = 'DA_DAT')
    UNION ALL SELECT 'TH04', 'US38.2', 'Phòng BAO_TRI, NGUNG_SU_DUNG', 2, (SELECT COUNT(*) FROM phong_hop WHERE trang_thai <> 'HOAT_DONG')
    UNION ALL SELECT 'TH05', 'US39.2', 'Người dùng bị hạn chế đặt phòng', 1, (SELECT COUNT(DISTINCT ma_nguoi_dung) FROM han_che_dat_phong)
    UNION ALL SELECT 'TH06', 'US39.2', 'Tài khoản bị khóa', 1, (SELECT COUNT(*) FROM nguoi_dung WHERE trang_thai = 0)
    UNION ALL SELECT 'TH07', 'US39.2', 'Tài khoản NGUOI_THAM_DU (không được đặt phòng)', 1, (SELECT COUNT(*) FROM nguoi_dung JOIN vai_tro USING (ma_vai_tro) WHERE ten_vai_tro = 'NGUOI_THAM_DU')
    UNION ALL SELECT 'TH08', 'US39.4', 'Người tham dự trùng lịch ở hai cuộc họp sắp tới (chỉ cảnh báo)', 1,
        (SELECT COUNT(*) FROM nguoi_tham_du a JOIN nguoi_tham_du b ON a.ma_nguoi_dung = b.ma_nguoi_dung AND a.ma_cuoc_hop < b.ma_cuoc_hop
         JOIN cuoc_hop x ON x.ma_cuoc_hop = a.ma_cuoc_hop JOIN cuoc_hop y ON y.ma_cuoc_hop = b.ma_cuoc_hop
         WHERE x.trang_thai = 'DA_LEN_LICH' AND y.trang_thai = 'DA_LEN_LICH'
           AND x.thoi_gian_bat_dau < y.thoi_gian_ket_thuc AND x.thoi_gian_ket_thuc > y.thoi_gian_bat_dau)
    UNION ALL SELECT 'TH09', 'US39.5', 'Thiết bị BAO_TRI, HU_HONG', 2, (SELECT COUNT(DISTINCT trang_thai) FROM thiet_bi WHERE trang_thai <> 'HOAT_DONG')
    UNION ALL SELECT 'TH10', 'US39.5', 'Lượt đặt thiết bị đủ 4 trạng thái', 4, (SELECT COUNT(DISTINCT trang_thai) FROM dat_thiet_bi)
    UNION ALL SELECT 'TH11', 'US40.1, US40.2', 'Cuộc họp DA_LEN_LICH có phòng và thiết bị (để thử hủy)', 1,
        (SELECT COUNT(DISTINCT ch.ma_cuoc_hop) FROM cuoc_hop ch JOIN dat_phong d USING (ma_cuoc_hop) JOIN dat_thiet_bi t USING (ma_cuoc_hop)
         WHERE ch.trang_thai = 'DA_LEN_LICH' AND ch.thoi_gian_bat_dau > NOW() AND d.trang_thai = 'DA_DAT' AND t.trang_thai = 'DA_DAT')
    UNION ALL SELECT 'TH12', 'US40.1', 'Cuộc họp DA_HUY có lý do', 1, (SELECT COUNT(*) FROM cuoc_hop WHERE trang_thai = 'DA_HUY' AND ly_do_huy IS NOT NULL)
    UNION ALL SELECT 'TH13', 'US40.3', 'Hủy đặt phòng nhưng cuộc họp vẫn giữ (không tính TU_GIAI_PHONG)', 1,
        (SELECT COUNT(*) FROM dat_phong d JOIN cuoc_hop ch USING (ma_cuoc_hop) WHERE d.trang_thai = 'DA_HUY' AND ch.trang_thai <> 'DA_HUY' AND d.ly_do_huy NOT LIKE 'TU_GIAI_PHONG%')
    UNION ALL SELECT 'TH14', 'US40.4', 'Cuộc họp DA_LEN_LICH đã đến giờ và có check-in', 1,
        (SELECT COUNT(*) FROM cuoc_hop ch WHERE ch.trang_thai = 'DA_LEN_LICH' AND NOW() BETWEEN ch.thoi_gian_bat_dau AND ch.thoi_gian_ket_thuc
           AND EXISTS (SELECT 1 FROM nguoi_tham_du n WHERE n.ma_cuoc_hop = ch.ma_cuoc_hop AND n.thoi_gian_checkin IS NOT NULL))
    UNION ALL SELECT 'TH15', 'US40.4', 'Cuộc họp DANG_DIEN_RA đã qua giờ kết thúc', 1, (SELECT COUNT(*) FROM cuoc_hop WHERE trang_thai = 'DANG_DIEN_RA' AND thoi_gian_ket_thuc < NOW())
    UNION ALL SELECT 'TH16', 'NM1.4', 'Đang giữ phòng, quá 15 phút, chưa ai check-in', 1,
        (SELECT COUNT(*) FROM dat_phong d JOIN cuoc_hop ch USING (ma_cuoc_hop) WHERE d.trang_thai = 'DA_DAT' AND ch.trang_thai = 'DA_LEN_LICH'
           AND NOW() > ch.thoi_gian_bat_dau + INTERVAL 15 MINUTE
           AND NOT EXISTS (SELECT 1 FROM nguoi_tham_du n WHERE n.ma_cuoc_hop = ch.ma_cuoc_hop AND n.thoi_gian_checkin IS NOT NULL))
    UNION ALL SELECT 'TH17', 'NM3.4', 'Lượt đặt phòng TU_GIAI_PHONG trong quá khứ, nhiều tháng', 3,
        (SELECT COUNT(DISTINCT DATE_FORMAT(ch.thoi_gian_bat_dau, '%Y-%m')) FROM dat_phong d JOIN cuoc_hop ch USING (ma_cuoc_hop) WHERE d.ly_do_huy LIKE 'TU_GIAI_PHONG%')
    UNION ALL SELECT 'TH18', 'NM3.3', 'Phòng to, họp nhỏ: có mặt dưới 50% sức chứa', 3,
        (SELECT COUNT(*) FROM (SELECT d.ma_dat_phong FROM dat_phong d JOIN cuoc_hop ch USING (ma_cuoc_hop) JOIN phong_hop p USING (ma_phong)
           JOIN nguoi_tham_du n ON n.ma_cuoc_hop = ch.ma_cuoc_hop AND n.thoi_gian_checkin IS NOT NULL
         WHERE d.trang_thai = 'DA_DAT' AND ch.trang_thai = 'HOAN_THANH' GROUP BY d.ma_dat_phong, p.suc_chua HAVING COUNT(*) < 0.5 * p.suc_chua) z)
    UNION ALL SELECT 'TH19', 'US41', 'Cuộc họp HOAN_THANH trải trên nhiều tháng', 4, (SELECT COUNT(DISTINCT DATE_FORMAT(thoi_gian_bat_dau, '%Y-%m')) FROM cuoc_hop WHERE trang_thai = 'HOAN_THANH')
    UNION ALL SELECT 'TH20', 'US41', 'Đủ 4 trạng thái cuộc họp', 4, (SELECT COUNT(DISTINCT trang_thai) FROM cuoc_hop)
    UNION ALL SELECT 'TH21', 'US41', 'Người vắng mặt và người từ chối trong v_diem_danh', 1, (SELECT COUNT(*) FROM nguoi_tham_du n JOIN cuoc_hop ch USING (ma_cuoc_hop) WHERE ch.trang_thai = 'HOAN_THANH' AND n.thoi_gian_checkin IS NULL)
    UNION ALL SELECT 'TH22', 'US39.1', 'Cuộc họp không đặt phòng (trực tuyến)', 1, (SELECT COUNT(*) FROM cuoc_hop ch WHERE NOT EXISTS (SELECT 1 FROM dat_phong d WHERE d.ma_cuoc_hop = ch.ma_cuoc_hop))
    UNION ALL SELECT 'TH23', 'US39.1', 'Lịch định kỳ hàng tuần và hàng tháng có buổi con', 2, (SELECT COUNT(DISTINCT g.loai_dinh_ky) FROM cuoc_hop c JOIN cuoc_hop g ON g.ma_cuoc_hop = c.ma_cuoc_hop_goc)
    UNION ALL SELECT 'TH24', 'US40.2', 'Thông báo MOI_HOP, HUY_HOP, CAP_NHAT', 3, (SELECT COUNT(DISTINCT loai_thong_bao) FROM thong_bao)
) t;
