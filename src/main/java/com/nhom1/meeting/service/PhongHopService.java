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
                    "Thoi gian hoac so nguoi tham gia khong hop le");
        }

        return phongHopRepository.timPhongTrong(
                        thoiGianNhanPhong,
                        thoiGianTraPhong,
                        soNguoi)
                .stream()
                .map(this::chuyenDoiResponse)
                .toList();
    }

    // Tao phong hop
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

        return chuyenDoiResponse(
                phongHopRepository.saveAndFlush(phongHop));
    }

    // Cap nhat phong hop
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
                    "Ten phong hop da ton tai");
        }

        if (ngungSuDung) {
            kiemTraConLuotDat(maPhong);
        }

        capNhatThongTin(phongHop, request);

        if (request.trangThai() != null
                && !request.trangThai().isBlank()) {
            phongHop.setTrangThai(request.trangThai().trim());
        }

        return chuyenDoiResponse(
                phongHopRepository.saveAndFlush(phongHop));
    }

    // Ngung su dung phong hop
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

    // Khoa phong truoc khi cap nhat trang thai
    private PhongHop khoaPhongDeCapNhat(Integer maPhong) {
        kiemTraMaPhong(maPhong);

        return phongHopRepository.khoaDeDat(maPhong)
                .orElseThrow(() -> new LoiNghiepVu(
                        HttpStatus.NOT_FOUND,
                        "DL02",
                        "Khong tim thay phong hop"));
    }

    // Kiem tra phong con luot dat chua ket thuc hay khong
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
                    "Phong hop van con luot dat chua ket thuc, khong the ngung su dung");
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
                    "Thong tin phong hop khong hop le hoac con thieu");
        }

        if (request.tenPhong().trim().length() > 100
                || request.viTri().trim().length() > 150
                || (request.moTa() != null
                        && request.moTa().length() > 500)) {
            throw new LoiNghiepVu(
                    HttpStatus.BAD_REQUEST,
                    "PH02",
                    "Thong tin phong hop vuot qua do dai cho phep");
        }

        if (request.trangThai() != null
                && !request.trangThai().isBlank()
                && !List.of("HOAT_DONG", "BAO_TRI", "NGUNG_SU_DUNG")
                        .contains(request.trangThai().trim())) {
            throw new LoiNghiepVu(
                    HttpStatus.BAD_REQUEST,
                    "PH02",
                    "Trang thai phong hop khong hop le");
        }
    }

    // Kiem tra ma phong
    private void kiemTraMaPhong(Integer maPhong) {
        if (maPhong == null || maPhong <= 0) {
            throw new LoiNghiepVu(
                    HttpStatus.BAD_REQUEST,
                    "PH02",
                    "Ma phong hop khong hop le");
        }
    }

    // Tim phong hop theo ma
    private PhongHop timPhongHop(Integer maPhong) {
        kiemTraMaPhong(maPhong);

        return phongHopRepository.findById(maPhong)
                .orElseThrow(() -> new LoiNghiepVu(
                        HttpStatus.NOT_FOUND,
                        "DL02",
                        "Khong tim thay phong hop"));
    }

    // Cap nhat thong tin phong hop
    private void capNhatThongTin(
            PhongHop phongHop,
            PhongHopRequest request) {
        phongHop.setTenPhong(request.tenPhong().trim());
        phongHop.setViTri(request.viTri().trim());
        phongHop.setSucChua(request.sucChua());
        phongHop.setMoTa(
                request.moTa() == null ? null : request.moTa().trim());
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