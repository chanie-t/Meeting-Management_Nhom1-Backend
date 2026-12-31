package com.nhom1.meeting.dto;

import java.time.LocalDateTime;

// Một dòng trong bảng điểm danh của cuộc họp
public record BangDiemDanhResponse(
        Integer maNguoiDung,
        String hoTen,
        String vaiTroHop,
        LocalDateTime thoiGianCheckin,
        LocalDateTime thoiGianCheckout,
        String trangThaiDiemDanh) {
}
