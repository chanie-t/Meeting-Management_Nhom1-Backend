package com.nhom1.meeting.repository;

import java.time.LocalDateTime;
import java.util.List;

import com.nhom1.meeting.dto.BangDiemDanhResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

// RB40: điều kiện điểm danh nằm trong WHERE của câu UPDATE, không dùng Trigger. Sai điều kiện thì 0 dòng bị đổi.
@Repository
public class DiemDanhRepository {

    private final JdbcTemplate jdbc;

    public DiemDanhRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // RB36, RB38: trong 15 phút từ giờ bắt đầu, người đã từ chối không được check-in
    public boolean checkIn(Integer maCuocHop, Integer maNguoiDung, LocalDateTime luc) {
        return jdbc.update("""
                UPDATE nguoi_tham_du ntd
                JOIN cuoc_hop ch ON ch.ma_cuoc_hop = ntd.ma_cuoc_hop
                SET ntd.thoi_gian_checkin = ?
                WHERE ntd.ma_cuoc_hop = ? AND ntd.ma_nguoi_dung = ?
                  AND ntd.thoi_gian_checkin IS NULL
                  AND ntd.trang_thai_phan_hoi <> 'TU_CHOI'
                  AND ch.trang_thai IN ('DA_LEN_LICH', 'DANG_DIEN_RA')
                  AND ? BETWEEN ch.thoi_gian_bat_dau AND ch.thoi_gian_bat_dau + INTERVAL 15 MINUTE
                """, luc, maCuocHop, maNguoiDung, luc) == 1;
    }

    // RB37: đã check-in, trong 15 phút từ giờ kết thúc. Lúc này Event có thể đã chuyển cuộc họp sang HOAN_THANH
    public boolean checkOut(Integer maCuocHop, Integer maNguoiDung, LocalDateTime luc) {
        return jdbc.update("""
                UPDATE nguoi_tham_du ntd
                JOIN cuoc_hop ch ON ch.ma_cuoc_hop = ntd.ma_cuoc_hop
                SET ntd.thoi_gian_checkout = ?
                WHERE ntd.ma_cuoc_hop = ? AND ntd.ma_nguoi_dung = ?
                  AND ntd.thoi_gian_checkin < ?
                  AND ntd.thoi_gian_checkout IS NULL
                  AND ch.trang_thai <> 'DA_HUY'
                  AND ? BETWEEN ch.thoi_gian_ket_thuc AND ch.thoi_gian_ket_thuc + INTERVAL 15 MINUTE
                """, luc, maCuocHop, maNguoiDung, luc, luc) == 1;
    }

    public List<ThongTin> tim(String maQrCheckin, Integer maNguoiDung) {
        return jdbc.query("""
                SELECT ch.ma_cuoc_hop, ch.tieu_de, ch.trang_thai, ch.thoi_gian_bat_dau, ch.thoi_gian_ket_thuc,
                       ntd.trang_thai_phan_hoi, ntd.thoi_gian_checkin, ntd.thoi_gian_checkout
                FROM cuoc_hop ch
                LEFT JOIN nguoi_tham_du ntd ON ntd.ma_cuoc_hop = ch.ma_cuoc_hop AND ntd.ma_nguoi_dung = ?
                WHERE ch.ma_qr_checkin = ?
                """, (rs, i) -> new ThongTin(rs.getInt("ma_cuoc_hop"), rs.getString("tieu_de"),
                rs.getString("trang_thai"), rs.getObject("thoi_gian_bat_dau", LocalDateTime.class),
                rs.getObject("thoi_gian_ket_thuc", LocalDateTime.class), rs.getString("trang_thai_phan_hoi"),
                rs.getObject("thoi_gian_checkin", LocalDateTime.class),
                rs.getObject("thoi_gian_checkout", LocalDateTime.class)), maNguoiDung, maQrCheckin);
    }

    // RB39: vắng được tính trong view v_diem_danh, không lưu cột
    public List<BangDiemDanhResponse> bangDiemDanh(Integer maCuocHop) {
        return jdbc.query("""
                SELECT dd.ma_nguoi_dung, nd.ho_ten, dd.vai_tro_hop, dd.thoi_gian_checkin,
                       dd.thoi_gian_checkout, dd.trang_thai_diem_danh
                FROM v_diem_danh dd
                JOIN nguoi_dung nd ON nd.ma_nguoi_dung = dd.ma_nguoi_dung
                WHERE dd.ma_cuoc_hop = ?
                ORDER BY dd.ma_nguoi_dung
                """, (rs, i) -> new BangDiemDanhResponse(rs.getInt("ma_nguoi_dung"), rs.getString("ho_ten"),
                rs.getString("vai_tro_hop"), rs.getObject("thoi_gian_checkin", LocalDateTime.class),
                rs.getObject("thoi_gian_checkout", LocalDateTime.class), rs.getString("trang_thai_diem_danh")),
                maCuocHop);
    }

    // phanHoi là null khi người này không có trong danh sách tham dự
    public record ThongTin(Integer maCuocHop, String tieuDe, String trangThai, LocalDateTime batDau,
            LocalDateTime ketThuc, String phanHoi, LocalDateTime checkin, LocalDateTime checkout) {
    }
}
