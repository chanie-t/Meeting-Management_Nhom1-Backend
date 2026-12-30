package com.nhom1.meeting.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.nhom1.meeting.config.SecurityConfig;
import com.nhom1.meeting.model.NguoiDung;
import com.nhom1.meeting.model.VaiTro;
import com.nhom1.meeting.repository.NguoiDungRepository;
import com.nhom1.meeting.service.DangNhapService;

import jakarta.servlet.http.Cookie;

// Dùng dữ liệu giả, không cần MySQL
@WebMvcTest(DangNhapController.class)
@Import({ SecurityConfig.class, DangNhapService.class, DangNhapTests.ThuQuyenController.class })
class DangNhapTests {

    private static final String MAT_KHAU = "MatKhauThu1";

    @RestController
    static class ThuQuyenController {
        @GetMapping("/thu/dat-lich")
        @PreAuthorize("hasRole('NGUOI_DAT_LICH')")
        String datLich() {
            return "OK";
        }
    }

    @Autowired
    MockMvc mvc;

    @Autowired
    PasswordEncoder maHoa;

    @MockitoBean
    NguoiDungRepository nguoiDungRepository;

    private String matKhauDaMaHoa;

    @BeforeEach
    void taoTaiKhoan() {
        matKhauDaMaHoa = maHoa.encode(MAT_KHAU);
        taiKhoan(1, "admin@example.com", "ADMIN", 1);
        taiKhoan(2, "datlich@example.com", "NGUOI_DAT_LICH", 1);
        taiKhoan(3, "thamdu@example.com", "NGUOI_THAM_DU", 1);
        taiKhoan(4, "bikhoa@example.com", "NGUOI_THAM_DU", 0);
    }

    @Test
    void dangNhapDungTraThongTinKhongCoMatKhau() throws Exception {
        dangNhap("datlich@example.com", MAT_KHAU).andExpect(status().isOk())
                .andExpect(jsonPath("$.maNguoiDung").value(2))
                .andExpect(jsonPath("$.hoTen").value("Người 2"))
                .andExpect(jsonPath("$.email").value("datlich@example.com"))
                .andExpect(jsonPath("$.vaiTro").value("NGUOI_DAT_LICH"))
                .andExpect(jsonPath("$.length()").value(4))
                .andExpect(content().string(not(containsString("$2a$"))));
    }

    @Test
    void boKhoangTrangQuanhEmail() throws Exception {
        dangNhap("  admin@example.com ", MAT_KHAU).andExpect(status().isOk());
    }

    @Test
    void saiMatKhauVaSaiEmailBaoGiongNhau() throws Exception {
        String saiMatKhau = dangNhap("admin@example.com", "sai").andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.ma").value("DN01")).andReturn().getResponse().getContentAsString();
        String saiEmail = dangNhap("khongco@example.com", MAT_KHAU).andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();
        assertTrue(saiMatKhau.equals(saiEmail));
    }

    @Test
    void matKhauRatDaiVanBaoSai() throws Exception {
        dangNhap("admin@example.com", "a".repeat(200)).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.ma").value("DN01"));
    }

    @Test
    void taiKhoanBiKhoa() throws Exception {
        dangNhap("bikhoa@example.com", MAT_KHAU).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.ma").value("DN02"));
        // Sai mật khẩu thì không cho biết tài khoản đang bị khóa
        dangNhap("bikhoa@example.com", "sai").andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.ma").value("DN01"));
    }

