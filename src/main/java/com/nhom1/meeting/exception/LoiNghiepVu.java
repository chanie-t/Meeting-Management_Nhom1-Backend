package com.nhom1.meeting.exception;

import org.springframework.http.HttpStatus;

// Service ném lỗi này khi vi phạm quy tắc nghiệp vụ, ví dụ:
// throw new LoiNghiepVu(HttpStatus.CONFLICT, "PH01", "Tên phòng đã tồn tại");
public class LoiNghiepVu extends RuntimeException {

    private final HttpStatus trangThai;
    private final String ma;

    public LoiNghiepVu(HttpStatus trangThai, String ma, String thongBao) {
        super(thongBao);
        this.trangThai = trangThai;
        this.ma = ma;
    }

    public HttpStatus getTrangThai() {
        return trangThai;
    }

    public String getMa() {
        return ma;
    }
}
