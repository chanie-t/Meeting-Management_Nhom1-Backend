package com.nhom1.meeting.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import com.nhom1.meeting.dto.*;
import com.nhom1.meeting.exception.LoiNghiepVu;
import com.nhom1.meeting.model.*;
import com.nhom1.meeting.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.http.HttpStatus.*;

@Service
@Transactional(readOnly = true)
public class CuocHopService {

    private static final ZoneId GIO_VN = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter GIO_MOI_HOP = DateTimeFormatter.ofPattern("HH:mm 'ngày' dd/MM/yyyy");
    private static final int DO_DAI_NOI_DUNG_TOI_DA = 5000;
    private final CuocHopRepository hop;
    private final NguoiDungRepository nguoi;
    private final NguoiThamDuRepository thamDu;
    private final DatPhongRepository datPhong;
    private final ThongBaoRepository thongBao;
    private final DatPhongHopProcedure thuTuc;
    private final HuyCuocHopProcedure thuTucHuy;

    public CuocHopService(CuocHopRepository hop, NguoiDungRepository nguoi,
            NguoiThamDuRepository thamDu, DatPhongRepository datPhong,
            ThongBaoRepository thongBao, DatPhongHopProcedure thuTuc, HuyCuocHopProcedure thuTucHuy) {
        this.hop = hop;
        this.nguoi = nguoi;
        this.thamDu = thamDu;
        this.datPhong = datPhong;
        this.thongBao = thongBao;
        this.thuTuc = thuTuc;
        this.thuTucHuy = thuTucHuy;
    }

    public List<NhanVienResponse> timNhanVien(String tuKhoa) {
        return nguoi.timNhanVien(tuKhoa.strip());
    }

    public List<CuocHopResponse> danhSach(Integer toi, LocalDate tu, LocalDate den) {
        if ((tu != null && den != null && tu.isAfter(den)) ||
                (den != null && den.getYear() >= 9999)) {
            throw new LoiNghiepVu(BAD_REQUEST, "DL01", "Khoảng ngày không hợp lệ");
        }
        // Tính cả ngày cuối, bao gồm cả cuộc họp kéo dài qua nửa đêm.
        return hop.lichCuaToi(toi, tu == null ? null : tu.atStartOfDay(),
                den == null ? null : den.plusDays(1).atStartOfDay());
    }

    public ChiTietCuocHopResponse chiTiet(Integer toi, Integer ma) {
        CuocHop h = hop.findById(ma).orElseThrow(CuocHopService::khongTimThay);
        boolean chu = h.getNguoiTao().getMaNguoiDung().equals(toi);
        if (!chu && !thamDu.existsById(new NguoiThamDuId(ma, toi))) {
            throw new LoiNghiepVu(FORBIDDEN, "Q02", "Bạn không có quyền xem cuộc họp này");
        }
        var phong = datPhong.phongDangDat(ma).map(d -> new DatPhongResponse(
                d.getMaDatPhong(), d.getPhongHop().getMaPhong(), d.getPhongHop().getTenPhong(),
                d.getThoiGianNhanPhong(), d.getThoiGianTraPhong())).orElse(null);
        return new ChiTietCuocHopResponse(ma, h.getTieuDe(), h.getThoiGianBatDau(),
                h.getThoiGianKetThuc(), h.getTrangThai(), chu, phong == null ? null : phong.tenPhong(),
                h.getNoiDung(), h.getLyDoHuy(), h.getNguoiTao().getHoTen(), thamDu.danhSach(ma),
                phong, chu ? h.getMaQrCheckin() : null);
    }

    public List<NguoiBanResponse> kiemTra(Integer toi, KiemTraTrungLichRequest r) {
        kiemTraGio(r.thoiGianBatDau(), r.thoiGianKetThuc());
        if (r.boQuaCuocHop() != null) {
            var h = hop.findById(r.boQuaCuocHop()).orElseThrow(CuocHopService::khongTimThay);
            kiemTraChu(h, toi);
        }
        Set<Integer> ds = new HashSet<>();
        ds.add(toi);
        if (r.dsNguoiMoi() != null) {
            ds.addAll(r.dsNguoiMoi());
        }
        if (ds.stream().anyMatch(id -> id == null || id <= 0)) {
            throw saiDanhSach();
        }
        return thamDu.timNguoiBan(ds, r.thoiGianBatDau(), r.thoiGianKetThuc(), r.boQuaCuocHop());
    }

