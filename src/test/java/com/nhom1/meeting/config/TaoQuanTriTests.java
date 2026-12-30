package com.nhom1.meeting.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.nhom1.meeting.model.NguoiDung;
import com.nhom1.meeting.model.PhongBan;
import com.nhom1.meeting.model.VaiTro;
import com.nhom1.meeting.repository.NguoiDungRepository;
import com.nhom1.meeting.repository.PhongBanRepository;
import com.nhom1.meeting.repository.VaiTroRepository;

// Dùng dữ liệu giả, không cần MySQL
class TaoQuanTriTests {

    private static final String EMAIL = "quantri@example.com";
    private static final String MAT_KHAU = "MatKhauThu1";

    private final NguoiDungRepository nguoiDungRepository = mock(NguoiDungRepository.class);
    private final VaiTroRepository vaiTroRepository = mock(VaiTroRepository.class);
    private final PhongBanRepository phongBanRepository = mock(PhongBanRepository.class);
    private final PasswordEncoder maHoa = new BCryptPasswordEncoder(4);
    private final VaiTro admin = new VaiTro();
    private final PhongBan phongBan = new PhongBan();

    @BeforeEach
    void coSanDanhMuc() {
        when(nguoiDungRepository.findByEmail(any())).thenReturn(Optional.empty());
        when(vaiTroRepository.findByTenVaiTro("ADMIN")).thenReturn(Optional.of(admin));
        when(phongBanRepository.findFirstByOrderByMaPhongBan()).thenReturn(Optional.of(phongBan));
    }

    @Test
    void taoTaiKhoanVoiMatKhauDaMaHoa() {
        chay(" " + EMAIL + " ", MAT_KHAU);

        ArgumentCaptor<NguoiDung> daLuu = ArgumentCaptor.forClass(NguoiDung.class);
        verify(nguoiDungRepository).save(daLuu.capture());
        NguoiDung quanTri = daLuu.getValue();
        assertEquals(EMAIL, quanTri.getEmail());
        assertTrue(maHoa.matches(MAT_KHAU, quanTri.getMatKhau()));
        assertSame(admin, quanTri.getVaiTro());
        assertSame(phongBan, quanTri.getPhongBan());
        assertEquals((byte) 1, quanTri.getTrangThai());
    }

    @Test
    void emailDaCoThiGiuNguyen() {
        when(nguoiDungRepository.findByEmail(EMAIL)).thenReturn(Optional.of(new NguoiDung()));
        chay(EMAIL, MAT_KHAU);
        khongLuu();
    }

    @Test
    void chuaDienEnvThiBoQua() {
        chay("", MAT_KHAU);
        chay(EMAIL, "");
        khongLuu();
    }

    @Test
    void thieuDanhMucThiKhongTao() {
        when(phongBanRepository.findFirstByOrderByMaPhongBan()).thenReturn(Optional.empty());
        chay(EMAIL, MAT_KHAU);
        when(vaiTroRepository.findByTenVaiTro("ADMIN")).thenReturn(Optional.empty());
        chay(EMAIL, MAT_KHAU);
        khongLuu();
    }

    private void chay(String email, String matKhau) {
        new TaoQuanTri(nguoiDungRepository, vaiTroRepository, phongBanRepository, maHoa, email, matKhau).run(null);
    }

    private void khongLuu() {
        verify(nguoiDungRepository, never()).save(any());
    }
}
