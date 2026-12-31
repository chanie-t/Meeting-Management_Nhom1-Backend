package com.nhom1.meeting.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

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

// Chỉ chạy với MySQL tạm đã nạp dữ liệu mẫu, cùng cách chạy với LichHopTests (xem README).
// Mỗi ca tạo một cuộc họp riêng: người 4 tạo, người 15 được mời, người 16 đã từ chối.
@SpringBootTest(properties = { "ADMIN_EMAIL=", "ADMIN_PASSWORD=" })
@AutoConfigureMockMvc
@EnabledIfEnvironmentVariable(named = "STT8_MYSQL_PORT", matches = "[0-9]+")
class DiemDanhTests {

    private static final String VAO = "check-in";
    private static final String RA = "check-out";

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate sql;

    @Autowired
    DangNhapService dangNhap;

    private final LocalDateTime bayGio = LocalDateTime.now(ZoneId.of("Asia/Ho_Chi_Minh")).withNano(0);

    @BeforeEach
    void chiDungMySqlTam() {
        int port = Integer.parseInt(System.getenv("STT8_MYSQL_PORT"));
        if (port == 3306 || sql.queryForObject("select @@port", Integer.class) != port
                || !sql.queryForObject("select @@datadir", String.class).contains("us373-")) {
            throw new IllegalStateException("Chỉ chạy trên MySQL tạm");
        }
    }

    @Test
    void checkInRoiCheckOut() throws Exception {
        String qr = taoHop(bayGio.minusMinutes(5), bayGio.plusMinutes(30), "DA_LEN_LICH");
        gui(15, VAO, qr).andExpect(status().isOk()).andExpect(jsonPath("$.maCuocHop").value(maHop(qr)))
                .andExpect(jsonPath("$.tieuDe").value("STT14")).andExpect(jsonPath("$.thoiGian").isNotEmpty());
        loi(gui(15, VAO, qr), 409, "DD04");
        loi(gui(15, RA, qr), 409, "DD03");

        // Cuộc họp kết thúc, Event đã chuyển sang HOAN_THANH
        doiGio(qr, bayGio.minusMinutes(60), bayGio.minusMinutes(5), "HOAN_THANH");
        daCheckIn(qr);
        gui(15, RA, qr).andExpect(status().isOk()).andExpect(jsonPath("$.maCuocHop").value(maHop(qr)));
        loi(gui(15, RA, qr), 409, "DD04");
        assertEquals(1, sql.queryForObject("select count(*) from nguoi_tham_du where ma_cuoc_hop = ? "
                + "and ma_nguoi_dung = 15 and thoi_gian_checkin is not null and thoi_gian_checkout is not null",
                Integer.class, maHop(qr)));
    }

    @Test
    void chiDuocTrong15Phut() throws Exception {
        loi(gui(15, VAO, taoHop(bayGio.plusMinutes(2), bayGio.plusMinutes(60), "DA_LEN_LICH")), 409, "DD03");
        loi(gui(15, VAO, taoHop(bayGio.minusMinutes(15).minusSeconds(2), bayGio.plusMinutes(60), "DANG_DIEN_RA")),
                409, "DD03");
        gui(15, VAO, taoHop(bayGio.minusMinutes(14), bayGio.plusMinutes(60), "DANG_DIEN_RA"))
                .andExpect(status().isOk());

        String quaMuon = taoHop(bayGio.minusMinutes(60), bayGio.minusMinutes(15).minusSeconds(2), "HOAN_THANH");
        daCheckIn(quaMuon);
        loi(gui(15, RA, quaMuon), 409, "DD03");
        String vuaKip = taoHop(bayGio.minusMinutes(60), bayGio.minusMinutes(14), "HOAN_THANH");
        loi(gui(15, RA, vuaKip), 409, "DD05");
        daCheckIn(vuaKip);
        gui(15, RA, vuaKip).andExpect(status().isOk());
    }

    @Test
    void khongDuocPhep() throws Exception {
        String qr = taoHop(bayGio.minusMinutes(5), bayGio.plusMinutes(30), "DA_LEN_LICH");
        for (String viec : List.of(VAO, RA)) {
            loi(gui(17, viec, qr), 403, "DD01");
            loi(gui(15, viec, "QR-khong-co"), 404, "DL02");
            loi(gui(15, viec, " "), 400, "DL01");
            mvc.perform(post("/api/diem-danh/" + viec).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                    .content("{}")).andExpect(status().isUnauthorized());
        }
        loi(gui(16, VAO, qr), 403, "DD02");
        loi(gui(16, RA, qr), 409, "DD05");
        assertEquals(0, sql.queryForObject("select count(*) from nguoi_tham_du where ma_cuoc_hop = ? "
                + "and thoi_gian_checkin is not null", Integer.class, maHop(qr)));

        String daHuy = taoHop(bayGio.minusMinutes(5), bayGio.plusMinutes(30), "DA_HUY");
        loi(gui(15, VAO, daHuy), 409, "CH02");
        loi(gui(15, RA, daHuy), 409, "CH02");
        // Cuộc họp 3 phút, đã kết thúc khi còn trong 15 phút check-in
        loi(gui(15, VAO, taoHop(bayGio.minusMinutes(5), bayGio.minusMinutes(2), "HOAN_THANH")), 409, "CH02");
    }

