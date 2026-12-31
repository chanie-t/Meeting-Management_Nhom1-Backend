package com.nhom1.meeting.controller;

import com.nhom1.meeting.service.DatPhongService;
import java.time.LocalDate;
import java.util.List;

import com.nhom1.meeting.dto.*;
import com.nhom1.meeting.service.CuocHopService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class CuocHopController {
    private final CuocHopService service;

    private final DatPhongService datPhongService;

    public CuocHopController(CuocHopService service, DatPhongService datPhongService) {
        this.datPhongService = datPhongService;
        this.service = service;
    }

    @GetMapping("/nhan-vien")
    @PreAuthorize("hasRole('NGUOI_DAT_LICH')")
    public List<NhanVienResponse> timNhanVien(@RequestParam(defaultValue = "") String tuKhoa) {
        return service.timNhanVien(tuKhoa);
    }

    @GetMapping("/cuoc-hop")
    public List<CuocHopResponse> danhSach(@AuthenticationPrincipal NguoiDangNhap toi,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tuNgay,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate denNgay) {
        return service.danhSach(toi.maNguoiDung(), tuNgay, denNgay);
    }

    @GetMapping("/cuoc-hop/{ma}")
    public ChiTietCuocHopResponse chiTiet(@AuthenticationPrincipal NguoiDangNhap toi, @PathVariable Integer ma) {
        return service.chiTiet(toi.maNguoiDung(), ma);
    }

    @PostMapping("/cuoc-hop/kiem-tra-trung-lich")
    @PreAuthorize("hasRole('NGUOI_DAT_LICH')")
    public List<NguoiBanResponse> kiemTra(@AuthenticationPrincipal NguoiDangNhap toi,
            @RequestBody KiemTraTrungLichRequest yeuCau) {
        return service.kiemTra(toi.maNguoiDung(), yeuCau);
    }

    @PostMapping("/cuoc-hop")
    @PreAuthorize("hasRole('NGUOI_DAT_LICH')")
    public TaoCuocHopResponse tao(@AuthenticationPrincipal NguoiDangNhap toi,
            @RequestBody TaoCuocHopRequest yeuCau) {
        return service.tao(toi.maNguoiDung(), yeuCau);
    }

    @PostMapping("/cuoc-hop/{ma}/nguoi-tham-du")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void moiThem(@AuthenticationPrincipal NguoiDangNhap toi, @PathVariable Integer ma,
            @RequestBody List<MoiNguoiThamDuRequest> ds) {
        service.moiThem(toi.maNguoiDung(), ma, ds);
    }

    @PostMapping("/cuoc-hop/{ma}/dat-phong")
    @PreAuthorize("hasRole('NGUOI_DAT_LICH')")
    public KetQuaDatPhong datPhong(@AuthenticationPrincipal NguoiDangNhap toi, @PathVariable Integer ma,
            @RequestBody DatPhongKemRequest yeuCau) {
        return datPhongService.dat(toi.maNguoiDung(), ma, yeuCau);
    }

    @PutMapping("/cuoc-hop/{ma}")
    @PreAuthorize("hasRole('NGUOI_DAT_LICH')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void sua(@AuthenticationPrincipal NguoiDangNhap toi, @PathVariable Integer ma,
            @RequestBody SuaCuocHopRequest yeuCau) {
        service.sua(toi.maNguoiDung(), ma, yeuCau);
    }

    @PostMapping("/cuoc-hop/{ma}/huy")
    @PreAuthorize("hasRole('NGUOI_DAT_LICH')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void huy(@AuthenticationPrincipal NguoiDangNhap toi, @PathVariable Integer ma,
            @RequestBody HuyCuocHopRequest yeuCau) {
        service.huy(toi.maNguoiDung(), ma, yeuCau);
    }
}
