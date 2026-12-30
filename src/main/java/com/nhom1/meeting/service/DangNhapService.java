package com.nhom1.meeting.service;

import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.nhom1.meeting.dto.DangNhapRequest;
import com.nhom1.meeting.dto.NguoiDangNhap;
import com.nhom1.meeting.exception.LoiNghiepVu;
import com.nhom1.meeting.model.NguoiDung;
import com.nhom1.meeting.repository.NguoiDungRepository;

@Service
public class DangNhapService {

    private final NguoiDungRepository nguoiDungRepository;
    private final PasswordEncoder maHoa;
    private final String matKhauGia;

    public DangNhapService(NguoiDungRepository nguoiDungRepository, PasswordEncoder maHoa) {
        this.nguoiDungRepository = nguoiDungRepository;
        this.maHoa = maHoa;
        this.matKhauGia = maHoa.encode("khong-dung-de-dang-nhap");
    }

    @Transactional(readOnly = true)
    public NguoiDangNhap dangNhap(DangNhapRequest yeuCau) {
        if (trong(yeuCau.email()) || trong(yeuCau.matKhau())) {
            throw new LoiNghiepVu(HttpStatus.BAD_REQUEST, "DN03", "Vui lòng nhập đầy đủ email và mật khẩu");
        }

        NguoiDung nguoiDung = nguoiDungRepository.findByEmail(yeuCau.email().strip()).orElse(null);

        // Email không có vẫn so mật khẩu, để thời gian trả lời không lộ email nào tồn tại
        String matKhauDaLuu = nguoiDung == null ? matKhauGia : nguoiDung.getMatKhau();
        boolean dungMatKhau = maHoa.matches(yeuCau.matKhau(), matKhauDaLuu);
        if (nguoiDung == null || !dungMatKhau) {
            throw new LoiNghiepVu(HttpStatus.UNAUTHORIZED, "DN01", "Email hoặc mật khẩu không chính xác");
        }

        // Chỉ báo bị khóa khi đã nhập đúng mật khẩu
        if (!dangHoatDong(nguoiDung)) {
            throw new LoiNghiepVu(HttpStatus.FORBIDDEN, "DN02",
                    "Tài khoản đã bị khóa. Vui lòng liên hệ quản trị viên");
        }

        return thongTin(nguoiDung);
    }

    // Thông tin mới nhất của người đang đăng nhập, rỗng nếu tài khoản đã bị khóa hoặc không còn
    @Transactional(readOnly = true)
    public Optional<NguoiDangNhap> docLai(Integer maNguoiDung) {
        return nguoiDungRepository.findById(maNguoiDung).filter(this::dangHoatDong).map(this::thongTin);
    }

    private boolean dangHoatDong(NguoiDung nguoiDung) {
        return nguoiDung.getTrangThai() == 1;
    }

    private NguoiDangNhap thongTin(NguoiDung nguoiDung) {
        return new NguoiDangNhap(nguoiDung.getMaNguoiDung(), nguoiDung.getHoTen(), nguoiDung.getEmail(),
                nguoiDung.getVaiTro().getTenVaiTro());
    }

    private boolean trong(String s) {
        return s == null || s.isBlank();
    }
}
