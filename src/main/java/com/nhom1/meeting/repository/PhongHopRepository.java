package com.nhom1.meeting.repository;

import com.nhom1.meeting.model.PhongHop;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PhongHopRepository extends JpaRepository<PhongHop, Integer> {

    boolean existsByTenPhong(String tenPhong);

    boolean existsByTenPhongAndMaPhongNot(String tenPhong, Integer maPhong);
}