    @Test
    void bamNhieuLanCungLucChiGhiMotLan() throws Exception {
        String qr = taoHop(bayGio.minusMinutes(5), bayGio.plusMinutes(30), "DA_LEN_LICH");
        List<Integer> ketQua = new ArrayList<>();
        try (var luong = Executors.newFixedThreadPool(5)) {
            List<Future<Integer>> cho = new ArrayList<>();
            for (int i = 0; i < 5; i++) {
                cho.add(luong.submit(() -> gui(15, VAO, qr).andReturn().getResponse().getStatus()));
            }
            for (var c : cho) {
                ketQua.add(c.get());
            }
        }
        Collections.sort(ketQua);
        assertEquals(List.of(200, 409, 409, 409, 409), ketQua);
    }

    @Test
    void bangDiemDanhChiNguoiTaoXem() throws Exception {
        String qr = taoHop(bayGio.minusMinutes(5), bayGio.plusMinutes(30), "DA_LEN_LICH");
        String url = "/api/cuoc-hop/" + maHop(qr) + "/diem-danh";
        gui(15, VAO, qr).andExpect(status().isOk());
        mvc.perform(get(url).with(phien(4))).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].maNguoiDung").value(4)).andExpect(jsonPath("$[0].hoTen").isNotEmpty())
                .andExpect(jsonPath("$[0].trangThaiDiemDanh").value("CHUA_DEN"))
                .andExpect(jsonPath("$[1].trangThaiDiemDanh").value("CO_MAT"))
                .andExpect(jsonPath("$[1].thoiGianCheckin").isNotEmpty())
                .andExpect(jsonPath("$[2].trangThaiDiemDanh").value("TU_CHOI"));

        doiGio(qr, bayGio.minusMinutes(20), bayGio.plusMinutes(30), "DANG_DIEN_RA");
        mvc.perform(get(url).with(phien(4))).andExpect(jsonPath("$[0].trangThaiDiemDanh").value("VANG"));

        loi(mvc.perform(get(url).with(phien(15))), 403, "CH01");
        loi(mvc.perform(get(url).with(phien(1))), 403, "CH01");
        loi(mvc.perform(get("/api/cuoc-hop/999999/diem-danh").with(phien(4))), 404, "DL02");
        mvc.perform(get(url)).andExpect(status().isUnauthorized());
    }

    private RequestPostProcessor phien(int ma) {
        return authentication(dangNhap.docLai(ma).orElseThrow().taoXacThuc());
    }

    private ResultActions gui(int ma, String viec, String qr) throws Exception {
        return mvc.perform(post("/api/diem-danh/" + viec).with(phien(ma)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"maQrCheckin\": \"" + qr + "\"}"));
    }

    private static void loi(ResultActions ketQua, int http, String ma) throws Exception {
        ketQua.andExpect(status().is(http)).andExpect(jsonPath("$.ma").value(ma));
    }

    private String taoHop(LocalDateTime batDau, LocalDateTime ketThuc, String trangThai) {
        String qr = "QR-STT14-" + UUID.randomUUID();
        sql.update("insert into cuoc_hop (ma_nguoi_tao, tieu_de, thoi_gian_bat_dau, thoi_gian_ket_thuc, trang_thai, "
                + "ly_do_huy, ma_qr_checkin) values (4, 'STT14', ?, ?, ?, ?, ?)", batDau, ketThuc, trangThai,
                "DA_HUY".equals(trangThai) ? "Thử" : null, qr);
        sql.update("insert into nguoi_tham_du (ma_cuoc_hop, ma_nguoi_dung, vai_tro_hop, trang_thai_phan_hoi, "
                + "thoi_gian_phan_hoi) values (?, 4, 'NGUOI_CHU_TRI', 'DONG_Y', now()), "
                + "(?, 15, 'THANH_VIEN', 'CHO_XAC_NHAN', null), (?, 16, 'THANH_VIEN', 'TU_CHOI', now())",
                maHop(qr), maHop(qr), maHop(qr));
        return qr;
    }

    private int maHop(String qr) {
        return sql.queryForObject("select ma_cuoc_hop from cuoc_hop where ma_qr_checkin = ?", Integer.class, qr);
    }

    private void doiGio(String qr, LocalDateTime batDau, LocalDateTime ketThuc, String trangThai) {
        sql.update("update cuoc_hop set thoi_gian_bat_dau = ?, thoi_gian_ket_thuc = ?, trang_thai = ? "
                + "where ma_qr_checkin = ?", batDau, ketThuc, trangThai, qr);
    }

    private void daCheckIn(String qr) {
        sql.update("update nguoi_tham_du set thoi_gian_checkin = ? where ma_cuoc_hop = ? and ma_nguoi_dung = 15",
                bayGio.minusMinutes(55), maHop(qr));
    }
}
