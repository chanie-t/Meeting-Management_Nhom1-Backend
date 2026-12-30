package com.nhom1.meeting.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.anonymous;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.nhom1.meeting.config.SecurityConfig;
import com.nhom1.meeting.dto.NguoiDangNhap;
import com.nhom1.meeting.model.NguoiDung;
import com.nhom1.meeting.model.PhongBan;
import com.nhom1.meeting.model.VaiTro;
import com.nhom1.meeting.repository.NguoiDungRepository;
import com.nhom1.meeting.repository.PhongBanRepository;
import com.nhom1.meeting.repository.VaiTroRepository;
import com.nhom1.meeting.service.DangNhapService;
import com.nhom1.meeting.service.NguoiDungService;

// Dùng dữ liệu giả, không cần MySQL
@WebMvcTest({ NguoiDungController.class, TaiKhoanController.class })
@Import({ SecurityConfig.class, NguoiDungService.class })
@WithMockUser(roles = "ADMIN")
class NguoiDungTests {

    private static final String MAU = """
            {"hoTen": " Trần B ", "email": " b@example.com ", "matKhau": "MatKhauThu1",
             "soDienThoai": "0900 000.001", "maPhongBan": 2, "maVaiTro": 3}""";

    // ADMIN đang thao tác khi gán vai trò
    private static final NguoiDangNhap TOI = new NguoiDangNhap(1, "Quản trị", "admin@example.com", "ADMIN", "dau");

    @Autowired
    MockMvc mvc;

    @Autowired
    PasswordEncoder maHoa;

    @MockitoBean
    NguoiDungRepository nguoiDungRepository;

    @MockitoBean
    PhongBanRepository phongBanRepository;

    @MockitoBean
    VaiTroRepository vaiTroRepository;

    // SecurityConfig cần có Service này
    @MockitoBean
    DangNhapService dangNhapService;

    @BeforeEach
    void coSanDanhMuc() {
        vaiTro(1, "ADMIN", 1);
        vaiTro(3, "NGUOI_THAM_DU", 1);
        vaiTro(4, "VAI_TRO_CU", 0);
        phongBan(2, 1);
        phongBan(9, 0);
        when(dangNhapService.docLai(1)).thenReturn(Optional.of(TOI));
        when(nguoiDungRepository.saveAndFlush(any())).thenAnswer(goi -> goi.getArgument(0));
    }

    @Test
    void danhSachKhongCoMatKhau() throws Exception {
        NguoiDung nguoiDung = nguoiDung(5);
        when(nguoiDungRepository.findAllByOrderByMaNguoiDung()).thenReturn(List.of(nguoiDung));
        mvc.perform(get("/api/nguoi-dung")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].maNguoiDung").value(5))
                .andExpect(jsonPath("$[0].tenPhongBan").value("Phòng 2"))
                .andExpect(jsonPath("$[0].maVaiTro").value(3))
                .andExpect(jsonPath("$[0].tenVaiTro").value("NGUOI_THAM_DU"))
                .andExpect(jsonPath("$[0].trangThai").value(1))
                .andExpect(jsonPath("$[0].length()").value(8))
                .andExpect(content().string(not(containsString("bi-mat"))));
    }

    @Test
    void taoTaiKhoanMaHoaMatKhau() throws Exception {
        tao(MAU).andExpect(status().isCreated())
                .andExpect(jsonPath("$.hoTen").value("Trần B"))
                .andExpect(jsonPath("$.email").value("b@example.com"))
                .andExpect(jsonPath("$.soDienThoai").value("0900000001"))
                .andExpect(jsonPath("$.matKhau").doesNotExist());

        ArgumentCaptor<NguoiDung> daLuu = ArgumentCaptor.forClass(NguoiDung.class);
        verify(nguoiDungRepository).saveAndFlush(daLuu.capture());
        assertTrue(maHoa.matches("MatKhauThu1", daLuu.getValue().getMatKhau()));
        assertEquals((byte) 1, daLuu.getValue().getTrangThai());
    }

