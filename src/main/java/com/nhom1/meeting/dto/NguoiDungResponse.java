package com.nhom1.meeting.dto;

import com.nhom1.meeting.model.NguoiDung;

// Thông tin người dùng trả cho trang quản lý, không có mật khẩu
public record NguoiDungResponse(Integer maNguoiDung, String hoTen, String email, String soDienThoai,
        String tenPhongBan, Integer maVaiTro, String tenVaiTro, Byte trangThai) {

    public static NguoiDungResponse tu(NguoiDung nguoiDung) {
        return new NguoiDungResponse(nguoiDung.getMaNguoiDung(), nguoiDung.getHoTen(), nguoiDung.getEmail(),
                nguoiDung.getSoDienThoai(), nguoiDung.getPhongBan().getTenPhongBan(),
                nguoiDung.getVaiTro().getMaVaiTro(), nguoiDung.getVaiTro().getTenVaiTro(),
                nguoiDung.getTrangThai());
    }
}
