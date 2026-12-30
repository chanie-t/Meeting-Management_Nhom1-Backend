package com.nhom1.meeting.config;

import java.io.IOException;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.hierarchicalroles.RoleHierarchy;
import org.springframework.security.access.hierarchicalroles.RoleHierarchyImpl;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;

import com.nhom1.meeting.dto.LoiResponse;
import com.nhom1.meeting.service.DangNhapService;

import jakarta.servlet.http.HttpServletResponse;
import tools.jackson.databind.ObjectMapper;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    private final ObjectMapper json;

    public SecurityConfig(ObjectMapper json) {
        this.json = json;
    }

    // Mọi API đều cần đăng nhập, trừ các API liệt kê ở đây.
    // API cần vai trò cao hơn thì ghi trên Controller, ví dụ: @PreAuthorize("hasRole('ADMIN')")
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, DangNhapService dangNhapService,
            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver xuLyLoi) throws Exception {
        http.authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.POST, "/api/dang-nhap").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/kiem-tra").permitAll()
                .anyRequest().authenticated())
                // Đăng xuất do DangNhapController xử lý
                .logout(dangXuat -> dangXuat.disable())
                // React tự nhớ trang cần quay lại, không tạo phiên cho người chưa đăng nhập
                .requestCache(luu -> luu.disable())
                // React đọc cookie XSRF-TOKEN rồi gửi lại trong header X-XSRF-TOKEN khi POST, PUT
                .csrf(csrf -> csrf.spa())
                .addFilterBefore(new KiemTraPhienFilter(dangNhapService, xuLyLoi),
                        AnonymousAuthenticationFilter.class)
                .exceptionHandling(loi -> loi
                        .authenticationEntryPoint((request, response, e) -> traLoi(response,
                                HttpStatus.UNAUTHORIZED, "Q01", "Vui lòng đăng nhập"))
                        .accessDeniedHandler((request, response, e) -> traLoi(response,
                                HttpStatus.FORBIDDEN, "Q02", "Bạn không có quyền thực hiện thao tác này")));
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // ADMIN làm được mọi việc của NGUOI_DAT_LICH, NGUOI_DAT_LICH làm được mọi việc của NGUOI_THAM_DU
    @Bean
    static RoleHierarchy roleHierarchy() {
        return RoleHierarchyImpl.withDefaultRolePrefix()
                .role("ADMIN").implies("NGUOI_DAT_LICH")
                .role("NGUOI_DAT_LICH").implies("NGUOI_THAM_DU")
                .build();
    }

    private void traLoi(HttpServletResponse response, HttpStatus trangThai, String ma, String thongBao)
            throws IOException {
        response.setStatus(trangThai.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        json.writeValue(response.getWriter(), new LoiResponse(ma, thongBao));
    }
}
