package com.nhom1.meeting;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

// Để trống ADMIN_* để chạy test không tạo tài khoản quản trị trong CSDL thật
@SpringBootTest(properties = { "ADMIN_EMAIL=", "ADMIN_PASSWORD=" })
class MeetingManagementApplicationTests {

	@Test
	void contextLoads() {
	}

}
