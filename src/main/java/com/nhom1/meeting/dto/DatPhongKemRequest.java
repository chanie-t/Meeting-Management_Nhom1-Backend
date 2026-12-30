package com.nhom1.meeting.dto;

import java.time.LocalDateTime;

public record DatPhongKemRequest(
        Integer maPhong,
        LocalDateTime thoiGianNhanPhong,
        LocalDateTime thoiGianTraPhong) {
}