    @Test
    void boTrongTraDN03() throws Exception {
        dangNhap("", MAT_KHAU).andExpect(status().isBadRequest()).andExpect(jsonPath("$.ma").value("DN03"));
        dangNhap("admin@example.com", " ").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.ma").value("DN03"));
        mvc.perform(post("/api/dang-nhap").with(DangNhapTests::csrf).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.ma").value("DN03"));
    }

    @Test
    void chuaDangNhapTra401VaGuiCookieCsrf() throws Exception {
        mvc.perform(get("/api/toi")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.ma").value("Q01"))
                .andExpect(cookie().exists("XSRF-TOKEN"))
                .andExpect(request().sessionAttributeDoesNotExist("SPRING_SECURITY_SAVED_REQUEST"));
        mvc.perform(post("/api/dang-xuat").with(DangNhapTests::csrf)).andExpect(status().isUnauthorized());
    }

    @Test
    void dangNhapXongGoiDuocToiRoiDangXuat() throws Exception {
        MockHttpSession phien = phienCua("admin@example.com");
        mvc.perform(get("/api/toi").session(phien)).andExpect(status().isOk())
                .andExpect(jsonPath("$.vaiTro").value("ADMIN"));

        // Không xóa cookie XSRF-TOKEN, để đăng nhập lại ngay được
        mvc.perform(post("/api/dang-xuat").with(DangNhapTests::csrf).session(phien)).andExpect(status().isNoContent())
                .andExpect(cookie().doesNotExist("XSRF-TOKEN"));
        assertTrue(phien.isInvalid());
    }

    @Test
    void dangNhapDoiMaPhien() throws Exception {
        MockHttpSession phien = new MockHttpSession();
        String maCu = phien.getId();
        mvc.perform(yeuCau("admin@example.com", MAT_KHAU).session(phien)).andExpect(status().isOk());
        assertNotEquals(maCu, phien.getId());
    }

    @Test
    void phanQuyenTheoVaiTro() throws Exception {
        mvc.perform(get("/thu/dat-lich").session(phienCua("admin@example.com"))).andExpect(status().isOk());
        mvc.perform(get("/thu/dat-lich").session(phienCua("datlich@example.com"))).andExpect(status().isOk());
        mvc.perform(get("/thu/dat-lich").session(phienCua("thamdu@example.com")))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.ma").value("Q02"));
    }

    @Test
    void doiVaiTroCoTacDungNgay() throws Exception {
        MockHttpSession phien = phienCua("datlich@example.com");
        mvc.perform(get("/thu/dat-lich").session(phien)).andExpect(status().isOk());

        taiKhoan(2, "datlich@example.com", "NGUOI_THAM_DU", 1);
        mvc.perform(get("/thu/dat-lich").session(phien)).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.ma").value("Q02"));
        mvc.perform(get("/api/toi").session(phien)).andExpect(status().isOk())
                .andExpect(jsonPath("$.vaiTro").value("NGUOI_THAM_DU"));

        taiKhoan(2, "datlich@example.com", "ADMIN", 1);
        mvc.perform(get("/thu/dat-lich").session(phien)).andExpect(status().isOk());
    }

    @Test
    void khoaTaiKhoanThiMatPhienNgay() throws Exception {
        MockHttpSession phien = phienCua("datlich@example.com");
        taiKhoan(2, "datlich@example.com", "NGUOI_DAT_LICH", 0);
        mvc.perform(get("/api/toi").session(phien)).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.ma").value("Q01"));
        assertTrue(phien.isInvalid());
    }

    @Test
    void taiKhoanKhongConThiMatPhien() throws Exception {
        MockHttpSession phien = phienCua("datlich@example.com");
        when(nguoiDungRepository.findById(2)).thenReturn(Optional.empty());
        mvc.perform(get("/api/toi").session(phien)).andExpect(status().isUnauthorized());
        assertTrue(phien.isInvalid());
    }

    @Test
    void loiCsdlKhiDocLaiTraHT01VaGiuPhien() throws Exception {
        MockHttpSession phien = phienCua("datlich@example.com");
        when(nguoiDungRepository.findById(2)).thenThrow(new IllegalStateException("chi tiết nội bộ"));
        mvc.perform(get("/api/toi").session(phien)).andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.ma").value("HT01"));
        assertFalse(phien.isInvalid());
    }

    // Gửi mã CSRF giống React: cookie XSRF-TOKEN và header X-XSRF-TOKEN cùng giá trị
    private static MockHttpServletRequest csrf(MockHttpServletRequest request) {
        request.setCookies(new Cookie("XSRF-TOKEN", "ma-thu"));
        request.addHeader("X-XSRF-TOKEN", "ma-thu");
        return request;
    }

    private ResultActions dangNhap(String email, String matKhau) throws Exception {
        return mvc.perform(yeuCau(email, matKhau));
    }

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder yeuCau(String email,
            String matKhau) {
        return post("/api/dang-nhap").with(DangNhapTests::csrf).contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\": \"%s\", \"matKhau\": \"%s\"}".formatted(email, matKhau));
    }

    private MockHttpSession phienCua(String email) throws Exception {
        return (MockHttpSession) dangNhap(email, MAT_KHAU).andExpect(status().isOk()).andReturn().getRequest()
                .getSession(false);
    }

    private void taiKhoan(int ma, String email, String tenVaiTro, int trangThai) {
        VaiTro vaiTro = new VaiTro();
        vaiTro.setTenVaiTro(tenVaiTro);
        NguoiDung nguoiDung = new NguoiDung();
        nguoiDung.setMaNguoiDung(ma);
        nguoiDung.setHoTen("Người " + ma);
        nguoiDung.setEmail(email);
        nguoiDung.setMatKhau(matKhauDaMaHoa);
        nguoiDung.setTrangThai((byte) trangThai);
        nguoiDung.setVaiTro(vaiTro);
        when(nguoiDungRepository.findByEmail(email)).thenReturn(Optional.of(nguoiDung));
        when(nguoiDungRepository.findById(ma)).thenReturn(Optional.of(nguoiDung));
    }
}