    // US39 tự START TRANSACTION, COMMIT hoặc ROLLBACK trên kết nối riêng.
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public TaoCuocHopResponse tao(Integer toi, TaoCuocHopRequest r) {
        kiemTraTieuDeVaNoiDung(r.tieuDe(), r.noiDung());
        kiemTraGio(r.thoiGianBatDau(), r.thoiGianKetThuc());
        var hienTai = LocalDateTime.now(GIO_VN);
        if (r.thoiGianBatDau().isBefore(hienTai)) {
            throw new LoiNghiepVu(BAD_REQUEST, "CH08", "Giờ bắt đầu đã qua");
        }
        var p = r.datPhong();
        if (p != null && (p.maPhong() == null || p.thoiGianNhanPhong() == null || p.thoiGianTraPhong() == null)) {
            throw new LoiNghiepVu(BAD_REQUEST, "DP06", "Vui lòng chọn phòng và nhập đủ giờ nhận, trả");
        }
        if (p != null && p.thoiGianNhanPhong().isBefore(hienTai)) {
            throw new LoiNghiepVu(BAD_REQUEST, "CH08", "Giờ nhận phòng đã qua");
        }
        if (r.dsNguoiMoi() != null && r.dsNguoiMoi().stream().anyMatch(id -> id == null || id <= 0)) {
            throw saiDanhSach();
        }
        return thuTuc.tao(toi, r);
    }

    @Transactional
    public void moiThem(Integer toi, Integer ma, List<MoiNguoiThamDuRequest> ds) {
        CuocHop h = hop.khoaDeMoi(ma).orElseThrow(CuocHopService::khongTimThay);
        kiemTraChu(h, toi);
        if (!"DA_LEN_LICH".equals(h.getTrangThai())) {
            throw new LoiNghiepVu(CONFLICT, "CH02", "Cuộc họp không còn ở trạng thái cho phép");
        }
        if (!h.getThoiGianBatDau().isAfter(LocalDateTime.now(GIO_VN))) {
            throw new LoiNghiepVu(CONFLICT, "CH03", "Đã đến giờ họp");
        }
        if (ds.isEmpty()) {
            throw saiDanhSach();
        }
        Map<Integer, String> vaiTro = new HashMap<>();
        for (var item : ds) {
            if (item == null || item.maNguoiDung() == null ||
                    !("THANH_VIEN".equals(item.vaiTroHop()) || "THU_KY".equals(item.vaiTroHop()))) {
                throw saiDanhSach();
            }
            if (vaiTro.put(item.maNguoiDung(), item.vaiTroHop()) != null) {
                throw trungNguoi();
            }
        }
        if (thamDu.existsByIdMaCuocHopAndIdMaNguoiDungIn(ma, vaiTro.keySet())) {
            throw trungNguoi();
        }
        var khach = nguoi.findAllById(vaiTro.keySet());
        if (khach.size() != ds.size()) {
            throw saiDanhSach();
        }
        if (khach.stream().anyMatch(u -> u.getTrangThai() != 1)) {
            throw new LoiNghiepVu(CONFLICT, "DP05", "Không thể mời tài khoản đã khóa");
        }
        datPhong.phongDangDat(ma).ifPresent(d -> {
            if (thamDu.countByIdMaCuocHop(ma) + ds.size() > d.getPhongHop().getSucChua()) {
                throw new LoiNghiepVu(CONFLICT, "DP09", "Phòng không đủ sức chứa");
            }
        });
        for (var u : khach) {
            var n = new NguoiThamDu();
            n.setId(new NguoiThamDuId(ma, u.getMaNguoiDung()));
            n.setCuocHop(h);
            n.setNguoiDung(u);
            n.setVaiTroHop(vaiTro.get(u.getMaNguoiDung()));
            thamDu.save(n);

            var tb = new ThongBao();
            tb.setCuocHop(h);
            tb.setNguoiNhan(u);
            tb.setLoaiThongBao("MOI_HOP");
            String tieuDe = "Lời mời họp: " + h.getTieuDe();
            tb.setTieuDe(tieuDe.substring(0, Math.min(255, tieuDe.length())));
            tb.setNoiDung("Bạn được mời tham dự cuộc họp lúc " + h.getThoiGianBatDau().format(GIO_MOI_HOP) + ".");
            thongBao.save(tb);
        }
    }

    private static void kiemTraTieuDeVaNoiDung(String tieuDe, String noiDung) {
        if (tieuDe == null || tieuDe.isBlank() || tieuDe.length() > 255) {
            throw new LoiNghiepVu(BAD_REQUEST, "DP01", "Tiêu đề cần từ 1 đến 255 ký tự");
        }
        if (noiDung != null && noiDung.codePointCount(0, noiDung.length()) > DO_DAI_NOI_DUNG_TOI_DA) {
            throw new LoiNghiepVu(BAD_REQUEST, "DL01",
                    "Nội dung cuộc họp không được vượt quá " + DO_DAI_NOI_DUNG_TOI_DA + " ký tự");
        }
    }

