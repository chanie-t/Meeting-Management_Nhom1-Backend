package com.nhom1.meeting.dto;

import java.time.LocalDateTime;
import java.util.List;

public record TaoCuocHopRequest(
        String tieuDe,
        String noiDung,
        LocalDateTime thoiGianBatDau,
        LocalDateTime thoiGianKetThuc,
        List<Integer> dsNguoiMoi,
        DatPhongKemRequest datPhong) {
}
