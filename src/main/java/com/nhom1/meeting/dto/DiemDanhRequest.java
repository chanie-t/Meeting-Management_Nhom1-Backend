package com.nhom1.meeting.dto;

import jakarta.validation.constraints.NotBlank;

public record DiemDanhRequest(
        @NotBlank(message = "Vui lòng quét mã QR của cuộc họp") String maQrCheckin) {
}
