package com.nhom1.meeting.dto;

import java.time.LocalDateTime;

public record DatPhongResponse(
        Integer maDatPhong,
        Integer maPhong,
        String tenPhong,
        LocalDateTime thoiGianNhanPhong,
        LocalDateTime thoiGianTraPhong) {
}
