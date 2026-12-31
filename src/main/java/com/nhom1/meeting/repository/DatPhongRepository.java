package com.nhom1.meeting.repository;

import java.time.LocalDateTime;
import java.util.Optional;

import com.nhom1.meeting.model.DatPhong;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DatPhongRepository
        extends JpaRepository<DatPhong, Integer> {

    @Query("""
        select d from DatPhong d join fetch d.phongHop
        where d.cuocHop.maCuocHop = :ma
        and d.trangThai = 'DA_DAT'
        """)
    Optional<DatPhong> phongDangDat(
            @Param("ma") Integer ma);

    @Query("select d.cuocHop.maCuocHop from DatPhong d where d.maDatPhong = :ma")
    Optional<Integer> timMaCuocHop(@Param("ma") Integer ma);

    boolean existsByPhongHop_MaPhongAndTrangThaiAndThoiGianTraPhongAfter(
            Integer maPhong,
            String trangThai,
            LocalDateTime thoiDiemHienTai
    );

    @Query("""
        select count(d) > 0 from DatPhong d
        where d.phongHop.maPhong = :ma
        and d.trangThai = 'DA_DAT'
        and :nhan < d.thoiGianTraPhong
        and :tra > d.thoiGianNhanPhong
        """)
    boolean trungGio(
            @Param("ma") Integer ma,
            @Param("nhan") LocalDateTime nhan,
            @Param("tra") LocalDateTime tra);
}