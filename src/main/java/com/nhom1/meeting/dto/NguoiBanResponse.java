package com.nhom1.meeting.dto;

import java.time.LocalDateTime;

public record NguoiBanResponse(
        Integer maNguoiDung,
        String hoTen,
        LocalDateTime batDau,
        LocalDateTime ketThuc) {
}
