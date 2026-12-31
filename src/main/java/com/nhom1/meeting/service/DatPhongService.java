package com.nhom1.meeting.service;

import java.time.LocalDateTime;
import java.time.ZoneId;

import com.nhom1.meeting.dto.DatPhongKemRequest;
import com.nhom1.meeting.dto.HuyDatPhongRequest;
import com.nhom1.meeting.dto.KetQuaDatPhong;
import com.nhom1.meeting.exception.LoiNghiepVu;
import com.nhom1.meeting.model.DatPhong;
import com.nhom1.meeting.model.HanCheDatPhongId;
import com.nhom1.meeting.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.http.HttpStatus.*;

@Service
public class DatPhongService {
    private static final ZoneId GIO_VN = ZoneId.of("Asia/Ho_Chi_Minh");
    private final PhongHopRepository phong;
    private final CuocHopRepository hop;
    private final DatPhongRepository datPhong;
    private final HanCheDatPhongRepository hanChe;
    private final NguoiThamDuRepository thamDu;

    public DatPhongService(PhongHopRepository phong, CuocHopRepository hop,
            DatPhongRepository datPhong, HanCheDatPhongRepository hanChe, NguoiThamDuRepository thamDu) {
        this.phong = phong;
        this.hop = hop;
        this.datPhong = datPhong;
        this.hanChe = hanChe;
        this.thamDu = thamDu;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public KetQuaDatPhong dat(Integer toi, Integer ma, DatPhongKemRequest r) {
        var nhan = r.thoiGianNhanPhong();
        var tra = r.thoiGianTraPhong();
        if (r.maPhong() == null || nhan == null || tra == null) {
            throw new LoiNghiepVu(BAD_REQUEST, "DP06", "Vui lòng chọn phòng và nhập đủ giờ nhận, trả");
        }
        // Khóa phòng như US39, rồi khóa cuộc họp để ngăn đặt hai phòng khác nhau cho cùng một cuộc họp.
        var p = phong.khoaDeDat(r.maPhong());
        var h = hop.khoaDeMoi(ma).orElseThrow(() ->
                new LoiNghiepVu(NOT_FOUND, "DL02", "Không tìm thấy cuộc họp"));
        if (!toi.equals(h.getNguoiTao().getMaNguoiDung())) {
            throw new LoiNghiepVu(FORBIDDEN, "CH01", "Bạn không phải người tạo cuộc họp");
        }
        if (!"DA_LEN_LICH".equals(h.getTrangThai())) {
            throw new LoiNghiepVu(CONFLICT, "CH02", "Cuộc họp không còn ở trạng thái cho phép");
        }
        var hienTai = LocalDateTime.now(GIO_VN);
        if (!h.getThoiGianBatDau().isAfter(hienTai)) {
            throw new LoiNghiepVu(CONFLICT, "CH03", "Đã đến giờ họp");
        }
        if (nhan.isBefore(hienTai)) {
            throw new LoiNghiepVu(BAD_REQUEST, "CH08", "Giờ nhận phòng đã qua");
        }
        if (datPhong.phongDangDat(ma).isPresent()) {
            throw new LoiNghiepVu(CONFLICT, "CH09", "Cuộc họp đã có phòng, cần hủy phòng cũ trước");
        }
        if (hanChe.existsById(new HanCheDatPhongId(toi, r.maPhong()))) {
            throw new LoiNghiepVu(FORBIDDEN, "DP07", "Bạn không được phép đặt phòng họp này");
        }
        if (p.isEmpty() || !"HOAT_DONG".equals(p.get().getTrangThai())) {
            throw new LoiNghiepVu(CONFLICT, "DP08", "Phòng không tồn tại hoặc không hoạt động");
        }
        if (thamDu.countByIdMaCuocHop(ma) > p.get().getSucChua()) {
            throw new LoiNghiepVu(CONFLICT, "DP09", "Phòng không đủ sức chứa");
        }
        if (datPhong.trungGio(r.maPhong(), nhan, tra)) {
            throw new LoiNghiepVu(CONFLICT, "DP10", "Phòng họp đã được đặt trong khung giờ này");
        }
        if (!tra.isAfter(nhan)) {
            throw new LoiNghiepVu(BAD_REQUEST, "DP11", "Giờ trả phòng phải sau giờ nhận");
        }
        if (nhan.isAfter(h.getThoiGianBatDau()) || tra.isBefore(h.getThoiGianKetThuc())) {
            throw new LoiNghiepVu(BAD_REQUEST, "DP12", "Thời gian đặt phòng phải bao trọn cuộc họp");
        }
        var d = new DatPhong();
        d.setCuocHop(h);
        d.setPhongHop(p.get());
        d.setNguoiDat(h.getNguoiTao());
        d.setThoiGianNhanPhong(nhan);
        d.setThoiGianTraPhong(tra);
        return new KetQuaDatPhong(datPhong.save(d).getMaDatPhong());
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void huy(Integer toi, Integer ma, HuyDatPhongRequest r) {
        String lyDo = r.lyDoHuy();
        if (lyDo == null || lyDo.isBlank()) {
            throw new LoiNghiepVu(BAD_REQUEST, "CH04", "Vui lòng nhập lý do hủy đặt phòng");
        }
        if (lyDo.codePointCount(0, lyDo.length()) > 500) {
            throw new LoiNghiepVu(BAD_REQUEST, "DL01", "Lý do hủy không được vượt quá 500 ký tự");
        }

        // Khóa cuộc họp trước khi đọc trạng thái lượt đặt, cùng thứ tự với hủy cuộc họp.
        var h = datPhong.timMaCuocHop(ma).flatMap(hop::khoaDeMoi).orElseThrow(() ->
                new LoiNghiepVu(NOT_FOUND, "DL02", "Không tìm thấy lượt đặt phòng"));
        if (!toi.equals(h.getNguoiTao().getMaNguoiDung())) {
            throw new LoiNghiepVu(FORBIDDEN, "CH01", "Bạn không phải người tạo cuộc họp");
        }
        var d = datPhong.findById(ma).orElseThrow(() ->
                new LoiNghiepVu(NOT_FOUND, "DL02", "Không tìm thấy lượt đặt phòng"));
        if ("DA_HUY".equals(d.getTrangThai())) {
            throw new LoiNghiepVu(CONFLICT, "CH07", "Lượt đặt phòng này đã hủy");
        }
        if (!"DA_LEN_LICH".equals(h.getTrangThai())) {
            throw new LoiNghiepVu(CONFLICT, "CH02", "Cuộc họp không còn ở trạng thái cho phép");
        }
        if (!h.getThoiGianBatDau().isAfter(LocalDateTime.now(GIO_VN))) {
            throw new LoiNghiepVu(CONFLICT, "CH03", "Đã đến giờ họp, không hủy được");
        }
        d.setTrangThai("DA_HUY");
        d.setLyDoHuy(lyDo.strip());
    }
}
