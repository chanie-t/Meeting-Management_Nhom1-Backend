package com.nhom1.meeting.dto;

public record PhongTrongResponse(
        Integer maPhong,
        String tenPhong,
        String viTri,
        Integer sucChua,
        String moTa,
        Boolean biHanChe,
        String lyDoHanChe) {
}