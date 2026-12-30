package com.nhom1.meeting.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.nhom1.meeting.model.NguoiDung;
import com.nhom1.meeting.model.PhongBan;
import com.nhom1.meeting.model.VaiTro;
import com.nhom1.meeting.repository.NguoiDungRepository;
import com.nhom1.meeting.repository.PhongBanRepository;
import com.nhom1.meeting.repository.VaiTroRepository;

// Lúc khởi động, tạo tài khoản quản trị theo ADMIN_EMAIL, ADMIN_PASSWORD trong file .env.
// Email đã có thì giữ nguyên tài khoản đó, không đổi mật khẩu hay vai trò.
@Component
public class TaoQuanTri implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(TaoQuanTri.class);

    private final NguoiDungRepository nguoiDungRepository;
    private final VaiTroRepository vaiTroRepository;
    private final PhongBanRepository phongBanRepository;
    private final PasswordEncoder maHoa;
    private final String email;
    private final String matKhau;

    public TaoQuanTri(NguoiDungRepository nguoiDungRepository, VaiTroRepository vaiTroRepository,
            PhongBanRepository phongBanRepository, PasswordEncoder maHoa,
            @Value("${ADMIN_EMAIL:}") String email, @Value("${ADMIN_PASSWORD:}") String matKhau) {
        this.nguoiDungRepository = nguoiDungRepository;
        this.vaiTroRepository = vaiTroRepository;
        this.phongBanRepository = phongBanRepository;
        this.maHoa = maHoa;
        this.email = email.strip();
        this.matKhau = matKhau;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (email.isBlank() || matKhau.isBlank() || nguoiDungRepository.findByEmail(email).isPresent()) {
            return;
        }

        // Không tự tạo vai trò, phòng ban: insert_danh_muc.sql cần CSDL trống, tạo trước sẽ bị trùng khóa
        VaiTro vaiTro = vaiTroRepository.findByTenVaiTro("ADMIN").orElse(null);
        PhongBan phongBan = phongBanRepository.findFirstByOrderByMaPhongBan().orElse(null);
        if (vaiTro == null || phongBan == null) {
            log.warn("Chưa tạo được tài khoản quản trị vì thiếu vai trò ADMIN hoặc phòng ban. "
                    + "Hãy chạy database/du_lieu_mau/insert_danh_muc.sql rồi khởi động lại");
            return;
        }

        NguoiDung quanTri = new NguoiDung();
        quanTri.setHoTen("Quản trị viên");
        quanTri.setEmail(email);
        quanTri.setMatKhau(maHoa.encode(matKhau));
        quanTri.setVaiTro(vaiTro);
        quanTri.setPhongBan(phongBan);
        nguoiDungRepository.save(quanTri);
        log.info("Đã tạo tài khoản quản trị theo ADMIN_EMAIL");
    }
}
