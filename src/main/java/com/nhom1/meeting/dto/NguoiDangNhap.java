package com.nhom1.meeting.dto;

import java.io.Serializable;
import java.util.List;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

// Người đang đăng nhập: vừa lưu trong phiên, vừa là dữ liệu trả về cho React.
// Controller khác lấy bằng tham số: @AuthenticationPrincipal NguoiDangNhap toi
public record NguoiDangNhap(Integer maNguoiDung, String hoTen, String email, String vaiTro)
        implements Serializable {

    // Đổi sang dạng Spring Security dùng để kiểm tra quyền
    public Authentication taoXacThuc() {
        return UsernamePasswordAuthenticationToken.authenticated(this, null,
                List.of(new SimpleGrantedAuthority("ROLE_" + vaiTro)));
    }
}
