package com.nhom1.meeting.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import com.nhom1.meeting.config.SecurityConfig;
import com.nhom1.meeting.exception.LoiNghiepVu;
import com.nhom1.meeting.model.PhongHop;
import com.nhom1.meeting.repository.DatPhongRepository;
import com.nhom1.meeting.repository.PhongHopRepository;
import com.nhom1.meeting.repository.PhongTrongProcedure;
import com.nhom1.meeting.service.DangNhapService;
import com.nhom1.meeting.service.PhongHopService;

@WebMvcTest(PhongHopController.class)
@Import({ SecurityConfig.class, PhongHopService.class })
@WithMockUser(roles = "ADMIN")
class PhongHopTests {

    @Autowired
    MockMvc mvc;

    @Autowired
    PhongHopService phongHopService;

    @MockitoBean
    PhongHopRepository phongHopRepository;

    @MockitoBean
    DatPhongRepository datPhongRepository;

    @MockitoBean
    PhongTrongProcedure phongTrongProcedure;

    @MockitoBean
    DangNhapService dangNhapService;

    private PhongHop taoPhongHop() {
        PhongHop phongHop = new PhongHop();

        ReflectionTestUtils.setField(phongHop, "maPhong", 1);
        phongHop.setTenPhong("Phong hop A");
        phongHop.setViTri("Tang 2");
        phongHop.setSucChua(20);
        phongHop.setMoTa("Phong hop tieu chuan");
        phongHop.setTrangThai("HOAT_DONG");

        return phongHop;
    }

    // 1. Khong cho cap nhat sang NGUNG_SU_DUNG khi con luot dat
    @Test
    void capNhatNgungSuDungKhiConLuotDatTraPH03() throws Exception {
        when(phongHopRepository.khoaDeDat(1))
                .thenReturn(Optional.of(taoPhongHop()));

        when(datPhongRepository
                .existsByPhongHop_MaPhongAndTrangThaiAndThoiGianTraPhongAfter(
                        any(), any(), any()))
                .thenReturn(true);

        String duLieu = """
                {
                    "tenPhong": "Phong hop A",
                    "viTri": "Tang 2",
                    "sucChua": 20,
                    "moTa": "Phong hop tieu chuan",
                    "trangThai": "NGUNG_SU_DUNG"
                }
                """;

        mvc.perform(put("/api/phong-hop/1")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(duLieu))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.ma").value("PH03"));

        verify(phongHopRepository, never())
                .saveAndFlush(any(PhongHop.class));
    }

    // 2. Khong cho ngung su dung khi con luot dat
    @Test
    void ngungSuDungKhiConLuotDatTraPH03() throws Exception {
        when(phongHopRepository.khoaDeDat(1))
                .thenReturn(Optional.of(taoPhongHop()));

        when(datPhongRepository
                .existsByPhongHop_MaPhongAndTrangThaiAndThoiGianTraPhongAfter(
                        any(), any(), any()))
                .thenReturn(true);

        mvc.perform(post("/api/phong-hop/1/ngung-su-dung")
                        .with(csrf()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.ma").value("PH03"));

        verify(phongHopRepository, never())
                .saveAndFlush(any(PhongHop.class));
    }

    // 3. Ngung su dung thanh cong khi khong con luot dat
    @Test
    void ngungSuDungThanhCong() throws Exception {
        PhongHop phongHop = taoPhongHop();

        when(phongHopRepository.khoaDeDat(1))
                .thenReturn(Optional.of(phongHop));

        when(datPhongRepository
                .existsByPhongHop_MaPhongAndTrangThaiAndThoiGianTraPhongAfter(
                        any(), any(), any()))
                .thenReturn(false);

        mvc.perform(post("/api/phong-hop/1/ngung-su-dung")
                        .with(csrf()))
                .andExpect(status().isNoContent());

        verify(phongHopRepository).saveAndFlush(phongHop);
    }

    // 4. Khong tim thay phong hop
    @Test
    void khongTimThayPhongHopTraDL02() throws Exception {
        when(phongHopRepository.khoaDeDat(99))
                .thenReturn(Optional.empty());

        mvc.perform(post("/api/phong-hop/99/ngung-su-dung")
                        .with(csrf()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.ma").value("DL02"));
    }

    // 5. Ma phong khong hop le
    @Test
    void maPhongKhongHopLeTraPH02() throws Exception {
        mvc.perform(post("/api/phong-hop/0/ngung-su-dung")
                        .with(csrf()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.ma").value("PH02"));
    }

    // 6. Trung ten phong khi luu CSDL tra PH01
    @Test
    void taoPhongTrungTenDoDongThoiTraPH01() throws Exception {
        when(phongHopRepository.existsByTenPhong("Phong hop A"))
                .thenReturn(false);

        when(phongHopRepository.saveAndFlush(any(PhongHop.class)))
                .thenThrow(new DataIntegrityViolationException("duplicate"));

        String duLieu = """
                {
                    "tenPhong": "Phong hop A",
                    "viTri": "Tang 2",
                    "sucChua": 20,
                    "moTa": "Phong hop tieu chuan",
                    "trangThai": "HOAT_DONG"
                }
                """;

        mvc.perform(post("/api/phong-hop")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(duLieu))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.ma").value("PH01"));
    }

    // 7. Trung ten phong khi cap nhat va luu CSDL tra PH01
    @Test
    void capNhatPhongTrungTenDoDongThoiTraPH01() throws Exception {
        when(phongHopRepository.khoaDeDat(1))
                .thenReturn(Optional.of(taoPhongHop()));

        when(phongHopRepository.existsByTenPhongAndMaPhongNot(
                "Phong hop B", 1))
                .thenReturn(false);

        when(phongHopRepository.saveAndFlush(any(PhongHop.class)))
                .thenThrow(new DataIntegrityViolationException("duplicate"));

        String duLieu = """
                {
                    "tenPhong": "Phong hop B",
                    "viTri": "Tang 2",
                    "sucChua": 20,
                    "moTa": "Phong hop tieu chuan",
                    "trangThai": "HOAT_DONG"
                }
                """;

        mvc.perform(put("/api/phong-hop/1")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(duLieu))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.ma").value("PH01"));
    }
    // 7. Vi tri tim kiem dai hon 150 ky tu tra PT01
    @Test
    void viTriTimKiemQua150KyTuTraPT01() {
        LocalDateTime gioNhan = LocalDateTime.now().plusDays(1);
        LocalDateTime gioTra = gioNhan.plusHours(1);
        String viTriQuaDai = "A".repeat(151);

        LoiNghiepVu loi = assertThrows(
                LoiNghiepVu.class,
                () -> phongHopService.timPhongTrong(
                        1, gioNhan, gioTra, null, viTriQuaDai));

        assertEquals("PT01", loi.getMa());

        verify(phongTrongProcedure, never())
                .timPhongTrong(any(), any(), any(), any(), any());
    }

    // 8. Tu dong loai bo khoang trang dau va cuoi cua vi tri
    @Test
    void timPhongTrongTuDongTrimViTri() {
        LocalDateTime gioNhan = LocalDateTime.now().plusDays(1);
        LocalDateTime gioTra = gioNhan.plusHours(1);

        when(phongTrongProcedure.timPhongTrong(
                1, gioNhan, gioTra, null, "Tang 2"))
                .thenReturn(List.of());

        phongHopService.timPhongTrong(
                1, gioNhan, gioTra, null, "  Tang 2  ");

        verify(phongTrongProcedure).timPhongTrong(
                1, gioNhan, gioTra, null, "Tang 2");
    }
}