    @Test
    void khongCoSoDienThoaiVanTaoDuoc() throws Exception {
        tao(MAU.replace("0900 000.001", " ")).andExpect(status().isCreated())
                .andExpect(jsonPath("$.soDienThoai").isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = { "\" Trần B \"", "\" b@example.com \"", "\"MatKhauThu1\"", "2", "3" })
    void thieuThongTinTraND03(String giaTri) throws Exception {
        loi(tao(MAU.replace(": " + giaTri, ": null")), 400, "ND03");
    }

    @ParameterizedTest
    @CsvSource({ "b@example.com, khong-phai-email", "0900 000.001, 12345", "Trần B, DAI", "MatKhauThu1, DAI",
            "MatKhauThu1, 1234567" })
    void saiDangTraDL01(String cu, String moi) throws Exception {
        loi(tao(MAU.replace(cu, moi.equals("DAI") ? "a".repeat(101) : moi)), 400, "DL01");
    }

    @Test
    void matKhauDung8KyTuTaoDuoc() throws Exception {
        tao(MAU.replace("MatKhauThu1", "12345678")).andExpect(status().isCreated());
    }

    @Test
    void emailDaCoTraND01() throws Exception {
        when(nguoiDungRepository.findByEmail("b@example.com")).thenReturn(Optional.of(new NguoiDung()));
        loi(tao(MAU), 409, "ND01");
    }

    @Test
    void haiNguoiTaoCungEmailCungLucTraND01() throws Exception {
        when(nguoiDungRepository.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("trùng"));
        mvc.perform(post("/api/nguoi-dung").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(MAU))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.ma").value("ND01"));
    }

    @Test
    void vaiTroHoacPhongBanKhongDungDuoc() throws Exception {
        loi(tao(MAU.replace("\"maVaiTro\": 3", "\"maVaiTro\": 99")), 400, "ND02");
        loi(tao(MAU.replace("\"maVaiTro\": 3", "\"maVaiTro\": 4")), 400, "ND02");
        loi(tao(MAU.replace("\"maPhongBan\": 2", "\"maPhongBan\": 99")), 400, "DL01");
        loi(tao(MAU.replace("\"maPhongBan\": 2", "\"maPhongBan\": 9")), 400, "DL01");
    }

    @Test
    void ganVaiTro() throws Exception {
        NguoiDung nguoiDung = nguoiDung(5);
        when(nguoiDungRepository.findById(5)).thenReturn(Optional.of(nguoiDung));
        gan(5, "1").andExpect(status().isOk()).andExpect(jsonPath("$.tenVaiTro").value("ADMIN"));
        assertEquals("ADMIN", nguoiDung.getVaiTro().getTenVaiTro());

        gan(5, "4").andExpect(status().isBadRequest()).andExpect(jsonPath("$.ma").value("ND02"));
        gan(5, "null").andExpect(status().isBadRequest()).andExpect(jsonPath("$.ma").value("ND02"));
        assertEquals("ADMIN", nguoiDung.getVaiTro().getTenVaiTro());
        gan(99, "1").andExpect(status().isNotFound()).andExpect(jsonPath("$.ma").value("DL02"));
    }

    @Test
    void khongDuocDoiVaiTroCuaChinhMinh() throws Exception {
        NguoiDung toi = nguoiDung(1);
        toi.setVaiTro(vaiTro(1, "ADMIN", 1));
        when(nguoiDungRepository.findById(1)).thenReturn(Optional.of(toi));
        gan(1, "3").andExpect(status().isConflict()).andExpect(jsonPath("$.ma").value("ND04"));
        assertEquals("ADMIN", toi.getVaiTro().getTenVaiTro());
    }

    @Test
    void tuDoiMatKhauCuaMinh() throws Exception {
        NguoiDung nguoiDung = nguoiDung(5);
        nguoiDung.setMatKhau(maHoa.encode("MatKhauCu1"));
        when(nguoiDungRepository.findById(5)).thenReturn(Optional.of(nguoiDung));

        doi("{\"matKhauCu\": \"sai\", \"matKhauMoi\": \"MatKhauMoi1\"}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.ma").value("ND05"));
        doi("{\"matKhauCu\": \"MatKhauCu1\", \"matKhauMoi\": \" \"}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.ma").value("ND03"));
        doi("{\"matKhauCu\": \"MatKhauCu1\", \"matKhauMoi\": \"" + "a".repeat(73) + "\"}")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.ma").value("DL01"));
        doi("{\"matKhauCu\": \"MatKhauCu1\", \"matKhauMoi\": \"1234567\"}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.ma").value("DL01"));
        doi("{\"matKhauCu\": \"MatKhauCu1\", \"matKhauMoi\": \"MatKhauCu1\"}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.ma").value("ND07"));
        assertTrue(maHoa.matches("MatKhauCu1", nguoiDung.getMatKhau()));

        doi("{\"matKhauCu\": \"MatKhauCu1\", \"matKhauMoi\": \"MatKhauMoi1\"}").andExpect(status().isNoContent());
        assertTrue(maHoa.matches("MatKhauMoi1", nguoiDung.getMatKhau()));
    }

    @Test
    void adminDatLaiMatKhau() throws Exception {
        NguoiDung nguoiDung = nguoiDung(5);
        when(nguoiDungRepository.findById(5)).thenReturn(Optional.of(nguoiDung));
        datLai(5, "\"MatKhauTam1\"").andExpect(status().isNoContent());
        assertTrue(maHoa.matches("MatKhauTam1", nguoiDung.getMatKhau()));

        datLai(5, "\"1234567\"").andExpect(status().isBadRequest()).andExpect(jsonPath("$.ma").value("DL01"));
        datLai(5, "null").andExpect(status().isBadRequest()).andExpect(jsonPath("$.ma").value("ND03"));
        datLai(99, "\"MatKhauTam1\"").andExpect(status().isNotFound()).andExpect(jsonPath("$.ma").value("DL02"));
    }

    @Test
    void khongPhaiAdminKhongDatLaiDuoc() throws Exception {
        mvc.perform(put("/api/nguoi-dung/5/mat-khau").with(csrf()).with(user("a").roles("NGUOI_DAT_LICH"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"matKhauMoi\": \"MatKhauTam1\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(put("/api/toi/mat-khau").with(csrf()).with(anonymous())
                .contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isUnauthorized());
        verify(nguoiDungRepository, never()).findById(any());
    }

    @Test
    void oChonChiLayMucDangDung() throws Exception {
        List<PhongBan> dsPhongBan = List.of(phongBan(2, 1));
        List<VaiTro> dsVaiTro = List.of(vaiTro(1, "ADMIN", 1));
        when(phongBanRepository.findByTrangThaiOrderByMaPhongBan((byte) 1)).thenReturn(dsPhongBan);
        when(vaiTroRepository.findByTrangThaiOrderByMaVaiTro((byte) 1)).thenReturn(dsVaiTro);
        mvc.perform(get("/api/phong-ban")).andExpect(status().isOk())
                .andExpect(content().json("[{\"maPhongBan\": 2, \"tenPhongBan\": \"Phòng 2\"}]"));
        mvc.perform(get("/api/vai-tro")).andExpect(status().isOk())
                .andExpect(content().json("[{\"maVaiTro\": 1, \"tenVaiTro\": \"ADMIN\"}]"));
    }

    @Test
    void chiAdminDungDuoc() throws Exception {
        for (String duongDan : List.of("/api/nguoi-dung", "/api/phong-ban", "/api/vai-tro")) {
            mvc.perform(get(duongDan).with(user("a").roles("NGUOI_DAT_LICH"))).andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.ma").value("Q02"));
            mvc.perform(get(duongDan).with(anonymous())).andExpect(status().isUnauthorized());
        }
        mvc.perform(post("/api/nguoi-dung").with(csrf()).with(user("a").roles("NGUOI_DAT_LICH"))
                .contentType(MediaType.APPLICATION_JSON).content(MAU)).andExpect(status().isForbidden());
        mvc.perform(put("/api/nguoi-dung/5/vai-tro").with(csrf()).with(user("a").roles("NGUOI_THAM_DU"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"maVaiTro\": 1}"))
                .andExpect(status().isForbidden());
        verify(nguoiDungRepository, never()).saveAndFlush(any());
    }

    private ResultActions tao(String noiDung) throws Exception {
        return mvc.perform(post("/api/nguoi-dung").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(noiDung));
    }

    private ResultActions gan(int ma, String maVaiTro) throws Exception {
        return mvc.perform(put("/api/nguoi-dung/" + ma + "/vai-tro").with(csrf()).with(authentication(TOI.taoXacThuc()))
                .contentType(MediaType.APPLICATION_JSON).content("{\"maVaiTro\": " + maVaiTro + "}"));
    }

    // Người tham dự số 5 tự đổi mật khẩu
    private ResultActions doi(String noiDung) throws Exception {
        NguoiDangNhap toi = new NguoiDangNhap(5, "Người 5", "nguoi5@example.com", "NGUOI_THAM_DU",
                "dau");
        when(dangNhapService.docLai(5)).thenReturn(Optional.of(toi));
        return mvc.perform(put("/api/toi/mat-khau").with(csrf()).with(authentication(toi.taoXacThuc()))
                .contentType(MediaType.APPLICATION_JSON).content(noiDung));
    }

    private ResultActions datLai(int ma, String matKhauMoi) throws Exception {
        return mvc.perform(put("/api/nguoi-dung/" + ma + "/mat-khau").with(csrf())
                .with(authentication(TOI.taoXacThuc()))
                .contentType(MediaType.APPLICATION_JSON).content("{\"matKhauMoi\": " + matKhauMoi + "}"));
    }

    private void loi(ResultActions ketQua, int http, String ma) throws Exception {
        ketQua.andExpect(status().is(http)).andExpect(jsonPath("$.ma").value(ma));
        verify(nguoiDungRepository, never()).saveAndFlush(any());
    }

    private NguoiDung nguoiDung(int ma) {
        NguoiDung nguoiDung = new NguoiDung();
        nguoiDung.setMaNguoiDung(ma);
        nguoiDung.setHoTen("Người " + ma);
        nguoiDung.setEmail("nguoi" + ma + "@example.com");
        nguoiDung.setMatKhau("bi-mat");
        nguoiDung.setPhongBan(phongBan(2, 1));
        nguoiDung.setVaiTro(vaiTro(3, "NGUOI_THAM_DU", 1));
        return nguoiDung;
    }

    private VaiTro vaiTro(int ma, String ten, int trangThai) {
        VaiTro vaiTro = new VaiTro();
        vaiTro.setMaVaiTro(ma);
        vaiTro.setTenVaiTro(ten);
        vaiTro.setTrangThai((byte) trangThai);
        when(vaiTroRepository.findById(ma)).thenReturn(Optional.of(vaiTro));
        return vaiTro;
    }

    private PhongBan phongBan(int ma, int trangThai) {
        PhongBan phongBan = new PhongBan();
        phongBan.setMaPhongBan(ma);
        phongBan.setTenPhongBan("Phòng " + ma);
        phongBan.setTrangThai((byte) trangThai);
        when(phongBanRepository.findById(ma)).thenReturn(Optional.of(phongBan));
        return phongBan;
    }
}
