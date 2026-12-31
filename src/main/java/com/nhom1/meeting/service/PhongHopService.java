
package com.nhom1.meeting.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.nhom1.meeting.dto.PhongHopRequest;
import com.nhom1.meeting.dto.PhongHopResponse;
import com.nhom1.meeting.exception.LoiNghiepVu;
import com.nhom1.meeting.model.PhongHop;
import com.nhom1.meeting.repository.DatPhongRepository;
import com.nhom1.meeting.repository.PhongHopRepository;

@Service
@Transactional(readOnly = true)
public class PhongHopService {

    private final PhongHopRepository phongHopRepository;
    private final DatPhongRepository datPhongRepository;

    public PhongHopService(
            PhongHopRepository phongHopRepository,
            DatPhongRepository datPhongRepository) {
        this.phongHopRepository = phongHopRepository;
        this.datPhongRepository = datPhongRepository;
    }

    // Danh sach phong hop
    public List<PhongHopResponse> danhSach() {
        return phongHopRepository.findAll()
                .stream()
                .map(this::chuyenDoiResponse)
                .toList();
    }

    // Chi tiet phong hop
    public PhongHopResponse chiTiet(Integer maPhong) {
        return chuyenDoiResponse(timPhongHop(maPhong));
    }

    // Tim phong trong theo thoi gian va so luong nguoi tham gia
    public List<PhongHopResponse> timPhongTrong(
            LocalDateTime thoiGianNhanPhong,
            LocalDateTime thoiGianTraPhong,
            Integer soNguoi) {

        if (thoiGianNhanPhong == null
                || thoiGianTraPhong == null
                || !thoiGianNhanPhong.isBefore(thoiGianTraPhong)
                || soNguoi == null
                || soNguoi <= 0) {
            throw new LoiNghiepVu(
                    HttpStatus.BAD_REQUEST,
                    "PH02",
                    "Thời gian hoặc số người tìm kiếm không hợp lệ");
        }

        return phongHopRepository.timPhongTrong(
                        thoiGianNhanPhong,
                        thoiGianTraPhong,
                        soNguoi)
                .stream()
                .map(this::chuyenDoiResponse)
                .toList();
    }

    // Them phong hop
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

        return chuyenDoiResponse(phongHopRepository.saveAndFlush(phongHop));
    }

    // Cap nhat phong hop
    @Transactional
    public PhongHopResponse capNhat(Integer maPhong, PhongHopRequest request) {
        kiemTraDuLieu(request);

        PhongHop phongHop = timPhongHop(maPhong);
        String tenPhong = request.tenPhong().trim();

        if (phongHopRepository.existsByTenPhongAndMaPhongNot(tenPhong, maPhong)) {
            throw new LoiNghiepVu(
                    HttpStatus.CONFLICT,
                    "PH01",
                    "Tên phòng họp đã tồn tại");
        }

        if (request.trangThai() != null
                && "NGUNG_SU_DUNG".equals(request.trangThai().trim())) {
            kiemTraConLuotDat(maPhong);
        }

        capNhatThongTin(phongHop, request);

        if (request.trangThai() != null && !request.trangThai().isBlank()) {
            phongHop.setTrangThai(request.trangThai().trim());
        }

        return chuyenDoiResponse(phongHopRepository.saveAndFlush(phongHop));
    }

    // Ngung su dung phong hop
    @Transactional
    public void ngungSuDung(Integer maPhong) {
        PhongHop phongHop = timPhongHop(maPhong);

        if ("NGUNG_SU_DUNG".equals(phongHop.getTrangThai())) {
            return;
        }

        kiemTraConLuotDat(maPhong);

        phongHop.setTrangThai("NGUNG_SU_DUNG");
        phongHopRepository.save(phongHop);
    }

    // Kiem tra phong con luot dat hay khong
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

    // Kiem tra du lieu dau vao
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
                || (request.moTa() != null && request.moTa().length() > 500)) {
            throw new LoiNghiepVu(
                    HttpStatus.BAD_REQUEST,
                    "PH02",
                    "Thông tin phòng họp vượt quá độ dài cho phép");
        }

        if (request.trangThai() != null && !request.trangThai().isBlank()
                && !List.of("HOAT_DONG", "BAO_TRI", "NGUNG_SU_DUNG")
                        .contains(request.trangThai().trim())) {
            throw new LoiNghiepVu(
                    HttpStatus.BAD_REQUEST,
                    "PH02",
                    "Trạng thái phòng họp không hợp lệ");
        }
    }

    // Cap nhat thong tin phong hop
    private void capNhatThongTin(PhongHop phongHop, PhongHopRequest request) {
        phongHop.setTenPhong(request.tenPhong().trim());
        phongHop.setViTri(request.viTri().trim());
        phongHop.setSucChua(request.sucChua());
        phongHop.setMoTa(
                request.moTa() == null ? null : request.moTa().trim());
    }

    // Tim phong hop theo ma
    private PhongHop timPhongHop(Integer maPhong) {
        if (maPhong == null || maPhong <= 0) {
            throw new LoiNghiepVu(
                    HttpStatus.BAD_REQUEST,
                    "PH02",
                    "Mã phòng họp không hợp lệ");
        }

        return phongHopRepository.findById(maPhong)
                .orElseThrow(() -> new LoiNghiepVu(
                        HttpStatus.NOT_FOUND,
                        "DL02",
                        "Không tìm thấy phòng họp"));
    }

    // Chuyen doi sang DTO response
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
