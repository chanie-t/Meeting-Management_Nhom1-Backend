package com.nhom1.meeting.controller;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.nhom1.meeting.config.SecurityConfig;
import com.nhom1.meeting.model.NguoiDung;
import com.nhom1.meeting.model.VaiTro;
import com.nhom1.meeting.repository.NguoiDungRepository;
import com.nhom1.meeting.repository.PhongBanRepository;
import com.nhom1.meeting.repository.VaiTroRepository;
import com.nhom1.meeting.service.DangNhapService;
import com.nhom1.meeting.service.NguoiDungService;

// Đổi mật khẩu thì các máy khác bị đăng xuất. Dùng dữ liệu giả, không cần MySQL
@WebMvcTest({ DangNhapController.class, TaiKhoanController.class, NguoiDungController.class })
@Import({ SecurityConfig.class, DangNhapService.class, NguoiDungService.class })
class DoiMatKhauTests {

    private static final String MAT_KHAU = "MatKhauThu1";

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

    @BeforeEach
    void taoTaiKhoan() {
        taiKhoan(1, "ADMIN");
        taiKhoan(5, "NGUOI_THAM_DU");
    }

    @Test
    void tuDoiThiMayKhacBiDangXuat() throws Exception {
        MockHttpSession mayNay = dangNhap(5);
        MockHttpSession mayKhac = dangNhap(5);
        MockHttpSession nguoiKhac = dangNhap(1);

        String maPhienCu = mayNay.getId();
        doi("/api/toi/mat-khau", mayNay, "{\"matKhauCu\": \"MatKhauThu1\", \"matKhauMoi\": \"MatKhauMoi1\"}")
                .andExpect(status().isNoContent());

        assertTrue(!maPhienCu.equals(mayNay.getId()));
        conDangNhap(mayNay);
        biDangXuat(mayKhac);
        conDangNhap(nguoiKhac);
    }

    @Test
    void doiKhongThanhThiKhongAiBiDangXuat() throws Exception {
        MockHttpSession mayNay = dangNhap(5);
        MockHttpSession mayKhac = dangNhap(5);
        doi("/api/toi/mat-khau", mayNay, "{\"matKhauCu\": \"sai\", \"matKhauMoi\": \"MatKhauMoi1\"}")
                .andExpect(status().isBadRequest());
        conDangNhap(mayNay);
        conDangNhap(mayKhac);
    }

    @Test
    void adminDatLaiThiNguoiDoBiDangXuatMoiMay() throws Exception {
        MockHttpSession admin = dangNhap(1);
        MockHttpSession may1 = dangNhap(5);
        MockHttpSession may2 = dangNhap(5);
        doi("/api/nguoi-dung/5/mat-khau", admin, "{\"matKhauMoi\": \"MatKhauTam1\"}")
                .andExpect(status().isNoContent());
        biDangXuat(may1);
        biDangXuat(may2);
        conDangNhap(admin);
    }

    @Test
    void adminKhongDatLaiMatKhauCuaChinhMinh() throws Exception {
        MockHttpSession admin = dangNhap(1);
        doi("/api/nguoi-dung/1/mat-khau", admin, "{\"matKhauMoi\": \"MatKhauTam1\"}")
                .andExpect(status().isConflict()).andExpect(jsonPath("$.ma").value("ND06"));
        conDangNhap(admin);
        // Mật khẩu cũ vẫn đăng nhập được
        dangNhap(1);
        // Đổi qua chức năng Đổi mật khẩu thì được
        doi("/api/toi/mat-khau", admin, "{\"matKhauCu\": \"MatKhauThu1\", \"matKhauMoi\": \"MatKhauMoi1\"}")
                .andExpect(status().isNoContent());
        conDangNhap(admin);
    }

    private ResultActions doi(String duongDan, MockHttpSession phien, String noiDung) throws Exception {
        return mvc.perform(put(duongDan).with(csrf()).session(phien).contentType(MediaType.APPLICATION_JSON)
                .content(noiDung));
    }

    private void conDangNhap(MockHttpSession phien) throws Exception {
        mvc.perform(get("/api/toi").session(phien)).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4));
    }

    private void biDangXuat(MockHttpSession phien) throws Exception {
        mvc.perform(get("/api/toi").session(phien)).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.ma").value("Q01"));
        assertTrue(phien.isInvalid());
    }

    private MockHttpSession dangNhap(int ma) throws Exception {
        return (MockHttpSession) mvc.perform(post("/api/dang-nhap").with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\": \"nguoi%d@example.com\", \"matKhau\": \"%s\"}".formatted(ma, MAT_KHAU)))
                .andExpect(status().isOk()).andReturn().getRequest().getSession(false);
    }

    private void taiKhoan(int ma, String tenVaiTro) {
        VaiTro vaiTro = new VaiTro();
        vaiTro.setTenVaiTro(tenVaiTro);
        NguoiDung nguoiDung = new NguoiDung();
        nguoiDung.setMaNguoiDung(ma);
        nguoiDung.setHoTen("Người " + ma);
        nguoiDung.setEmail("nguoi" + ma + "@example.com");
        nguoiDung.setMatKhau(maHoa.encode(MAT_KHAU));
        nguoiDung.setVaiTro(vaiTro);
        when(nguoiDungRepository.findByEmail(nguoiDung.getEmail())).thenReturn(Optional.of(nguoiDung));
        when(nguoiDungRepository.findById(ma)).thenReturn(Optional.of(nguoiDung));
    }
}
