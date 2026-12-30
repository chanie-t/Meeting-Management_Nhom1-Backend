package com.nhom1.meeting.dto;

import java.io.Serializable;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.util.DigestUtils;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.nhom1.meeting.model.NguoiDung;

// Người đang đăng nhập: vừa lưu trong phiên, vừa là dữ liệu trả về cho React.
// Controller khác lấy bằng tham số: @AuthenticationPrincipal NguoiDangNhap toi
// dauMatKhau đổi mỗi khi đổi mật khẩu, dùng để nhận ra phiên đăng nhập bằng mật khẩu cũ. Không trả về React.
public record NguoiDangNhap(Integer maNguoiDung, String hoTen, String email, String vaiTro,
        @JsonIgnore String dauMatKhau) implements Serializable {

    public static NguoiDangNhap tu(NguoiDung nguoiDung) {
        // Không giữ mật khẩu đã mã hóa trong phiên, chỉ giữ dấu của nó để so sánh
        String dau = DigestUtils.md5DigestAsHex(nguoiDung.getMatKhau().getBytes(StandardCharsets.UTF_8));
        return new NguoiDangNhap(nguoiDung.getMaNguoiDung(), nguoiDung.getHoTen(), nguoiDung.getEmail(),
                nguoiDung.getVaiTro().getTenVaiTro(), dau);
    }

    // Đổi sang dạng Spring Security dùng để kiểm tra quyền
    public Authentication taoXacThuc() {
        return UsernamePasswordAuthenticationToken.authenticated(this, null,
                List.of(new SimpleGrantedAuthority("ROLE_" + vaiTro)));
    }
}
