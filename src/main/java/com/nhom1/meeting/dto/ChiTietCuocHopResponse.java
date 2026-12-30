package com.nhom1.meeting.dto;

import java.time.LocalDateTime;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonInclude;

public record ChiTietCuocHopResponse(
        Integer maCuocHop,
        String tieuDe,
        LocalDateTime thoiGianBatDau,
        LocalDateTime thoiGianKetThuc,
        String trangThai,
        boolean laNguoiTao,
        String tenPhong,
        String noiDung,
        String lyDoHuy,
        String tenNguoiTao,
        List<NguoiThamDuResponse> dsNguoiThamDu,
        DatPhongResponse datPhong,
        @JsonInclude(JsonInclude.Include.NON_NULL) String maQrCheckin) {
}
