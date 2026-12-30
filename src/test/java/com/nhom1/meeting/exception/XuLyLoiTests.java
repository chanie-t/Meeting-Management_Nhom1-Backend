package com.nhom1.meeting.exception;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.nhom1.meeting.config.SecurityConfig;
import com.nhom1.meeting.controller.KiemTraController;
import com.nhom1.meeting.service.DangNhapService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

@WebMvcTest(KiemTraController.class)
@Import({ SecurityConfig.class, XuLyLoiTests.ThuController.class })
@WithMockUser
class XuLyLoiTests {

    record Thu(@NotBlank(message = "Vui lòng nhập tên") String ten) {
    }

    @RestController
    static class ThuController {
        @GetMapping("/thu/nghiep-vu")
        void nghiepVu() {
            throw new LoiNghiepVu(HttpStatus.CONFLICT, "PH01", "Tên phòng đã tồn tại");
        }

        @GetMapping("/thu/he-thong")
        void heThong() {
            throw new IllegalStateException("chi tiết nội bộ");
        }

        @PostMapping("/thu")
        Thu them(@Valid @RequestBody Thu thu) {
            return thu;
        }
    }

    @Autowired
    MockMvc mvc;

    // SecurityConfig cần có Service này
    @MockitoBean
    DangNhapService dangNhapService;

    @Test
    void backendChayVaGuiCookieCsrf() throws Exception {
        mvc.perform(get("/api/kiem-tra")).andExpect(status().isOk())
                .andExpect(jsonPath("$.trangThai").value("OK"))
                .andExpect(cookie().exists("XSRF-TOKEN"));
    }

    @Test
    void loiNghiepVuTraDungMa() throws Exception {
        mvc.perform(get("/thu/nghiep-vu")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.ma").value("PH01"))
                .andExpect(jsonPath("$.thongBao").value("Tên phòng đã tồn tại"));
    }

    @Test
    void loiHeThongKhongLoChiTiet() throws Exception {
        mvc.perform(get("/thu/he-thong")).andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.ma").value("HT01"))
                .andExpect(jsonPath("$.thongBao").value("Hệ thống đang gặp lỗi. Vui lòng thử lại"));
    }

    @Test
    void thieuDuLieuTraCauBaoCuaTruong() throws Exception {
        gui("{\"ten\": \" \"}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.ma").value("DL01"))
                .andExpect(jsonPath("$.thongBao").value("Vui lòng nhập tên"));
    }

    @Test
    void saiJsonTra400() throws Exception {
        gui("{sai").andExpect(status().isBadRequest()).andExpect(jsonPath("$.ma").value("DL01"));
    }

    @Test
    void saiDuongDanTra404() throws Exception {
        mvc.perform(get("/api/khong-co")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.ma").value("DL02"));
    }

    @Test
    void thieuCsrfTra403() throws Exception {
        mvc.perform(post("/thu").contentType(MediaType.APPLICATION_JSON).content("{\"ten\": \"A\"}"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.ma").value("Q02"));
    }

    private org.springframework.test.web.servlet.ResultActions gui(String noiDung) throws Exception {
        return mvc.perform(post("/thu").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(noiDung));
    }
}
