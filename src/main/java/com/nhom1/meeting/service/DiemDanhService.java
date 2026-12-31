package com.nhom1.meeting.service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;

import com.nhom1.meeting.dto.BangDiemDanhResponse;
import com.nhom1.meeting.dto.DiemDanhResponse;
import com.nhom1.meeting.exception.LoiNghiepVu;
import com.nhom1.meeting.model.CuocHop;
import com.nhom1.meeting.repository.CuocHopRepository;
import com.nhom1.meeting.repository.DiemDanhRepository;
import com.nhom1.meeting.repository.DiemDanhRepository.ThongTin;
import org.springframework.stereotype.Service;

import static org.springframework.http.HttpStatus.*;

@Service
public class DiemDanhService {

    private static final ZoneId GIO_VN = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter GIO = DateTimeFormatter.ofPattern("HH:mm 'ngày' dd/MM/yyyy");
    private static final int SO_PHUT = 15;

    private final DiemDanhRepository diemDanh;
    private final CuocHopRepository cuocHop;

    public DiemDanhService(DiemDanhRepository diemDanh, CuocHopRepository cuocHop) {
        this.diemDanh = diemDanh;
        this.cuocHop = cuocHop;
    }

    // Câu UPDATE quyết định có được check-in không. Không được thì mới đọc lại để báo đúng lý do.
    public DiemDanhResponse checkIn(Integer toi, String maQr) {
        LocalDateTime luc = bayGio();
        ThongTin t = tim(toi, maQr);
        if (diemDanh.checkIn(t.maCuocHop(), toi, luc)) {
            return new DiemDanhResponse(t.maCuocHop(), t.tieuDe(), luc);
        }
        t = tim(toi, maQr);
        if ("DA_HUY".equals(t.trangThai())) {
            throw daHuy();
        }
        if ("TU_CHOI".equals(t.phanHoi())) {
            throw new LoiNghiepVu(FORBIDDEN, "DD02", "Bạn đã từ chối lời mời nên không được check-in");
        }
        if (t.checkin() != null) {
            throw new LoiNghiepVu(CONFLICT, "DD04", "Bạn đã check-in cuộc họp này rồi");
        }
        if (ngoaiGio(luc, t.batDau())) {
            throw ngoaiGioCho("check-in", t.batDau());
        }
        throw new LoiNghiepVu(CONFLICT, "CH02", "Cuộc họp đã kết thúc nên không check-in được");
    }

    public DiemDanhResponse checkOut(Integer toi, String maQr) {
        LocalDateTime luc = bayGio();
        ThongTin t = tim(toi, maQr);
        if (diemDanh.checkOut(t.maCuocHop(), toi, luc)) {
            return new DiemDanhResponse(t.maCuocHop(), t.tieuDe(), luc);
        }
        t = tim(toi, maQr);
        if ("DA_HUY".equals(t.trangThai())) {
            throw daHuy();
        }
        if (t.checkin() == null) {
            throw new LoiNghiepVu(CONFLICT, "DD05", "Bạn chưa check-in nên không check-out được");
        }
        if (t.checkout() != null) {
            throw new LoiNghiepVu(CONFLICT, "DD04", "Bạn đã check-out cuộc họp này rồi");
        }
        if (ngoaiGio(luc, t.ketThuc())) {
            throw ngoaiGioCho("check-out", t.ketThuc());
        }
        // Cuộc họp rất ngắn: check-out trùng đúng giây vừa check-in
        throw new LoiNghiepVu(CONFLICT, "DD03", "Bạn vừa check-in, vui lòng thử lại sau vài giây");
    }

    public List<BangDiemDanhResponse> bangDiemDanh(Integer toi, Integer ma) {
        CuocHop h = cuocHop.findById(ma)
                .orElseThrow(() -> new LoiNghiepVu(NOT_FOUND, "DL02", "Không tìm thấy cuộc họp"));
        if (!toi.equals(h.getNguoiTao().getMaNguoiDung())) {
            throw new LoiNghiepVu(FORBIDDEN, "CH01", "Bạn không phải người tạo cuộc họp");
        }
        return diemDanh.bangDiemDanh(ma);
    }

    private ThongTin tim(Integer toi, String maQr) {
        ThongTin t = diemDanh.tim(maQr.strip(), toi).stream().findFirst()
                .orElseThrow(() -> new LoiNghiepVu(NOT_FOUND, "DL02", "Mã QR không đúng"));
        if (t.phanHoi() == null) {
            throw new LoiNghiepVu(FORBIDDEN, "DD01", "Bạn không có trong danh sách tham dự cuộc họp này");
        }
        return t;
    }

    // Bỏ phần lẻ của giây, vì MySQL làm tròn lên khi lưu vào cột DATETIME
    private static LocalDateTime bayGio() {
        return LocalDateTime.now(GIO_VN).truncatedTo(ChronoUnit.SECONDS);
    }

    private static boolean ngoaiGio(LocalDateTime luc, LocalDateTime moc) {
        return luc.isBefore(moc) || luc.isAfter(moc.plusMinutes(SO_PHUT));
    }

    private static LoiNghiepVu ngoaiGioCho(String viec, LocalDateTime moc) {
        return new LoiNghiepVu(CONFLICT, "DD03",
                "Chỉ được " + viec + " trong " + SO_PHUT + " phút, từ " + moc.format(GIO));
    }

    private static LoiNghiepVu daHuy() {
        return new LoiNghiepVu(CONFLICT, "CH02", "Cuộc họp đã bị hủy");
    }
}
