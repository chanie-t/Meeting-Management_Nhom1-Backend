package com.nhom1.meeting.repository;

import java.util.Optional;

import jakarta.persistence.LockModeType;

import com.nhom1.meeting.model.PhongHop;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PhongHopRepository
        extends JpaRepository<PhongHop, Integer> {

    boolean existsByTenPhong(String tenPhong);

    boolean existsByTenPhongAndMaPhongNot(
            String tenPhong, Integer maPhong);

    // Khoa phong khi xu ly cap nhat trang thai
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from PhongHop p where p.maPhong = :ma")
    Optional<PhongHop> khoaDeDat(
            @Param("ma") Integer ma);
}