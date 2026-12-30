
package com.nhom1.meeting.repository;

import com.nhom1.meeting.model.NguoiDung;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface NguoiDungRepository extends JpaRepository<NguoiDung, Integer> {

    Optional<NguoiDung> findByEmail(String email);

    // Lấy luôn phòng ban, vai trò trong một câu truy vấn
    @EntityGraph(attributePaths = { "phongBan", "vaiTro" })
    List<NguoiDung> findAllByOrderByMaNguoiDung();
}
