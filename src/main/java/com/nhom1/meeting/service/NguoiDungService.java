package com.nhom1.meeting.service;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.regex.Pattern;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.nhom1.meeting.dto.DoiMatKhauRequest;
import com.nhom1.meeting.dto.NguoiDangNhap;
import com.nhom1.meeting.dto.NguoiDungResponse;
import com.nhom1.meeting.dto.PhongBanResponse;
import com.nhom1.meeting.dto.TaoNguoiDungRequest;
import com.nhom1.meeting.dto.VaiTroResponse;
import com.nhom1.meeting.exception.LoiNghiepVu;
import com.nhom1.meeting.model.NguoiDung;
import com.nhom1.meeting.model.PhongBan;
import com.nhom1.meeting.model.VaiTro;
import com.nhom1.meeting.repository.NguoiDungRepository;
import com.nhom1.meeting.repository.PhongBanRepository;
import com.nhom1.meeting.repository.VaiTroRepository;

// UC29, UC30, UC31: quản lý người dùng
@Service
public class NguoiDungService {

    private static final Pattern MAU_EMAIL = Pattern.compile("[^\\s@]+@[^\\s@]+\\.[^\\s@]+");
    private static final Pattern MAU_DIEN_THOAI = Pattern.compile("(0|\\+84)\\d{8,10}");
    private static final Byte DANG_DUNG = 1;
    private static final int MAT_KHAU_TOI_THIEU = 8;

    private final NguoiDungRepository nguoiDungRepository;
    private final PhongBanRepository phongBanRepository;
    private final VaiTroRepository vaiTroRepository;
    private final PasswordEncoder maHoa;

    public NguoiDungService(NguoiDungRepository nguoiDungRepository, PhongBanRepository phongBanRepository,
            VaiTroRepository vaiTroRepository, PasswordEncoder maHoa) {
        this.nguoiDungRepository = nguoiDungRepository;
        this.phongBanRepository = phongBanRepository;
        this.vaiTroRepository = vaiTroRepository;
        this.maHoa = maHoa;
    }

    @Transactional(readOnly = true)
    public List<NguoiDungResponse> danhSach() {
        return nguoiDungRepository.findAllByOrderByMaNguoiDung().stream().map(NguoiDungResponse::tu).toList();
    }

    @Transactional(readOnly = true)
    public List<PhongBanResponse> phongBanDangDung() {
        return phongBanRepository.findByTrangThaiOrderByMaPhongBan(DANG_DUNG).stream()
                .map(p -> new PhongBanResponse(p.getMaPhongBan(), p.getTenPhongBan())).toList();
    }

    @Transactional(readOnly = true)
    public List<VaiTroResponse> vaiTroDangDung() {
        return vaiTroRepository.findByTrangThaiOrderByMaVaiTro(DANG_DUNG).stream()
                .map(v -> new VaiTroResponse(v.getMaVaiTro(), v.getTenVaiTro())).toList();
    }

    @Transactional
    public NguoiDungResponse tao(TaoNguoiDungRequest yeuCau) {
        if (trong(yeuCau.hoTen()) || trong(yeuCau.email()) || trong(yeuCau.matKhau())
                || yeuCau.maPhongBan() == null || yeuCau.maVaiTro() == null) {
            throw new LoiNghiepVu(HttpStatus.BAD_REQUEST, "ND03", "Vui lòng nhập đầy đủ thông tin bắt buộc");
        }
        String hoTen = yeuCau.hoTen().strip();
        String email = yeuCau.email().strip();
        String soDienThoai = trong(yeuCau.soDienThoai()) ? null : yeuCau.soDienThoai().replaceAll("[\\s.-]", "");

        if (hoTen.length() > 100) {
            throw khongHopLe("Họ tên tối đa 100 ký tự");
        }
        if (email.length() > 150 || !MAU_EMAIL.matcher(email).matches()) {
            throw khongHopLe("Email không đúng định dạng");
        }
        if (soDienThoai != null && !MAU_DIEN_THOAI.matcher(soDienThoai).matches()) {
            throw khongHopLe("Số điện thoại không hợp lệ");
        }
        kiemTraDoDai(yeuCau.matKhau());

        if (nguoiDungRepository.findByEmail(email).isPresent()) {
            throw emailDaCo();
        }
        VaiTro vaiTro = timVaiTro(yeuCau.maVaiTro());
        PhongBan phongBan = phongBanRepository.findById(yeuCau.maPhongBan())
                .filter(p -> DANG_DUNG.equals(p.getTrangThai()))
                .orElseThrow(() -> khongHopLe("Phòng ban không tồn tại hoặc đã ngừng sử dụng"));

        NguoiDung nguoiDung = new NguoiDung();
        nguoiDung.setHoTen(hoTen);
        nguoiDung.setEmail(email);
        nguoiDung.setMatKhau(maHoa.encode(yeuCau.matKhau()));
        nguoiDung.setSoDienThoai(soDienThoai);
        nguoiDung.setPhongBan(phongBan);
        nguoiDung.setVaiTro(vaiTro);
        try {
            return NguoiDungResponse.tu(nguoiDungRepository.saveAndFlush(nguoiDung));
        } catch (DataIntegrityViolationException e) {
            // Hai người cùng tạo một email cùng lúc: CSDL chặn người đến sau
            throw emailDaCo();
        }
    }

