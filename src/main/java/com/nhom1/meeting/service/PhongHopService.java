package com.nhom1.meeting.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.nhom1.meeting.dto.PhongHopRequest;
import com.nhom1.meeting.dto.PhongHopResponse;
import com.nhom1.meeting.dto.PhongTrongResponse;
import com.nhom1.meeting.exception.LoiNghiepVu;
import com.nhom1.meeting.model.PhongHop;
import com.nhom1.meeting.repository.DatPhongRepository;
import com.nhom1.meeting.repository.PhongHopRepository;
import com.nhom1.meeting.repository.PhongTrongProcedure;

@Service
@Transactional(readOnly = true)
public class PhongHopService {

    private final PhongHopRepository phongHopRepository;
    private final DatPhongRepository datPhongRepository;
    private final PhongTrongProcedure phongTrongProcedure;

    public PhongHopService(
            PhongHopRepository phongHopRepository,
            DatPhongRepository datPhongRepository,
            PhongTrongProcedure phongTrongProcedure) {
        this.phongHopRepository = phongHopRepository;
        this.datPhongRepository = datPhongRepository;
        this.phongTrongProcedure = phongTrongProcedure;
    }

    public List<PhongHopResponse> danhSach() {
        return phongHopRepository.findAll()
                .stream()
                .map(this::chuyenDoiResponse)
                .toList();
    }

    public PhongHopResponse chiTiet(Integer maPhong) {
        return chuyenDoiResponse(timPhongHop(maPhong));
    }

    public List<PhongTrongResponse> timPhongTrong(
            Integer maNguoiDung,
            LocalDateTime gioNhan,
            LocalDateTime gioTra,
            Integer soNguoi,
            String viTri) {

        if (maNguoiDung == null
                || gioNhan == null
                || gioTra == null
                || !gioNhan.isBefore(gioTra)
                || (soNguoi != null && soNguoi <= 0)) {
            throw new LoiNghiepVu(
                    HttpStatus.BAD_REQUEST,
                    "PT01",
                    "Thời gian hoặc số người tham gia không hợp lệ");
        }

        String viTriDaChuanHoa = viTri == null ? null : viTri.trim();

        if (viTriDaChuanHoa != null
                && viTriDaChuanHoa.length() > 150) {
            throw new LoiNghiepVu(
                    HttpStatus.BAD_REQUEST,
                    "PT01",
                    "Vị trí tìm kiếm không được vượt quá 150 ký tự");
        }

        if (viTriDaChuanHoa != null && viTriDaChuanHoa.isEmpty()) {
            viTriDaChuanHoa = null;
        }

        return phongTrongProcedure.timPhongTrong(
                maNguoiDung,
                gioNhan,
                gioTra,
                soNguoi,
                viTriDaChuanHoa);
    }

    @Transactional
    public PhongHopResponse tao(PhongHopRequest request) {
        kiemTraDuLieu(request);

        String tenPhong = request.tenPhong().trim();

        if (phongHopRepository.existsByTenPhong(tenPhong)) {
            throw new LoiNghiepVu(
                    HttpStatus.CONFLICT,
                    "PH01",
                    "Tên phòng họp đã tồn tại");
        }

        PhongHop phongHop = new PhongHop();
        capNhatThongTin(phongHop, request);

        phongHop.setTrangThai(
                request.trangThai() == null || request.trangThai().isBlank()
                        ? "HOAT_DONG"
                        : request.trangThai().trim());

        try {
            return chuyenDoiResponse(
                    phongHopRepository.saveAndFlush(phongHop));
        } catch (DataIntegrityViolationException e) {
            // Hai người cùng tạo một tên phòng: CSDL chặn người đến sau.
            throw new LoiNghiepVu(
                    HttpStatus.CONFLICT,
                    "PH01",
                    "Tên phòng họp đã tồn tại");
        }
    }

