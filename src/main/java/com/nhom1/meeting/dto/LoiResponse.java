package com.nhom1.meeting.dto;

// Mọi API trả lỗi theo một kiểu: {"ma": "PH01", "thongBao": "..."}
public record LoiResponse(String ma, String thongBao) {
}
