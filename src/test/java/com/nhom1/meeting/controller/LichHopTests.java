package com.nhom1.meeting.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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

// Chỉ chạy với MySQL tạm đã nạp US37. Các thủ tục tạo và hủy cuộc họp tự COMMIT.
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

    private ResultActions dat(int toi, int ma, int phong, String nhan, String tra) throws Exception {
        return gui(toi, "/" + ma + "/dat-phong", """
                {"maPhong":%d,"thoiGianNhanPhong":"%sT%s:00","thoiGianTraPhong":"%sT%s:00"}
                """.formatted(phong, ngay, nhan, ngay, tra));
    }

    @Test
    void datPhongChoCuocHopDaTao() throws Exception {
        int ma = tao();
        gui(4, "/" + ma + "/dat-phong", "{}").andExpect(status().isBadRequest()).andExpect(jsonPath("$.ma").value("DP06"));
        dat(5, ma, 1, "08:45", "10:15").andExpect(status().isForbidden()).andExpect(jsonPath("$.ma").value("CH01"));
        dat(4, ma, 99999, "08:45", "10:15").andExpect(status().isConflict()).andExpect(jsonPath("$.ma").value("DP08"));
        dat(4, ma, 1, "10:15", "08:45").andExpect(status().isBadRequest()).andExpect(jsonPath("$.ma").value("DP11"));
        dat(4, ma, 1, "09:15", "10:15").andExpect(status().isBadRequest()).andExpect(jsonPath("$.ma").value("DP12"));
        int truoc = sql.queryForObject("select count(*) from cuoc_hop", Integer.class);
        dat(4, ma, 1, "09:00", "10:00").andExpect(status().isOk()).andExpect(jsonPath("$.maDatPhong").isNumber());
        assertEquals(truoc, sql.queryForObject("select count(*) from cuoc_hop", Integer.class));
        dat(4, ma, 2, "09:00", "10:00").andExpect(status().isConflict()).andExpect(jsonPath("$.ma").value("CH09"));
        dat(4, tao(), 1, "08:45", "10:15").andExpect(status().isConflict()).andExpect(jsonPath("$.ma").value("DP10"));
    }

    @Test
    void nguoiTaoBiHaVaiTroKhongDuocDatPhong() throws Exception {
        int ma = tao();
        var phienCu = phien(4);
        int vaiTroCu = sql.queryForObject("select ma_vai_tro from nguoi_dung where ma_nguoi_dung=4", Integer.class);
        try {
            sql.update("update nguoi_dung set ma_vai_tro=3 where ma_nguoi_dung=4");
            mvc.perform(post("/api/cuoc-hop/{ma}/dat-phong", ma).with(phienCu).with(csrf())
                    .contentType(MediaType.APPLICATION_JSON).content("""
                        {"maPhong":2,"thoiGianNhanPhong":"%sT09:00:00","thoiGianTraPhong":"%sT10:00:00"}
                        """.formatted(ngay, ngay)))
                    .andExpect(status().isForbidden());
        } finally {
            sql.update("update nguoi_dung set ma_vai_tro=? where ma_nguoi_dung=4", vaiTroCu);
        }
        assertEquals(0, sql.queryForObject("select count(*) from dat_phong where ma_cuoc_hop=?", Integer.class, ma));
    }

    @Test
    void tuChoiDatPhongKhiGioNhanDaQua() throws Exception {
        int ma = tao();
        gui(4, "/" + ma + "/dat-phong", phongCoGioNhanDaQua())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.ma").value("CH08"))
                .andExpect(jsonPath("$.thongBao").value("Giờ nhận phòng đã qua"));
        assertEquals(0, sql.queryForObject("select count(*) from dat_phong where ma_cuoc_hop=?", Integer.class, ma));
    }

    @Test
    void tuChoiTaoLichKemPhongKhiGioNhanDaQua() throws Exception {
        int soHop = sql.queryForObject("select count(*) from cuoc_hop", Integer.class);
        int soDat = sql.queryForObject("select count(*) from dat_phong", Integer.class);
        gui(4, "", yeuCau(phongCoGioNhanDaQua()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.ma").value("CH08"))
                .andExpect(jsonPath("$.thongBao").value("Giờ nhận phòng đã qua"));
        assertEquals(soHop, sql.queryForObject("select count(*) from cuoc_hop", Integer.class));
        assertEquals(soDat, sql.queryForObject("select count(*) from dat_phong", Integer.class));
    }

    private String phongCoGioNhanDaQua() {
        var nhan = LocalDateTime.now(ZoneId.of("Asia/Ho_Chi_Minh")).minusMinutes(5).withNano(0);
        return """
                {"maPhong":2,"thoiGianNhanPhong":"%s","thoiGianTraPhong":"%sT10:00:00"}
                """.formatted(nhan, ngay);
    }

    @Test
    void tuChoiDatPhongKhiDaDenGioHop() throws Exception {
        int ma = tao();
        var batDau = LocalDateTime.now(ZoneId.of("Asia/Ho_Chi_Minh")).minusMinutes(1).withNano(0);
        var ketThuc = batDau.plusHours(1);
        sql.update("update cuoc_hop set thoi_gian_bat_dau=?, thoi_gian_ket_thuc=? where ma_cuoc_hop=?",
                batDau, ketThuc, ma);
        gui(4, "/" + ma + "/dat-phong", """
                {"maPhong":2,"thoiGianNhanPhong":"%s","thoiGianTraPhong":"%s"}
                """.formatted(batDau, ketThuc))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.ma").value("CH03"))
                .andExpect(jsonPath("$.thongBao").value("Đã đến giờ họp"));
        assertEquals(0, sql.queryForObject("select count(*) from dat_phong where ma_cuoc_hop=?", Integer.class, ma));
    }

    @Test
    void datDongThoi() throws Exception {
        int ma = tao();
        int khac = tao();
        kiemTraHaiYeuCau(ma, 4, khac, 4, "DP10");
        int chung = tao();
        kiemTraHaiYeuCau(chung, 5, chung, 6, "CH09");
    }

    private void kiemTraHaiYeuCau(int a, int p, int b, int q, String loi) throws Exception {
        var cho = new java.util.concurrent.CyclicBarrier(2);
        try (var pool = java.util.concurrent.Executors.newFixedThreadPool(2)) {
            var x = pool.submit(() -> { cho.await(); return dat(4, a, p, "09:00", "10:00").andReturn().getResponse(); });
            var y = pool.submit(() -> { cho.await(); return dat(4, b, q, "09:00", "10:00").andReturn().getResponse(); });
            var mot = x.get();
            var hai = y.get();
            assertEquals(200, Math.min(mot.getStatus(), hai.getStatus()));
            assertEquals(409, Math.max(mot.getStatus(), hai.getStatus()));
            var thatBai = mot.getStatus() == 409 ? mot : hai;
            assertEquals(loi, json.readTree(thatBai.getContentAsByteArray()).get("ma").asText());
        }
    }

    @Test
    void tuChoiHanCheVaThieuCho() throws Exception {
        int ma = tao();
        sql.update("insert into han_che_dat_phong(ma_nguoi_dung, ma_phong) values(4, 2)");
        try {
            dat(4, ma, 2, "09:00", "10:00").andExpect(status().isForbidden()).andExpect(jsonPath("$.ma").value("DP07"));
        } finally {
            sql.update("delete from han_che_dat_phong where ma_nguoi_dung=4 and ma_phong=2");
        }
        gui(4, "/" + ma + "/nguoi-tham-du", """
                [{"maNguoiDung":17,"vaiTroHop":"THU_KY"},{"maNguoiDung":18,"vaiTroHop":"THANH_VIEN"}]
                """).andExpect(status().isNoContent());
        dat(4, ma, 1, "09:00", "10:00").andExpect(status().isConflict()).andExpect(jsonPath("$.ma").value("DP09"));
        assertEquals(0, sql.queryForObject("select count(*) from dat_phong where ma_cuoc_hop=?", Integer.class, ma));
    }

    @Test
    void tuChoiCuocHopKhongTonTaiHoacDaHuy() throws Exception {
        dat(4, 999999, 2, "09:00", "10:00").andExpect(status().isNotFound()).andExpect(jsonPath("$.ma").value("DL02"));
        int ma = tao();
        sql.update("update cuoc_hop set trang_thai='DA_HUY', ly_do_huy='Kiem thu' where ma_cuoc_hop=?", ma);
        dat(4, ma, 2, "09:00", "10:00").andExpect(status().isConflict()).andExpect(jsonPath("$.ma").value("CH02"));
    }

    private String lichMoi(String tu, String den) {
        return """
                {"tieuDe":"Họp đã sửa","noiDung":"Tiến độ","thoiGianBatDau":"%sT%s:00","thoiGianKetThuc":"%sT%s:00"}
                """.formatted(ngay, tu, ngay, den);
    }

    private ResultActions sua(int toi, int ma, String body) throws Exception {
        return mvc.perform(put("/api/cuoc-hop/{ma}", ma).with(phien(toi)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private int soThongBaoCapNhat(int ma) {
        return sql.queryForObject("select count(*) from thong_bao where ma_cuoc_hop=? and loai_thong_bao='CAP_NHAT'",
                Integer.class, ma);
    }

    @Test
    void suaVaGuiThongBaoMotLan() throws Exception {
        int ma = tao();
        String body = lichMoi("09:30", "10:30");
        sua(4, ma, body).andExpect(status().isNoContent());
        mvc.perform(get("/api/cuoc-hop/{ma}", ma).with(phien(15)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.tieuDe").value("Họp đã sửa"))
                .andExpect(jsonPath("$.noiDung").value("Tiến độ"))
                .andExpect(jsonPath("$.thoiGianBatDau").value(ngay + "T09:30:00"))
                .andExpect(jsonPath("$.thoiGianKetThuc").value(ngay + "T10:30:00"));
        sua(4, ma, body).andExpect(status().isNoContent());
        assertEquals(3, soThongBaoCapNhat(ma));
        assertEquals(3, sql.queryForObject("""
                select count(distinct ma_nguoi_nhan) from thong_bao
                where ma_cuoc_hop=? and loai_thong_bao='CAP_NHAT' and ma_nguoi_nhan in (4,15,16)
                """, Integer.class, ma));
    }

    @Test
    void suaTrongKhoangDatPhong() throws Exception {
        int ma = tao();
        dat(4, ma, 2, "08:45", "10:15").andExpect(status().isOk());
        for (String body : new String[]{lichMoi("08:44", "10:00"), lichMoi("09:00", "10:16")}) {
            sua(4, ma, body).andExpect(status().isConflict()).andExpect(jsonPath("$.ma").value("CH06"));
        }
        assertEquals(0, soThongBaoCapNhat(ma));
        mvc.perform(get("/api/cuoc-hop/{ma}", ma).with(phien(4)))
                .andExpect(jsonPath("$.thoiGianBatDau").value(ngay + "T09:00:00"));
        sua(4, ma, lichMoi("08:45", "10:15")).andExpect(status().isNoContent());
        assertEquals(3, soThongBaoCapNhat(ma));
    }

    @Test
    void suaDungQuyenVaCsrf() throws Exception {
        int ma = tao();
        String body = lichMoi("09:00", "10:00");
        sua(5, ma, body).andExpect(status().isForbidden()).andExpect(jsonPath("$.ma").value("CH01"));
        sua(15, ma, body).andExpect(status().isForbidden());
        sua(4, 999999, body).andExpect(status().isNotFound()).andExpect(jsonPath("$.ma").value("DL02"));
        mvc.perform(put("/api/cuoc-hop/{ma}", ma).with(phien(4)).contentType(MediaType.APPLICATION_JSON)
                .content(body)).andExpect(status().isForbidden());
        assertEquals(0, soThongBaoCapNhat(ma));
        sua(4, ma, body).andExpect(status().isNoContent());
        assertEquals(3, soThongBaoCapNhat(ma));
    }

    @Test
    void tuChoiSuaDuLieuSai() throws Exception {
        int ma = tao();
        String body = lichMoi("09:00", "10:00");
        sua(4, ma, body.replace(ngay, "2020-01-01"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.ma").value("CH08"));
        sua(4, ma, lichMoi("10:00", "10:00"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.ma").value("DP02"));
        sua(4, ma, body.replace("Họp đã sửa", " "))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.ma").value("DP01"));
        sua(4, ma, body.replace("Tiến độ", "ộ".repeat(5001)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.ma").value("DL01"));
        assertEquals(0, soThongBaoCapNhat(ma));
    }

    @Test
    void tuChoiSuaKhiDaDenGioHoacDaHuy() throws Exception {
        int ma = tao();
        String body = lichMoi("09:00", "10:00");
        sql.update("update cuoc_hop set thoi_gian_bat_dau='2020-01-01 09:00:00' where ma_cuoc_hop=?", ma);
        sua(4, ma, body).andExpect(status().isConflict()).andExpect(jsonPath("$.ma").value("CH03"));
        sql.update("update cuoc_hop set trang_thai='DA_HUY', ly_do_huy='Kiem thu' where ma_cuoc_hop=?", ma);
        sua(4, ma, body).andExpect(status().isConflict()).andExpect(jsonPath("$.ma").value("CH02"));
        assertEquals(0, soThongBaoCapNhat(ma));
    }

    private ResultActions huy(int toi, int ma, String lyDo) throws Exception {
        return gui(toi, "/" + ma + "/huy", json.writeValueAsString(java.util.Map.of("lyDoHuy", lyDo)));
    }

    private int soThongBaoHuy(int ma) {
        return sql.queryForObject("select count(*) from thong_bao where ma_cuoc_hop=? and loai_thong_bao='HUY_HOP'",
                Integer.class, ma);
    }

    @Test
    void huyTraPhongThietBiVaBaoChoNguoiThamDu() throws Exception {
        int ma = tao();
        dat(4, ma, 7, "08:45", "10:15").andExpect(status().isOk());
        sql.update("""
                insert into dat_thiet_bi(ma_cuoc_hop, ma_thiet_bi, trang_thai)
                values (?,1,'DA_DAT'), (?,2,'DANG_SU_DUNG'), (?,3,'DA_TRA')
                """, ma, ma, ma);
        huy(4, ma, "  Đổi kế hoạch  ").andExpect(status().isNoContent());
        mvc.perform(get("/api/cuoc-hop/{ma}", ma).with(phien(15)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.trangThai").value("DA_HUY"))
                .andExpect(jsonPath("$.lyDoHuy").value("Đổi kế hoạch"));
        assertEquals("DA_HUY", sql.queryForObject("select trang_thai from dat_phong where ma_cuoc_hop=?", String.class, ma));
        assertEquals("DA_HUY,DA_HUY,DA_TRA", sql.queryForObject("""
                select group_concat(trang_thai order by ma_thiet_bi) from dat_thiet_bi where ma_cuoc_hop=?
                """, String.class, ma));
        assertEquals("4,15,16", sql.queryForObject("""
                select group_concat(ma_nguoi_nhan order by ma_nguoi_nhan) from thong_bao
                where ma_cuoc_hop=? and loai_thong_bao='HUY_HOP'
                """, String.class, ma));
        dat(4, tao(), 7, "08:45", "10:15").andExpect(status().isOk());
    }

    @Test
    void huyKhongCoPhongVaKhongHuyHaiLan() throws Exception {
        int ma = tao();
        String lyDo = "ộ".repeat(500);
        huy(4, ma, lyDo).andExpect(status().isNoContent());
        huy(4, ma, "Hủy lần hai").andExpect(status().isConflict()).andExpect(jsonPath("$.ma").value("CH02"));
        assertEquals(lyDo, sql.queryForObject("select ly_do_huy from cuoc_hop where ma_cuoc_hop=?", String.class, ma));
        assertEquals(3, soThongBaoHuy(ma));
    }

    @Test
    void huyCanLyDoHopLe() throws Exception {
        int ma = tao();
        gui(4, "/" + ma + "/huy", "{}").andExpect(status().isBadRequest()).andExpect(jsonPath("$.ma").value("CH04"));
        huy(4, ma, "  \t ").andExpect(status().isBadRequest()).andExpect(jsonPath("$.ma").value("CH04"));
        huy(4, ma, "ộ".repeat(501)).andExpect(status().isBadRequest()).andExpect(jsonPath("$.ma").value("DL01"));
        assertEquals("DA_LEN_LICH", sql.queryForObject("select trang_thai from cuoc_hop where ma_cuoc_hop=?", String.class, ma));
        assertEquals(0, soThongBaoHuy(ma));
    }

    @Test
    void huyCanDungQuyenVaCsrf() throws Exception {
        int ma = tao();
        huy(5, ma, "Bận").andExpect(status().isForbidden()).andExpect(jsonPath("$.ma").value("CH01"));
        huy(15, ma, "Bận").andExpect(status().isForbidden());
        huy(4, 999999, "Bận").andExpect(status().isNotFound()).andExpect(jsonPath("$.ma").value("DL02"));
        mvc.perform(post("/api/cuoc-hop/{ma}/huy", ma).with(phien(4))
                .contentType(MediaType.APPLICATION_JSON).content("""
                    {"lyDoHuy":"Bận"}
                    """)).andExpect(status().isForbidden());
        assertEquals(0, soThongBaoHuy(ma));
    }

    @Test
    void huyKhiDaDenGioHoacKetThuc() throws Exception {
        int ma = tao();
        sql.update("update cuoc_hop set thoi_gian_bat_dau=now() - interval 1 minute where ma_cuoc_hop=?", ma);
        huy(4, ma, "Bận").andExpect(status().isConflict()).andExpect(jsonPath("$.ma").value("CH03"));
        sql.update("update cuoc_hop set trang_thai='HOAN_THANH' where ma_cuoc_hop=?", ma);
        huy(4, ma, "Bận").andExpect(status().isConflict()).andExpect(jsonPath("$.ma").value("CH02"));
        assertEquals(0, soThongBaoHuy(ma));
    }

    @Test
    void huyDongThoiChiThanhCongMotLan() throws Exception {
        int ma = tao();
        var cho = new java.util.concurrent.CyclicBarrier(2);
        try (var pool = java.util.concurrent.Executors.newFixedThreadPool(2)) {
            java.util.concurrent.Callable<org.springframework.mock.web.MockHttpServletResponse> guiHuy = () -> {
                cho.await(10, java.util.concurrent.TimeUnit.SECONDS);
                return huy(4, ma, "Đổi lịch").andReturn().getResponse();
            };
            var a = pool.submit(guiHuy);
            var b = pool.submit(guiHuy);
            var mot = a.get();
            var hai = b.get();
            assertEquals(204, Math.min(mot.getStatus(), hai.getStatus()));
            assertEquals(409, Math.max(mot.getStatus(), hai.getStatus()));
            var loi = mot.getStatus() == 409 ? mot : hai;
            assertEquals("CH02", json.readTree(loi.getContentAsByteArray()).get("ma").asText());
        }
        assertEquals(3, soThongBaoHuy(ma));
    }
}