    @Transactional
    public PhongHopResponse capNhat(
            Integer maPhong,
            PhongHopRequest request) {

        kiemTraDuLieu(request);

        boolean ngungSuDung = request.trangThai() != null
                && "NGUNG_SU_DUNG".equals(request.trangThai().trim());

        PhongHop phongHop = ngungSuDung
                ? khoaPhongDeCapNhat(maPhong)
                : timPhongHop(maPhong);

        String tenPhong = request.tenPhong().trim();

        if (phongHopRepository.existsByTenPhongAndMaPhongNot(
                tenPhong, maPhong)) {
            throw new LoiNghiepVu(
                    HttpStatus.CONFLICT,
                    "PH01",
                    "Tên phòng họp đã tồn tại");
        }

        if (ngungSuDung) {
            kiemTraConLuotDat(maPhong);
        }

        capNhatThongTin(phongHop, request);

        if (request.trangThai() != null
                && !request.trangThai().isBlank()) {
            phongHop.setTrangThai(request.trangThai().trim());
        }

        try {
            return chuyenDoiResponse(
                    phongHopRepository.saveAndFlush(phongHop));
        } catch (DataIntegrityViolationException e) {
            // Hai người cùng cập nhật thành một tên phòng: CSDL chặn người đến sau.
            throw new LoiNghiepVu(
                    HttpStatus.CONFLICT,
                    "PH01",
                    "Tên phòng họp đã tồn tại");
        }
    }
    @Transactional
    public void ngungSuDung(Integer maPhong) {
        PhongHop phongHop = khoaPhongDeCapNhat(maPhong);

        if ("NGUNG_SU_DUNG".equals(phongHop.getTrangThai())) {
            return;
        }

        kiemTraConLuotDat(maPhong);

        phongHop.setTrangThai("NGUNG_SU_DUNG");
        phongHopRepository.saveAndFlush(phongHop);
    }

    private PhongHop khoaPhongDeCapNhat(Integer maPhong) {
        kiemTraMaPhong(maPhong);

        return phongHopRepository.khoaDeDat(maPhong)
                .orElseThrow(() -> new LoiNghiepVu(
                        HttpStatus.NOT_FOUND,
                        "DL02",
                        "Không tìm thấy phòng họp"));
    }

    private void kiemTraConLuotDat(Integer maPhong) {
        boolean conLuotDat = datPhongRepository
                .existsByPhongHop_MaPhongAndTrangThaiAndThoiGianTraPhongAfter(
                        maPhong,
                        "DA_DAT",
                        LocalDateTime.now());

        if (conLuotDat) {
            throw new LoiNghiepVu(
                    HttpStatus.CONFLICT,
                    "PH03",
                    "Phòng họp vẫn còn lượt đặt chưa kết thúc, không thể ngừng sử dụng");
        }
    }

    private void kiemTraDuLieu(PhongHopRequest request) {
        if (request == null
                || request.tenPhong() == null
                || request.tenPhong().isBlank()
                || request.viTri() == null
                || request.viTri().isBlank()
                || request.sucChua() == null
                || request.sucChua() <= 0) {
            throw new LoiNghiepVu(
                    HttpStatus.BAD_REQUEST,
                    "PH02",
                    "Thông tin phòng họp không hợp lệ hoặc còn thiếu");
        }

        if (request.tenPhong().trim().length() > 100
                || request.viTri().trim().length() > 150
                || (request.moTa() != null
                        && request.moTa().length() > 500)) {
            throw new LoiNghiepVu(
                    HttpStatus.BAD_REQUEST,
                    "PH02",
                    "Thông tin phòng họp vượt quá độ dài cho phép");
        }

        if (request.trangThai() != null
                && !request.trangThai().isBlank()
                && !List.of("HOAT_DONG", "BAO_TRI", "NGUNG_SU_DUNG")
                        .contains(request.trangThai().trim())) {
            throw new LoiNghiepVu(
                    HttpStatus.BAD_REQUEST,
                    "PH02",
                    "Trạng thái phòng họp không hợp lệ");
        }
    }

    private void kiemTraMaPhong(Integer maPhong) {
        if (maPhong == null || maPhong <= 0) {
            throw new LoiNghiepVu(
                    HttpStatus.BAD_REQUEST,
                    "PH02",
                    "Mã phòng họp không hợp lệ");
        }
    }

    private PhongHop timPhongHop(Integer maPhong) {
        kiemTraMaPhong(maPhong);

        return phongHopRepository.findById(maPhong)
                .orElseThrow(() -> new LoiNghiepVu(
                        HttpStatus.NOT_FOUND,
                        "DL02",
                        "Không tìm thấy phòng họp"));
    }

    private void capNhatThongTin(
            PhongHop phongHop,
            PhongHopRequest request) {
        phongHop.setTenPhong(request.tenPhong().trim());
        phongHop.setViTri(request.viTri().trim());
        phongHop.setSucChua(request.sucChua());
        phongHop.setMoTa(
                request.moTa() == null ? null : request.moTa().trim());
    }

    private PhongHopResponse chuyenDoiResponse(PhongHop phongHop) {
        return new PhongHopResponse(
                phongHop.getMaPhong(),
                phongHop.getTenPhong(),
                phongHop.getViTri(),
                phongHop.getSucChua(),
                phongHop.getMoTa(),
                phongHop.getTrangThai());
    }
}