    @Transactional
    public void sua(Integer toi, Integer ma, SuaCuocHopRequest r) {
        // Dùng cùng khóa với thao tác mời người và đặt phòng.
        CuocHop h = hop.khoaDeMoi(ma).orElseThrow(CuocHopService::khongTimThay);
        kiemTraChu(h, toi);
        if (!"DA_LEN_LICH".equals(h.getTrangThai())) {
            throw new LoiNghiepVu(CONFLICT, "CH02", "Cuộc họp không còn ở trạng thái cho phép");
        }
        var hienTai = LocalDateTime.now(GIO_VN);
        if (!h.getThoiGianBatDau().isAfter(hienTai)) {
            throw new LoiNghiepVu(CONFLICT, "CH03", "Đã đến giờ họp");
        }
        kiemTraTieuDeVaNoiDung(r.tieuDe(), r.noiDung());
        var batDau = r.thoiGianBatDau();
        var ketThuc = r.thoiGianKetThuc();
        kiemTraGio(batDau, ketThuc);
        if (!batDau.isAfter(hienTai)) {
            throw new LoiNghiepVu(BAD_REQUEST, "CH08", "Giờ bắt đầu đã qua");
        }
        if (batDau.getNano() != 0 || ketThuc.getNano() != 0) {
            throw new LoiNghiepVu(BAD_REQUEST, "DL01", "Vui lòng nhập thời gian đến đơn vị giây");
        }
        boolean doiGio = !batDau.equals(h.getThoiGianBatDau()) || !ketThuc.equals(h.getThoiGianKetThuc());
        if (doiGio) {
            datPhong.phongDangDat(ma).ifPresent(d -> {
                if (batDau.isBefore(d.getThoiGianNhanPhong()) || ketThuc.isAfter(d.getThoiGianTraPhong())) {
                    throw new LoiNghiepVu(CONFLICT, "CH06", "Giờ họp mới vượt khỏi giờ nhận – trả phòng");
                }
            });
        }
        String tieuDe = r.tieuDe().strip();
        if (!doiGio && tieuDe.equals(h.getTieuDe()) && Objects.equals(r.noiDung(), h.getNoiDung())) {
            return;
        }
        h.setTieuDe(tieuDe);
        h.setNoiDung(r.noiDung());
        h.setThoiGianBatDau(batDau);
        h.setThoiGianKetThuc(ketThuc);
        // Hibernate lưu thay đổi trước khi chèn thông báo trong cùng giao dịch.
        thongBao.thongBaoCapNhat(ma, "Cập nhật cuộc họp: " + tieuDe,
                "Lịch họp đã cập nhật, từ " + batDau.format(GIO_MOI_HOP) + " đến " + ketThuc.format(GIO_MOI_HOP) + ".");
    }

    // US40 quản lý toàn bộ giao dịch, kể cả khóa cuộc họp và kiểm tra người tạo.
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public void huy(Integer toi, Integer ma, HuyCuocHopRequest r) {
        String lyDo = r.lyDoHuy();
        if (lyDo == null || lyDo.isBlank()) {
            throw new LoiNghiepVu(BAD_REQUEST, "CH04", "Vui lòng nhập lý do hủy cuộc họp");
        }
        if (lyDo.codePointCount(0, lyDo.length()) > 500) {
            throw new LoiNghiepVu(BAD_REQUEST, "DL01", "Lý do hủy không được vượt quá 500 ký tự");
        }
        thuTucHuy.huy(toi, ma, lyDo.strip());
    }

    private static void kiemTraGio(LocalDateTime batDau, LocalDateTime ketThuc) {
        if (batDau == null || ketThuc == null) {
            throw new LoiNghiepVu(BAD_REQUEST, "DP01", "Vui lòng nhập đủ giờ bắt đầu và giờ kết thúc");
        }
        if (!ketThuc.isAfter(batDau)) {
            throw new LoiNghiepVu(BAD_REQUEST, "DP02", "Giờ kết thúc phải lớn hơn giờ bắt đầu");
        }
    }

    private static void kiemTraChu(CuocHop h, Integer toi) {
        if (!toi.equals(h.getNguoiTao().getMaNguoiDung())) {
            throw new LoiNghiepVu(FORBIDDEN, "CH01", "Bạn không phải người tạo cuộc họp");
        }
    }

    private static LoiNghiepVu saiDanhSach() {
        return new LoiNghiepVu(BAD_REQUEST, "DP04", "Danh sách người tham dự không hợp lệ");
    }

    private static LoiNghiepVu trungNguoi() {
        return new LoiNghiepVu(CONFLICT, "CH05", "Người này đã có trong cuộc họp");
    }

    private static LoiNghiepVu khongTimThay() {
        return new LoiNghiepVu(NOT_FOUND, "DL02", "Không tìm thấy cuộc họp");
    }
}
