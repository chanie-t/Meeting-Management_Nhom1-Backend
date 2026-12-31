package com.nhom1.meeting.controller;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.nhom1.meeting.dto.NguoiDangNhap;
import com.nhom1.meeting.dto.PhongHopRequest;
import com.nhom1.meeting.dto.PhongHopResponse;
import com.nhom1.meeting.dto.PhongTrongResponse;
import com.nhom1.meeting.service.PhongHopService;

@RestController
@RequestMapping("/api/phong-hop")
public class PhongHopController {

    private final PhongHopService phongHopService;

    public PhongHopController(PhongHopService phongHopService) {
        this.phongHopService = phongHopService;
    }

    @GetMapping
    public List<PhongHopResponse> danhSach() {
        return phongHopService.danhSach();
    }

    @GetMapping("/{maPhong}")
    public PhongHopResponse chiTiet(@PathVariable Integer maPhong) {
        return phongHopService.chiTiet(maPhong);
    }

    @GetMapping("/trong")
    @PreAuthorize("hasRole('NGUOI_DAT_LICH')")
    public List<PhongTrongResponse> timPhongTrong(
            @AuthenticationPrincipal NguoiDangNhap toi,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime gioNhan,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime gioTra,
            @RequestParam(required = false) Integer soNguoi,
            @RequestParam(required = false) String viTri) {

        return phongHopService.timPhongTrong(
                toi == null ? null : toi.maNguoiDung(),
                gioNhan,
                gioTra,
                soNguoi,
                viTri);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public PhongHopResponse tao(@RequestBody PhongHopRequest request) {
        return phongHopService.tao(request);
    }

    @PutMapping("/{maPhong}")
    @PreAuthorize("hasRole('ADMIN')")
    public PhongHopResponse capNhat(
            @PathVariable Integer maPhong,
            @RequestBody PhongHopRequest request) {
        return phongHopService.capNhat(maPhong, request);
    }

    @PostMapping("/{maPhong}/ngung-su-dung")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void ngungSuDung(@PathVariable Integer maPhong) {
        phongHopService.ngungSuDung(maPhong);
    }
}