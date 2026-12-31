package com.nhom1.meeting.repository;

import java.time.LocalDateTime;
import java.util.List;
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

    // Tim phong trong theo thoi gian va so luong nguoi tham gia
    @Query("""
        SELECT p FROM PhongHop p
        WHERE p.trangThai = 'HOAT_DONG'
          AND p.sucChua >= :soNguoi
          AND NOT EXISTS (
              SELECT d FROM DatPhong d
              WHERE d.phongHop = p
                AND d.trangThai = 'DA_DAT'
                AND d.thoiGianNhanPhong < :thoiGianTraPhong
                AND d.thoiGianTraPhong > :thoiGianNhanPhong
          )
        """)
    List<PhongHop> timPhongTrong(
            @Param("thoiGianNhanPhong") LocalDateTime thoiGianNhanPhong,
            @Param("thoiGianTraPhong") LocalDateTime thoiGianTraPhong,
            @Param("soNguoi") Integer soNguoi
    );

    // Khoa phong khi xu ly dat phong
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from PhongHop p where p.maPhong = :ma")
    Optional<PhongHop> khoaDeDat(
            @Param("ma") Integer ma);
}