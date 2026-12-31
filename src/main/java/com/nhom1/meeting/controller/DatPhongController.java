package com.nhom1.meeting.controller;

import com.nhom1.meeting.dto.HuyDatPhongRequest;
import com.nhom1.meeting.dto.NguoiDangNhap;
import com.nhom1.meeting.service.DatPhongService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/dat-phong")
public class DatPhongController {
    private final DatPhongService service;

    public DatPhongController(DatPhongService service) {
        this.service = service;
    }

    @PostMapping("/{ma}/huy")
    @PreAuthorize("hasRole('NGUOI_DAT_LICH')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void huy(@AuthenticationPrincipal NguoiDangNhap toi, @PathVariable Integer ma,
            @RequestBody HuyDatPhongRequest yeuCau) {
        service.huy(toi.maNguoiDung(), ma, yeuCau);
    }
}
