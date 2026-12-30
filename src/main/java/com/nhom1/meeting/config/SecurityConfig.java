package com.nhom1.meeting.config;

import java.io.IOException;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

import com.nhom1.meeting.dto.LoiResponse;

import jakarta.servlet.http.HttpServletResponse;
import tools.jackson.databind.ObjectMapper;

@Configuration
public class SecurityConfig {

    private final ObjectMapper json;

    public SecurityConfig(ObjectMapper json) {
        this.json = json;
    }

    // TẠM THỜI: mở mọi API để nhóm làm trước các chức năng.
    // Nhánh feature/dang-nhap sẽ thay bằng đăng nhập và phân quyền.
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http.authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
                // React đọc cookie XSRF-TOKEN rồi gửi lại trong header X-XSRF-TOKEN khi POST, PUT
                .csrf(csrf -> csrf.spa())
                .exceptionHandling(loi -> loi
                        .authenticationEntryPoint((request, response, e) -> traLoi(response,
                                HttpStatus.UNAUTHORIZED, "Q01", "Vui lòng đăng nhập"))
                        .accessDeniedHandler((request, response, e) -> traLoi(response,
                                HttpStatus.FORBIDDEN, "Q02", "Bạn không có quyền thực hiện thao tác này")));
        return http.build();
    }

    private void traLoi(HttpServletResponse response, HttpStatus trangThai, String ma, String thongBao)
            throws IOException {
        response.setStatus(trangThai.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        json.writeValue(response.getWriter(), new LoiResponse(ma, thongBao));
    }
}
