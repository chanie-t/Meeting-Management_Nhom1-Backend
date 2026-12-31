package com.nhom1.meeting.controller;

import java.util.List;

import com.nhom1.meeting.dto.BangDiemDanhResponse;
import com.nhom1.meeting.dto.DiemDanhRequest;
import com.nhom1.meeting.dto.DiemDanhResponse;
import com.nhom1.meeting.dto.NguoiDangNhap;
import com.nhom1.meeting.service.DiemDanhService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class DiemDanhController {

    private final DiemDanhService service;

    public DiemDanhController(DiemDanhService service) {
        this.service = service;
    }

    @PostMapping("/diem-danh/check-in")
    public DiemDanhResponse checkIn(@AuthenticationPrincipal NguoiDangNhap toi,
            @Valid @RequestBody DiemDanhRequest yeuCau) {
        return service.checkIn(toi.maNguoiDung(), yeuCau.maQrCheckin());
    }

    @PostMapping("/diem-danh/check-out")
    public DiemDanhResponse checkOut(@AuthenticationPrincipal NguoiDangNhap toi,
            @Valid @RequestBody DiemDanhRequest yeuCau) {
        return service.checkOut(toi.maNguoiDung(), yeuCau.maQrCheckin());
    }

    @GetMapping("/cuoc-hop/{ma}/diem-danh")
    public List<BangDiemDanhResponse> bangDiemDanh(@AuthenticationPrincipal NguoiDangNhap toi,
            @PathVariable Integer ma) {
        return service.bangDiemDanh(toi.maNguoiDung(), ma);
    }
}
