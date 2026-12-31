package com.nhom1.meeting.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.nhom1.meeting.dto.PhongHopRequest;
import com.nhom1.meeting.dto.PhongHopResponse;
import com.nhom1.meeting.exception.LoiNghiepVu;
import com.nhom1.meeting.model.PhongHop;
import com.nhom1.meeting.repository.PhongHopRepository;

@Service
@Transactional(readOnly = true)
public class PhongHopService {

    private final PhongHopRepository phongHopRepository;

    public PhongHopService(PhongHopRepository phongHopRepository) {
        this.phongHopRepository = phongHopRepository;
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

    // Them phong hop
    @Transactional
    public PhongHopResponse tao(PhongHopRequest request) {
        kiemTraDuLieu(request);

        String tenPhong = request.tenPhong().trim();

        if (phongHopRepository.existsByTenPhong(tenPhong)) {
            throw new LoiNghiepVu(
                    HttpStatus.CONFLICT,
                    "PH01",
                    "Ten phong hop da ton tai");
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
                    "Ten phong hop da ton tai");
        }

        capNhatThongTin(phongHop, request);

        if (request.trangThai() != null && !request.trangThai().isBlank()) {
            phongHop.setTrangThai(request.trangThai().trim());
        }

        return chuyenDoiResponse(phongHopRepository.saveAndFlush(phongHop));
    }

    // Xoa mem phong hop
    @Transactional
    public void xoa(Integer maPhong) {
        PhongHop phongHop = timPhongHop(maPhong);

        if ("NGUNG_SU_DUNG".equals(phongHop.getTrangThai())) {
            throw new LoiNghiepVu(
                    HttpStatus.CONFLICT,
                    "PH02",
                    "Phong hop da ngung su dung");
        }

        phongHop.setTrangThai("NGUNG_SU_DUNG");
        phongHopRepository.save(phongHop);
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
                    "PH03",
                    "Thong tin phong hop khong hop le");
        }

        if (request.tenPhong().trim().length() > 100
                || request.viTri().trim().length() > 150
                || (request.moTa() != null && request.moTa().length() > 500)) {
            throw new LoiNghiepVu(
                    HttpStatus.BAD_REQUEST,
                    "PH03",
                    "Thong tin phong hop vuot qua do dai cho phep");
        }

        if (request.trangThai() != null && !request.trangThai().isBlank()
                && !List.of("HOAT_DONG", "BAO_TRI", "NGUNG_SU_DUNG")
                        .contains(request.trangThai().trim())) {
            throw new LoiNghiepVu(
                    HttpStatus.BAD_REQUEST,
                    "PH03",
                    "Trang thai phong hop khong hop le");
        }
    }

    private void capNhatThongTin(PhongHop phongHop, PhongHopRequest request) {
        phongHop.setTenPhong(request.tenPhong().trim());
        phongHop.setViTri(request.viTri().trim());
        phongHop.setSucChua(request.sucChua());
        phongHop.setMoTa(
                request.moTa() == null ? null : request.moTa().trim());
    }

    private PhongHop timPhongHop(Integer maPhong) {
        if (maPhong == null || maPhong <= 0) {
            throw new LoiNghiepVu(
                    HttpStatus.BAD_REQUEST,
                    "PH03",
                    "Ma phong hop khong hop le");
        }

        return phongHopRepository.findById(maPhong)
                .orElseThrow(() -> new LoiNghiepVu(
                        HttpStatus.NOT_FOUND,
                        "PH04",
                        "Khong tim thay phong hop"));
    }

    private PhongHopResponse chuyenDoiResponse(PhongHop phongHop) {
        return new PhongHopResponse(
                phongHop.getMaPhong(),
                phongHop.getTenPhong(),
                phongHop.getViTri(),
                phongHop.getSucChua(),
                phongHop.getMoTa(),
                phongHop.getTrangThai(),
                phongHop.getNgayTao());
    }
}