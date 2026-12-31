package com.nhom1.meeting.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.nhom1.meeting.service.DangNhapService;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@SpringBootTest(properties = {
        "ADMIN_EMAIL=",
        "ADMIN_PASSWORD="
})
@AutoConfigureMockMvc
@EnabledIfEnvironmentVariable(named = "STT8_MYSQL_PORT", matches = "[0-9]+")
class PhongTrongTests {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate sql;

    @Autowired
    DangNhapService dangNhap;

    private final List<Integer> cacCuocHopDaTao = new ArrayList<>();

    private final LocalDateTime bayGio =
            LocalDateTime.now(ZoneId.of("Asia/Ho_Chi_Minh"))
                    .withNano(0);

    @BeforeEach
    void chiDungMySqlTam() {
        int port = Integer.parseInt(System.getenv("STT8_MYSQL_PORT"));

        if (port == 3306
                || sql.queryForObject("select @@port", Integer.class) != port
                || !sql.queryForObject("select @@datadir", String.class).contains("us373-")) {
            throw new IllegalStateException("Chi chay tren MySQL tam");
        }
    }

    @AfterEach
    void donDuLieuTest() {
        for (Integer maCuocHop : cacCuocHopDaTao) {
            sql.update("delete from dat_phong where ma_cuoc_hop = ?", maCuocHop);
            sql.update("delete from cuoc_hop where ma_cuoc_hop = ?", maCuocHop);
        }
        cacCuocHopDaTao.clear();
    }

    @Test
    void phongBiDatTrongKhoangThoiGianChongLanKhongDuocTraVe() throws Exception {
        LocalDateTime nhan = bayGio.plusDays(5).withHour(9).withMinute(0);
        LocalDateTime tra = nhan.plusHours(1);

        taoDatPhong(1, 3, nhan, tra);

        mvc.perform(get("/api/phong-hop/trong")
                        .with(phien(3))
                        .param("gioNhan", nhan.plusMinutes(30).toString())
                        .param("gioTra", tra.plusMinutes(30).toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.maPhong == 1)]").isEmpty());
    }

    @Test
    void haiLichLienKeKhongBiTinhLaChongLan() throws Exception {
        LocalDateTime nhan = bayGio.plusDays(6).withHour(9).withMinute(0);
        LocalDateTime tra = nhan.plusHours(1);

        taoDatPhong(1, 3, nhan, tra);

        mvc.perform(get("/api/phong-hop/trong")
                        .with(phien(3))
                        .param("gioNhan", tra.toString())
                        .param("gioTra", tra.plusHours(1).toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.maPhong == 1)]").isNotEmpty());
    }

    @Test
    void phongBiHanCheTraVeThongTinHanCheTheoNguoiDung() throws Exception {
        LocalDateTime nhan = bayGio.plusDays(7).withHour(9).withMinute(0);
        LocalDateTime tra = nhan.plusHours(1);

        Integer soHanChe = sql.queryForObject(
                "select count(*) from han_che_dat_phong "
                        + "where ma_nguoi_dung = 9 and ma_phong = 7",
                Integer.class);

        assertEquals(1, soHanChe,
                "Du lieu mau phai co han che dat phong 7 cho nguoi dung 9");

        mvc.perform(get("/api/phong-hop/trong")
                        .with(phien(9))
                        .param("gioNhan", nhan.toString())
                        .param("gioTra", tra.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath(
                        "$[?(@.maPhong == 7 && @.biHanChe == true)]").isNotEmpty())
                .andExpect(jsonPath(
                        "$[?(@.maPhong == 7 && @.lyDoHanChe != null)]").isNotEmpty());
    }

    @Test
    void nguoiThamDuKhongDuocTimPhongTrong() throws Exception {
        LocalDateTime nhan = bayGio.plusDays(8).withHour(9).withMinute(0);

        mvc.perform(get("/api/phong-hop/trong")
                        .with(phien(15))
                        .param("gioNhan", nhan.toString())
                        .param("gioTra", nhan.plusHours(1).toString()))
                .andExpect(status().isForbidden());
    }

    @Test
    void thieuThoiGianNhanPhongTraPT01() throws Exception {
        LocalDateTime nhan = bayGio.plusDays(9).withHour(9).withMinute(0);

        mvc.perform(get("/api/phong-hop/trong")
                        .with(phien(3))
                        .param("gioTra", nhan.plusHours(1).toString()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.ma").value("PT01"));
    }

    @Test
    void thoiGianNhanLonHonThoiGianTraTraPT01() throws Exception {
        LocalDateTime nhan = bayGio.plusDays(10).withHour(11).withMinute(0);

        mvc.perform(get("/api/phong-hop/trong")
                        .with(phien(3))
                        .param("gioNhan", nhan.toString())
                        .param("gioTra", nhan.minusHours(1).toString()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.ma").value("PT01"));
    }

    @Test
    void soNguoiBangKhongTraPT01() throws Exception {
        LocalDateTime nhan = bayGio.plusDays(11).withHour(9).withMinute(0);

        mvc.perform(get("/api/phong-hop/trong")
                        .with(phien(3))
                        .param("gioNhan", nhan.toString())
                        .param("gioTra", nhan.plusHours(1).toString())
                        .param("soNguoi", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.ma").value("PT01"));
    }

    @Test
    void soNguoiAmTraPT01() throws Exception {
        LocalDateTime nhan = bayGio.plusDays(12).withHour(9).withMinute(0);

        mvc.perform(get("/api/phong-hop/trong")
                        .with(phien(3))
                        .param("gioNhan", nhan.toString())
                        .param("gioTra", nhan.plusHours(1).toString())
                        .param("soNguoi", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.ma").value("PT01"));
    }

    private RequestPostProcessor phien(int maNguoiDung) {
        return authentication(
                dangNhap.docLai(maNguoiDung)
                        .orElseThrow()
                        .taoXacThuc());
    }

    private void taoDatPhong(
            int maPhong,
            int maNguoiDat,
            LocalDateTime nhan,
            LocalDateTime tra) {

        String qr = "QR-STT9-" + UUID.randomUUID();

        sql.update(
                "insert into cuoc_hop "
                        + "(ma_nguoi_tao, tieu_de, thoi_gian_bat_dau, "
                        + "thoi_gian_ket_thuc, trang_thai, ma_qr_checkin) "
                        + "values (?, ?, ?, ?, 'DA_LEN_LICH', ?)",
                maNguoiDat,
                "TEST STT9 " + qr,
                nhan,
                tra,
                qr);

        Integer maCuocHop = sql.queryForObject(
                "select ma_cuoc_hop from cuoc_hop where ma_qr_checkin = ?",
                Integer.class,
                qr);

        cacCuocHopDaTao.add(maCuocHop);

        sql.update(
                "insert into dat_phong "
                        + "(ma_cuoc_hop, ma_phong, ma_nguoi_dat, "
                        + "thoi_gian_nhan_phong, thoi_gian_tra_phong, trang_thai) "
                        + "values (?, ?, ?, ?, ?, 'DA_DAT')",
                maCuocHop,
                maPhong,
                maNguoiDat,
                nhan,
                tra);
    }
}