package com.nhom1.meeting.service;

import java.time.LocalDateTime;
import java.util.List;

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
                    "Th\u1eddi gian ho\u1eb7c s\u1ed1 ng\u01b0\u1eddi tham gia kh\u00f4ng h\u1ee3p l\u1ec7");
        }

        return phongTrongProcedure.timPhongTrong(
                maNguoiDung,
                gioNhan,
                gioTra,
                soNguoi,
                viTri);
    }

    @Transactional
    public PhongHopResponse tao(PhongHopRequest request) {
        kiemTraDuLieu(request);

        String tenPhong = request.tenPhong().trim();

        if (phongHopRepository.existsByTenPhong(tenPhong)) {
            throw new LoiNghiepVu(
                    HttpStatus.CONFLICT,
                    "PH01",
                    "T\u00ean ph\u00f2ng h\u1ecdp \u0111\u00e3 t\u1ed3n t\u1ea1i");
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
                    "T\u00ean ph\u00f2ng h\u1ecdp \u0111\u00e3 t\u1ed3n t\u1ea1i");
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
                        "Kh\u00f4ng t\u00ecm th\u1ea5y ph\u00f2ng h\u1ecdp"));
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
                    "Ph\u00f2ng h\u1ecdp v\u1eabn c\u00f2n l\u01b0\u1ee3t \u0111\u1eb7t ch\u01b0a k\u1ebft th\u00fac, kh\u00f4ng th\u1ec3 ng\u1eebng s\u1eed d\u1ee5ng");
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
                    "Th\u00f4ng tin ph\u00f2ng h\u1ecdp kh\u00f4ng h\u1ee3p l\u1ec7 ho\u1eb7c c\u00f2n thi\u1ebfu");
        }

        if (request.tenPhong().trim().length() > 100
                || request.viTri().trim().length() > 150
                || (request.moTa() != null
                        && request.moTa().length() > 500)) {
            throw new LoiNghiepVu(
                    HttpStatus.BAD_REQUEST,
                    "PH02",
                    "Th\u00f4ng tin ph\u00f2ng h\u1ecdp v\u01b0\u1ee3t qu\u00e1 \u0111\u1ed9 d\u00e0i cho ph\u00e9p");
        }

        if (request.trangThai() != null
                && !request.trangThai().isBlank()
                && !List.of("HOAT_DONG", "BAO_TRI", "NGUNG_SU_DUNG")
                        .contains(request.trangThai().trim())) {
            throw new LoiNghiepVu(
                    HttpStatus.BAD_REQUEST,
                    "PH02",
                    "Tr\u1ea1ng th\u00e1i ph\u00f2ng h\u1ecdp kh\u00f4ng h\u1ee3p l\u1ec7");
        }
    }

    private void kiemTraMaPhong(Integer maPhong) {
        if (maPhong == null || maPhong <= 0) {
            throw new LoiNghiepVu(
                    HttpStatus.BAD_REQUEST,
                    "PH02",
                    "M\u00e3 ph\u00f2ng h\u1ecdp kh\u00f4ng h\u1ee3p l\u1ec7");
        }
    }

    private PhongHop timPhongHop(Integer maPhong) {
        kiemTraMaPhong(maPhong);

        return phongHopRepository.findById(maPhong)
                .orElseThrow(() -> new LoiNghiepVu(
                        HttpStatus.NOT_FOUND,
                        "DL02",
                        "Kh\u00f4ng t\u00ecm th\u1ea5y ph\u00f2ng h\u1ecdp"));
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