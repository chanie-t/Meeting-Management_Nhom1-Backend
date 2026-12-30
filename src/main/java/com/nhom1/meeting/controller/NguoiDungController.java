package com.nhom1.meeting.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.nhom1.meeting.dto.DatLaiMatKhauRequest;
import com.nhom1.meeting.dto.GanVaiTroRequest;
import com.nhom1.meeting.dto.NguoiDangNhap;
import com.nhom1.meeting.dto.NguoiDungResponse;
import com.nhom1.meeting.dto.PhongBanResponse;
import com.nhom1.meeting.dto.TaoNguoiDungRequest;
import com.nhom1.meeting.dto.VaiTroResponse;
import com.nhom1.meeting.service.NguoiDungService;

// UC29, UC30, UC31: chỉ ADMIN dùng được
@RestController
@RequestMapping("/api")
@PreAuthorize("hasRole('ADMIN')")
public class NguoiDungController {

    private final NguoiDungService nguoiDungService;

    public NguoiDungController(NguoiDungService nguoiDungService) {
        this.nguoiDungService = nguoiDungService;
    }

    @GetMapping("/nguoi-dung")
    public List<NguoiDungResponse> danhSach() {
        return nguoiDungService.danhSach();
    }

    @PostMapping("/nguoi-dung")
    @ResponseStatus(HttpStatus.CREATED)
    public NguoiDungResponse tao(@RequestBody TaoNguoiDungRequest yeuCau) {
        return nguoiDungService.tao(yeuCau);
    }

    @PutMapping("/nguoi-dung/{ma}/vai-tro")
    public NguoiDungResponse ganVaiTro(@PathVariable("ma") Integer ma, @RequestBody GanVaiTroRequest yeuCau,
            @AuthenticationPrincipal NguoiDangNhap toi) {
        return nguoiDungService.ganVaiTro(ma, yeuCau.maVaiTro(), toi.maNguoiDung());
    }

    // Dùng khi người dùng quên mật khẩu
    @PutMapping("/nguoi-dung/{ma}/mat-khau")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void datLaiMatKhau(@PathVariable("ma") Integer ma, @RequestBody DatLaiMatKhauRequest yeuCau,
            @AuthenticationPrincipal NguoiDangNhap toi) {
        nguoiDungService.datLaiMatKhau(ma, yeuCau.matKhauMoi(), toi.maNguoiDung());
    }

    // Hai API dưới đổ dữ liệu vào ô chọn, chỉ gồm mục đang dùng
    @GetMapping("/phong-ban")
    public List<PhongBanResponse> phongBan() {
        return nguoiDungService.phongBanDangDung();
    }

    @GetMapping("/vai-tro")
    public List<VaiTroResponse> vaiTro() {
        return nguoiDungService.vaiTroDangDung();
    }
}
