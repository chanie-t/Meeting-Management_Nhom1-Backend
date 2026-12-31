package com.nhom1.meeting.dto;

import java.time.LocalDateTime;

public record PhongHopResponse(
        Integer maPhong,
        String tenPhong,
        String viTri,
        Integer sucChua,
        String moTa,
        String trangThai,
        LocalDateTime ngayTao
) {
}