    @Transactional
    public NguoiDungResponse ganVaiTro(Integer maNguoiDung, Integer maVaiTro, Integer maNguoiThaoTac) {
        // Tránh việc ADMIN cuối cùng tự hạ quyền, không còn ai quản lý được hệ thống
        if (maNguoiDung.equals(maNguoiThaoTac)) {
            throw new LoiNghiepVu(HttpStatus.CONFLICT, "ND04", "Bạn không thể đổi vai trò của chính mình");
        }
        NguoiDung nguoiDung = timNguoiDung(maNguoiDung);
        nguoiDung.setVaiTro(timVaiTro(maVaiTro));
        return NguoiDungResponse.tu(nguoiDung);
    }

    // Người dùng tự đổi mật khẩu của mình
    @Transactional
    public NguoiDangNhap doiMatKhau(Integer maNguoiDung, DoiMatKhauRequest yeuCau) {
        if (trong(yeuCau.matKhauCu()) || trong(yeuCau.matKhauMoi())) {
            throw new LoiNghiepVu(HttpStatus.BAD_REQUEST, "ND03", "Vui lòng nhập mật khẩu hiện tại và mật khẩu mới");
        }
        kiemTraDoDai(yeuCau.matKhauMoi());

        NguoiDung nguoiDung = timNguoiDung(maNguoiDung);
        // Trả 400, không trả 401: React coi 401 là hết phiên và đưa về trang đăng nhập
        if (!maHoa.matches(yeuCau.matKhauCu(), nguoiDung.getMatKhau())) {
            throw new LoiNghiepVu(HttpStatus.BAD_REQUEST, "ND05", "Mật khẩu hiện tại không đúng");
        }
        if (yeuCau.matKhauMoi().equals(yeuCau.matKhauCu())) {
            throw new LoiNghiepVu(HttpStatus.BAD_REQUEST, "ND07", "Mật khẩu mới phải khác mật khẩu hiện tại");
        }
        nguoiDung.setMatKhau(maHoa.encode(yeuCau.matKhauMoi()));
        return NguoiDangNhap.tu(nguoiDung);
    }

    // ADMIN đặt mật khẩu tạm cho người quên mật khẩu. Người đó bị đăng xuất ở mọi máy
    @Transactional
    public void datLaiMatKhau(Integer maNguoiDung, String matKhauMoi, Integer maNguoiThaoTac) {
        // Của chính mình thì phải nhập mật khẩu hiện tại, tránh bị chiếm tài khoản khi để máy mở sẵn
        if (maNguoiDung.equals(maNguoiThaoTac)) {
            throw new LoiNghiepVu(HttpStatus.CONFLICT, "ND06",
                    "Vui lòng dùng chức năng Đổi mật khẩu cho tài khoản của chính mình");
        }
        if (trong(matKhauMoi)) {
            throw new LoiNghiepVu(HttpStatus.BAD_REQUEST, "ND03", "Vui lòng nhập mật khẩu mới");
        }
        kiemTraDoDai(matKhauMoi);
        timNguoiDung(maNguoiDung).setMatKhau(maHoa.encode(matKhauMoi));
    }

    private NguoiDung timNguoiDung(Integer maNguoiDung) {
        return nguoiDungRepository.findById(maNguoiDung)
                .orElseThrow(() -> new LoiNghiepVu(HttpStatus.NOT_FOUND, "DL02", "Không tìm thấy người dùng"));
    }

    // Dùng chung khi tạo tài khoản, đổi và đặt lại mật khẩu
    private void kiemTraDoDai(String matKhau) {
        if (matKhau.length() < MAT_KHAU_TOI_THIEU) {
            throw khongHopLe("Mật khẩu phải có ít nhất " + MAT_KHAU_TOI_THIEU + " ký tự");
        }
        // BCrypt chỉ nhận tối đa 72 byte
        if (matKhau.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw khongHopLe("Mật khẩu quá dài, tối đa 72 ký tự không dấu");
        }
    }

    private VaiTro timVaiTro(Integer maVaiTro) {
        if (maVaiTro != null) {
            VaiTro vaiTro = vaiTroRepository.findById(maVaiTro).orElse(null);
            if (vaiTro != null && DANG_DUNG.equals(vaiTro.getTrangThai())) {
                return vaiTro;
            }
        }
        throw new LoiNghiepVu(HttpStatus.BAD_REQUEST, "ND02", "Vai trò không tồn tại hoặc đã ngừng sử dụng");
    }

    private LoiNghiepVu emailDaCo() {
        return new LoiNghiepVu(HttpStatus.CONFLICT, "ND01", "Email đã tồn tại. Vui lòng dùng email khác");
    }

    private LoiNghiepVu khongHopLe(String thongBao) {
        return new LoiNghiepVu(HttpStatus.BAD_REQUEST, "DL01", thongBao);
    }

    private boolean trong(String s) {
        return s == null || s.isBlank();
    }
}
