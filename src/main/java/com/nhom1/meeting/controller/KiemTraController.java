package com.nhom1.meeting.controller;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class KiemTraController {

    // Frontend và thành viên gọi API này để biết backend đã chạy
    @GetMapping("/api/kiem-tra")
    public Map<String, String> kiemTra() {
        return Map.of("trangThai", "OK");
    }
}
