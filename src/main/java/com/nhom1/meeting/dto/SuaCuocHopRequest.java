package com.nhom1.meeting.dto;

import java.time.LocalDateTime;

public record SuaCuocHopRequest(
        String tieuDe,
        String noiDung,
        LocalDateTime thoiGianBatDau,
        LocalDateTime thoiGianKetThuc) {
}
