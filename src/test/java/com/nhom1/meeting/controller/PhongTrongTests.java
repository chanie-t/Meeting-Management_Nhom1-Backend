package com.nhom1.meeting.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.nhom1.meeting.config.SecurityConfig;
import com.nhom1.meeting.model.PhongHop;
import com.nhom1.meeting.repository.DatPhongRepository;
import com.nhom1.meeting.repository.PhongHopRepository;
import com.nhom1.meeting.service.DangNhapService;
import com.nhom1.meeting.service.PhongHopService;

@WebMvcTest(PhongHopController.class)
@Import({ SecurityConfig.class, PhongHopService.class })
@WithMockUser(roles = "ADMIN")
class PhongTrongTests {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    PhongHopRepository phongHopRepository;

    @MockitoBean
    DatPhongRepository datPhongRepository;

    @MockitoBean
    DangNhapService dangNhapService;

    private PhongHop taoPhongHop() {
        PhongHop phongHop = new PhongHop();

        phongHop.setTenPhong("Phong hop A");
        phongHop.setViTri("Tang 2");
        phongHop.setSucChua(20);
        phongHop.setMoTa("Phong hop tieu chuan");
        phongHop.setTrangThai("HOAT_DONG");

        return phongHop;
    }

    @Test
    void timPhongTrongThanhCong() throws Exception {
        LocalDateTime nhanPhong = LocalDateTime.of(2026, 12, 31, 9, 0);
        LocalDateTime traPhong = LocalDateTime.of(2026, 12, 31, 10, 0);

        when(phongHopRepository.timPhongTrong(nhanPhong, traPhong, 5))
                .thenReturn(List.of(taoPhongHop()));

        mvc.perform(get("/api/phong-hop/phong-trong")
                        .param("thoiGianNhanPhong", "2026-12-31T09:00:00")
                        .param("thoiGianTraPhong", "2026-12-31T10:00:00")
                        .param("soNguoi", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].tenPhong").value("Phong hop A"))
                .andExpect(jsonPath("$[0].sucChua").value(20))
                .andExpect(jsonPath("$[0].trangThai").value("HOAT_DONG"));

        verify(phongHopRepository).timPhongTrong(nhanPhong, traPhong, 5);
    }

    @Test
    void khongCoPhongTrongPhuHop() throws Exception {
        when(phongHopRepository.timPhongTrong(
                any(LocalDateTime.class),
                any(LocalDateTime.class),
                eq(5)))
                .thenReturn(List.of());

        mvc.perform(get("/api/phong-hop/phong-trong")
                        .param("thoiGianNhanPhong", "2026-12-31T09:00:00")
                        .param("thoiGianTraPhong", "2026-12-31T10:00:00")
                        .param("soNguoi", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void thoiGianKhongHopLeTraPH02() throws Exception {
        mvc.perform(get("/api/phong-hop/phong-trong")
                        .param("thoiGianNhanPhong", "2026-12-31T11:00:00")
                        .param("thoiGianTraPhong", "2026-12-31T10:00:00")
                        .param("soNguoi", "5"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.ma").value("PH02"));
    }

    @Test
    void soNguoiBangKhongTraPH02() throws Exception {
        mvc.perform(get("/api/phong-hop/phong-trong")
                        .param("thoiGianNhanPhong", "2026-12-31T09:00:00")
                        .param("thoiGianTraPhong", "2026-12-31T10:00:00")
                        .param("soNguoi", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.ma").value("PH02"));
    }

    @Test
    void soNguoiAmTraPH02() throws Exception {
        mvc.perform(get("/api/phong-hop/phong-trong")
                        .param("thoiGianNhanPhong", "2026-12-31T09:00:00")
                        .param("thoiGianTraPhong", "2026-12-31T10:00:00")
                        .param("soNguoi", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.ma").value("PH02"));
    }
}
