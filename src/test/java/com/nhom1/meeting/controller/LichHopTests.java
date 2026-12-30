package com.nhom1.meeting.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.LocalDate;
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
class LichHopTests {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate sql;
    @Autowired DangNhapService dangNhap;
    @Autowired ObjectMapper json;

    private final String ngay = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")).plusYears(3).toString();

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

    private String yeuCau(String phong) {
        return yeuCau(phong, null);
    }

    private String yeuCau(String phong, String noiDung) {
        return """
                {"tieuDe":"STT8-%s","thoiGianBatDau":"%sT09:00:00","thoiGianKetThuc":"%sT10:00:00",
                 "dsNguoiMoi":[15,16],"datPhong":%s,"noiDung":%s}
                """.formatted(UUID.randomUUID(), ngay, ngay, phong, json.writeValueAsString(noiDung));
    }

    private int tao() throws Exception {
        var response = gui(4, "", yeuCau("null")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        return json.readTree(response).get("maCuocHop").asInt();
    }

    @Test
    void gioiHanNoiDungCuocHop() throws Exception {
        String hopLe = "ộ".repeat(5000);
        gui(4, "", yeuCau("null", hopLe)).andExpect(status().isOk());
        int truoc = sql.queryForObject("select count(*) from cuoc_hop", Integer.class);
        for (String quaDai : new String[]{hopLe + "a", "a".repeat(70000)}) {
            gui(4, "", yeuCau("null", quaDai)).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.ma").value("DL01"));
        }
        assertEquals(truoc, sql.queryForObject("select count(*) from cuoc_hop", Integer.class));
    }

    @Test
    void timNhanVienVaPhanQuyen() throws Exception {
        mvc.perform(get("/api/nhan-vien")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/nhan-vien").with(phien(15))).andExpect(status().isForbidden());
        mvc.perform(get("/api/nhan-vien").with(phien(1))).andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(30))).andExpect(jsonPath("$[0].matKhau").doesNotExist());
        mvc.perform(get("/api/nhan-vien").param("tuKhoa", "Vũ Ngọc Lan").with(phien(4)))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].maNguoiDung").value(4));
    }

    @Test
    void trungLichVaBoQua() throws Exception {
        String body = """
                {"thoiGianBatDau":"2026-09-07T09:30:00","thoiGianKetThuc":"2026-09-07T10:30:00",
                 "dsNguoiMoi":[5],"boQuaCuocHop":null}
                """;
        gui(4, "/kiem-tra-trung-lich", body).andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2))).andExpect(jsonPath("$[0].maNguoiDung").value(4));
        gui(4, "/kiem-tra-trung-lich", body.replace("null","1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
        gui(4, "/kiem-tra-trung-lich", body.replace("09:30","10:00"))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void taoVaDocDungPhamVi() throws Exception {
        int id = tao();
        String url = "/api/cuoc-hop/" + id;
        mvc.perform(get(url).with(phien(4))).andExpect(status().isOk())
                .andExpect(jsonPath("$.maQrCheckin").isNotEmpty())
                .andExpect(jsonPath("$.dsNguoiThamDu", hasSize(3)));
        mvc.perform(get(url).with(phien(15))).andExpect(status().isOk())
                .andExpect(jsonPath("$.maQrCheckin").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.laNguoiTao").value(false));
        mvc.perform(get(url).with(phien(17))).andExpect(status().isForbidden());
        mvc.perform(get("/api/cuoc-hop").with(phien(15)).param("tuNgay", ngay).param("denNgay", ngay))
                .andExpect(status().isOk()).andExpect(jsonPath("$[*].maCuocHop", org.hamcrest.Matchers.hasItem(id)));
        mvc.perform(get("/api/cuoc-hop").with(phien(19)))
                .andExpect(status().isOk()).andExpect(jsonPath("$[*].maCuocHop",
                        org.hamcrest.Matchers.not(org.hamcrest.Matchers.hasItem(id))));
        assertEquals(2, sql.queryForObject("select count(*) from thong_bao where ma_cuoc_hop=? and loai_thong_bao='MOI_HOP'", Integer.class, id));
    }

    @Test
    void datPhongVaBaoTrungPhong() throws Exception {
        String phong = """
                {"maPhong":3,"thoiGianNhanPhong":"%sT08:45:00","thoiGianTraPhong":"%sT10:15:00"}
                """.formatted(ngay, ngay);
        gui(4, "", yeuCau(phong)).andExpect(status().isOk());
        gui(4, "", yeuCau(phong)).andExpect(status().isConflict()).andExpect(jsonPath("$.ma").value("DP10"));
        gui(4, "", yeuCau("null")).andExpect(status().isOk()).andExpect(jsonPath("$.canhBao").isNotEmpty());
    }

    @Test
    void moiThemVaTuChoiCaNhomNeuTrung() throws Exception {
        int id = tao();
        String path = "/" + id + "/nguoi-tham-du";
        String moi = """
                [{"maNguoiDung":17,"vaiTroHop":"THU_KY"}]
                """;
        gui(15, path, moi).andExpect(status().isForbidden()).andExpect(jsonPath("$.ma").value("CH01"));
        gui(4, path, moi).andExpect(status().isNoContent());
        gui(4, path, """
                [{"maNguoiDung":18,"vaiTroHop":"THANH_VIEN"},{"maNguoiDung":17,"vaiTroHop":"THU_KY"}]
                """).andExpect(status().isConflict()).andExpect(jsonPath("$.ma").value("CH05"));
        assertEquals(4, sql.queryForObject("select count(*) from nguoi_tham_du where ma_cuoc_hop=?", Integer.class, id));
        assertEquals(3, sql.queryForObject("select count(*) from thong_bao where ma_cuoc_hop=?", Integer.class, id));
        assertEquals(1, sql.queryForObject(
                "select count(distinct binary noi_dung) from thong_bao where ma_cuoc_hop=? and loai_thong_bao='MOI_HOP'",
                Integer.class, id));
    }

    @Test
    void ngayQuaKhuVaTaiKhoanKhoa() throws Exception {
        gui(4, "", yeuCau("null").replace(ngay, "2020-01-01"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.ma").value("CH08"));
        gui(4, "", yeuCau("null").replace("15,16","32"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.ma").value("DP05"));
        gui(15, "", yeuCau("null")).andExpect(status().isForbidden());
        mvc.perform(post("/api/cuoc-hop").with(phien(4)).contentType(MediaType.APPLICATION_JSON)
                .content(yeuCau("null"))).andExpect(status().isForbidden());
    }
}
