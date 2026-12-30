package com.nhom1.meeting.dto;

import java.time.LocalDateTime;
import java.util.List;

public record KiemTraTrungLichRequest(
        LocalDateTime thoiGianBatDau,
        LocalDateTime thoiGianKetThuc,
        List<Integer> dsNguoiMoi,
        Integer boQuaCuocHop) {
}
