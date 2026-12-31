package com.nhom1.meeting.dto;

import java.time.LocalDateTime;

// Trả về sau khi check-in hoặc check-out thành công
public record DiemDanhResponse(
        Integer maCuocHop,
        String tieuDe,
        LocalDateTime thoiGian) {
}
