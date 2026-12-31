package com.nhom1.meeting.dto;

public record PhongHopRequest(
        String tenPhong,
        String viTri,
        Integer sucChua,
        String moTa,
        String trangThai
) {
}