
package com.nhom1.meeting.controller;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.nhom1.meeting.dto.PhongHopRequest;
import com.nhom1.meeting.dto.PhongHopResponse;
import com.nhom1.meeting.service.PhongHopService;

@RestController
@RequestMapping("/api/phong-hop")
public class PhongHopController {

    private final PhongHopService phongHopService;

    public PhongHopController(PhongHopService phongHopService) {
        this.phongHopService = phongHopService;
    }

    // Danh sach phong hop
    @GetMapping
    public List<PhongHopResponse> danhSach() {
        return phongHopService.danhSach();
    }

    // Tim phong trong theo thoi gian va so luong nguoi
    @GetMapping("/phong-trong")
    public List<PhongHopResponse> timPhongTrong(
            @RequestParam LocalDateTime thoiGianNhanPhong,
            @RequestParam LocalDateTime thoiGianTraPhong,
            @RequestParam Integer soNguoi) {
        return phongHopService.timPhongTrong(
                thoiGianNhanPhong,
                thoiGianTraPhong,
                soNguoi);
    }

    // Chi tiet phong hop
    @GetMapping("/{maPhong}")
    public PhongHopResponse chiTiet(@PathVariable Integer maPhong) {
        return phongHopService.chiTiet(maPhong);
    }

    // Them phong hop - chi ADMIN
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public PhongHopResponse tao(@RequestBody PhongHopRequest request) {
        return phongHopService.tao(request);
    }

    // Cap nhat phong hop - chi ADMIN
    @PutMapping("/{maPhong}")
    @PreAuthorize("hasRole('ADMIN')")
    public PhongHopResponse capNhat(
            @PathVariable Integer maPhong,
            @RequestBody PhongHopRequest request) {
        return phongHopService.capNhat(maPhong, request);
    }

    // Ngung su dung phong hop - chi ADMIN
    @PostMapping("/{maPhong}/ngung-su-dung")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void ngungSuDung(@PathVariable Integer maPhong) {
        phongHopService.ngungSuDung(maPhong);
    }
}
