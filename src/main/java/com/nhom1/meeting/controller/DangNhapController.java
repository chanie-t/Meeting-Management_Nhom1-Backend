package com.nhom1.meeting.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.nhom1.meeting.dto.DangNhapRequest;
import com.nhom1.meeting.dto.NguoiDangNhap;
import com.nhom1.meeting.service.DangNhapService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

// UC28: đăng nhập, đăng xuất bằng phiên (session)
@RestController
@RequestMapping("/api")
public class DangNhapController {

    private final DangNhapService dangNhapService;
    private static final SecurityContextRepository NOI_LUU_PHIEN = new HttpSessionSecurityContextRepository();

    public DangNhapController(DangNhapService dangNhapService) {
        this.dangNhapService = dangNhapService;
    }

    @PostMapping("/dang-nhap")
    public NguoiDangNhap dangNhap(@RequestBody DangNhapRequest yeuCau, HttpServletRequest request,
            HttpServletResponse response) {
        NguoiDangNhap nguoiDung = dangNhapService.dangNhap(yeuCau);
        luuPhien(nguoiDung, request, response);
        return nguoiDung;
    }

    // Dùng khi đăng nhập và khi tự đổi mật khẩu
    static void luuPhien(NguoiDangNhap nguoiDung, HttpServletRequest request, HttpServletResponse response) {
        // Đổi mã phiên, để mã phiên cũ không dùng được nữa
        if (request.getSession(false) != null) {
            request.changeSessionId();
        }
        SecurityContext phien = SecurityContextHolder.createEmptyContext();
        phien.setAuthentication(nguoiDung.taoXacThuc());
        SecurityContextHolder.setContext(phien);
        NOI_LUU_PHIEN.saveContext(phien, request, response);
    }

    @PostMapping("/dang-xuat")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void dangXuat(HttpServletRequest request, HttpServletResponse response) {
        new SecurityContextLogoutHandler().logout(request, response, null);
    }

    @GetMapping("/toi")
    public NguoiDangNhap toi(@AuthenticationPrincipal NguoiDangNhap toi) {
        return toi;
    }
}
