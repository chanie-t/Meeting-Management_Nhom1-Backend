
package com.nhom1.meeting.repository;

import com.nhom1.meeting.model.PhongBan;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PhongBanRepository extends JpaRepository<PhongBan, Integer> {

    Optional<PhongBan> findByTenPhongBan(String tenPhongBan);

    Optional<PhongBan> findFirstByOrderByMaPhongBan();

    List<PhongBan> findByTrangThaiOrderByMaPhongBan(Byte trangThai);
}
