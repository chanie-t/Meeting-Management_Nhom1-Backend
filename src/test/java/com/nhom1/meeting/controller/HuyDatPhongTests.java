package com.nhom1.meeting.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.UUID;
import com.nhom1.meeting.service.DangNhapService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import tools.jackson.databind.ObjectMapper;

// Chỉ chạy với MySQL tạm đã nạp US37. Thủ tục tạo cuộc họp tự COMMIT.
@SpringBootTest(properties = {"ADMIN_EMAIL=", "ADMIN_PASSWORD="})
@AutoConfigureMockMvc
@EnabledIfEnvironmentVariable(named = "STT8_MYSQL_PORT", matches = "[0-9]+")
class HuyDatPhongTests {
    private static final ZoneId GIO_VN = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final java.util.concurrent.atomic.AtomicInteger SO_NGAY = new java.util.concurrent.atomic.AtomicInteger();
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate sql;
    @Autowired DangNhapService dangNhap;
    @Autowired ObjectMapper json;

    private final String ngay = LocalDate.now(GIO_VN).plusYears(6).plusDays(SO_NGAY.incrementAndGet()).toString();

    @BeforeEach
    void chiDungMySqlTam() {
        int port = Integer.parseInt(System.getenv("STT8_MYSQL_PORT"));
        if (port == 3306 || sql.queryForObject("select @@port", Integer.class) != port ||
                !sql.queryForObject("select @@datadir", String.class).contains("us373-")) {
            throw new IllegalStateException("Chỉ chạy trên MySQL tạm");
        }
    }

    private RequestPostProcessor phien(int ma) {
        return authentication(dangNhap.docLai(ma).orElseThrow().taoXacThuc());
    }

    private ResultActions gui(int ma, String path, String body) throws Exception {
        return mvc.perform(post("/api/cuoc-hop" + path).with(phien(ma)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private int tao() throws Exception {
        var response = gui(4, "", """
                {"tieuDe":"STT12-%s","thoiGianBatDau":"%sT09:00:00","thoiGianKetThuc":"%sT10:00:00",
                 "dsNguoiMoi":[15,16]}
                """.formatted(UUID.randomUUID(), ngay, ngay)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        return json.readTree(response).get("maCuocHop").asInt();
    }

    private int dat(int hop) throws Exception {
        var kq = gui(4, "/" + hop + "/dat-phong", """
                {"maPhong":1,"thoiGianNhanPhong":"%sT09:00:00","thoiGianTraPhong":"%sT10:00:00"}
                """.formatted(ngay, ngay)).andExpect(status().isOk()).andReturn().getResponse();
        return json.readTree(kq.getContentAsByteArray()).get("maDatPhong").asInt();
    }

    private ResultActions huy(int toi, int ma, String lyDo) throws Exception {
        return mvc.perform(post("/api/dat-phong/{ma}/huy", ma).with(phien(toi)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"lyDoHuy\":" + json.writeValueAsString(lyDo) + "}"));
    }

    @Test
    void huyGiuCuocHopVaDatLaiCungPhong() throws Exception {
        int hop = tao();
        int ma = dat(hop);
        huy(4, ma, "  Họp online  ").andExpect(status().isNoContent());
        assertEquals(1, sql.queryForObject("""
                select count(*) from dat_phong where ma_dat_phong=? and trang_thai='DA_HUY'
                and ly_do_huy='Họp online'
                """, Integer.class, ma));
        mvc.perform(get("/api/cuoc-hop/{ma}", hop).with(phien(4))).andExpect(status().isOk())
                .andExpect(jsonPath("$.trangThai").value("DA_LEN_LICH"))
                .andExpect(jsonPath("$.datPhong").doesNotExist())
                .andExpect(jsonPath("$.dsNguoiThamDu", hasSize(3)));
        int moi = dat(hop);
        huy(4, ma, "Lý do khác").andExpect(status().isConflict()).andExpect(jsonPath("$.ma").value("CH07"));
        assertEquals("Họp online", sql.queryForObject("select ly_do_huy from dat_phong where ma_dat_phong=?", String.class, ma));
        assertEquals("DA_DAT", sql.queryForObject("select trang_thai from dat_phong where ma_dat_phong=?", String.class, moi));
    }

    @Test
    void batBuocLyDoVaGioiHan500KyTu() throws Exception {
        int ma = dat(tao());
        for (String lyDo : new String[]{null, "", "  "}) {
            huy(4, ma, lyDo).andExpect(status().isBadRequest()).andExpect(jsonPath("$.ma").value("CH04"));
        }
        huy(4, ma, "ộ".repeat(501)).andExpect(status().isBadRequest()).andExpect(jsonPath("$.ma").value("DL01"));
        huy(4, ma, "ộ".repeat(500)).andExpect(status().isNoContent());
    }

    @Test
    void chiNguoiTaoCoQuyenMoiDuocHuy() throws Exception {
        int ma = dat(tao());
        mvc.perform(post("/api/dat-phong/{ma}/huy", ma).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{}")).andExpect(status().isUnauthorized());
        huy(15, ma, "Không họp").andExpect(status().isForbidden());
        huy(5, ma, "Không họp").andExpect(status().isForbidden()).andExpect(jsonPath("$.ma").value("CH01"));
        assertEquals("DA_DAT", sql.queryForObject("select trang_thai from dat_phong where ma_dat_phong=?", String.class, ma));
    }

    @Test
    void khongTimThayLuotDat() throws Exception {
        huy(4, -1, "Đổi phòng").andExpect(status().isNotFound()).andExpect(jsonPath("$.ma").value("DL02"));
    }

    @Test
    void tuChoiKhiDaDenGioHoacSaiTrangThai() throws Exception {
        int hop = tao();
        int ma = dat(hop);
        sql.update("update cuoc_hop set thoi_gian_bat_dau=?, thoi_gian_ket_thuc=? where ma_cuoc_hop=?",
                LocalDateTime.now(GIO_VN).minusMinutes(5), LocalDateTime.now(GIO_VN).plusMinutes(55), hop);
        huy(4, ma, "Đổi phòng").andExpect(status().isConflict()).andExpect(jsonPath("$.ma").value("CH03"));
        sql.update("update cuoc_hop set trang_thai='DANG_DIEN_RA' where ma_cuoc_hop=?", hop);
        huy(4, ma, "Đổi phòng").andExpect(status().isConflict()).andExpect(jsonPath("$.ma").value("CH02"));
        assertEquals("DA_DAT", sql.queryForObject("select trang_thai from dat_phong where ma_dat_phong=?", String.class, ma));
    }
}
