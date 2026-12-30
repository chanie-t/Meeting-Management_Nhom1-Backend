package com.nhom1.meeting.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.nhom1.meeting.dto.DoiMatKhauRequest;
import com.nhom1.meeting.dto.NguoiDangNhap;
import com.nhom1.meeting.service.NguoiDungService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

// Tài khoản của chính mình: vai trò nào cũng dùng được
@RestController
@RequestMapping("/api/toi")
public class TaiKhoanController {

    private final NguoiDungService nguoiDungService;

    public TaiKhoanController(NguoiDungService nguoiDungService) {
        this.nguoiDungService = nguoiDungService;
    }

    // Máy đang dùng vẫn đăng nhập, các máy khác bị đăng xuất (KiemTraPhienFilter)
    @PutMapping("/mat-khau")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void doiMatKhau(@AuthenticationPrincipal NguoiDangNhap toi, @RequestBody DoiMatKhauRequest yeuCau,
            HttpServletRequest request, HttpServletResponse response) {
        NguoiDangNhap moi = nguoiDungService.doiMatKhau(toi.maNguoiDung(), yeuCau);
        DangNhapController.luuPhien(moi, request, response);
    }
}
