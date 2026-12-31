package com.nhom1.meeting.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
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

    // Xoa mem phong hop - chi ADMIN
    @DeleteMapping("/{maPhong}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void xoa(@PathVariable Integer maPhong) {
        phongHopService.xoa(maPhong);
    }
}