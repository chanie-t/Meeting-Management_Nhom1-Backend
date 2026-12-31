package com.nhom1.meeting.dto;

import java.time.LocalDateTime;

public record CuocHopResponse(
        Integer maCuocHop,
        String tieuDe,
        LocalDateTime thoiGianBatDau,
        LocalDateTime thoiGianKetThuc,
        String trangThai,
        boolean laNguoiTao,
        String tenPhong) {
}
