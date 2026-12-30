package com.nhom1.meeting.config;

import java.io.IOException;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;

import com.nhom1.meeting.dto.NguoiDangNhap;
import com.nhom1.meeting.service.DangNhapService;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

// Mỗi request đọc lại tài khoản từ CSDL, để khóa tài khoản, đổi vai trò, đổi mật khẩu có tác dụng ngay.
// Không đặt @Component: SecurityConfig tự tạo và gắn vào chuỗi bảo mật.
class KiemTraPhienFilter extends OncePerRequestFilter {

    private final DangNhapService dangNhapService;
    private final HandlerExceptionResolver xuLyLoi;

    KiemTraPhienFilter(DangNhapService dangNhapService, HandlerExceptionResolver xuLyLoi) {
        this.dangNhapService = dangNhapService;
        this.xuLyLoi = xuLyLoi;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication xacThuc = SecurityContextHolder.getContext().getAuthentication();
        if (xacThuc != null && xacThuc.getPrincipal() instanceof NguoiDangNhap cu) {
            NguoiDangNhap moi;
            try {
                moi = dangNhapService.docLai(cu.maNguoiDung())
                        .filter(n -> n.dauMatKhau().equals(cu.dauMatKhau())).orElse(null);
            } catch (RuntimeException e) {
                // Lỗi trong filter không tự tới XuLyLoi, phải chuyển sang để trả đúng kiểu báo lỗi chung
                xuLyLoi.resolveException(request, response, null, e);
                return;
            }

            SecurityContext phien = SecurityContextHolder.createEmptyContext();
            if (moi != null) {
                phien.setAuthentication(moi.taoXacThuc());
            } else {
                // Tài khoản đã bị khóa, không còn, hoặc đã đổi mật khẩu ở máy khác: hủy phiên, coi như chưa đăng nhập
                HttpSession session = request.getSession(false);
                if (session != null) {
                    session.invalidate();
                }
            }
            SecurityContextHolder.setContext(phien);
        }
        chain.doFilter(request, response);
    }
}
