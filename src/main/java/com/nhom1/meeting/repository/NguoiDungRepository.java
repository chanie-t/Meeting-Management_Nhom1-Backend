package com.nhom1.meeting.repository;

import java.util.List;
import java.util.Optional;

import com.nhom1.meeting.dto.NhanVienResponse;
import com.nhom1.meeting.model.NguoiDung;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NguoiDungRepository
        extends JpaRepository<NguoiDung, Integer> {

    Optional<NguoiDung> findByEmail(String email);

    @EntityGraph(attributePaths = { "phongBan", "vaiTro" })
    List<NguoiDung> findAllByOrderByMaNguoiDung();

    @Query("""
        select new com.nhom1.meeting.dto.NhanVienResponse(
            u.maNguoiDung, u.hoTen, u.email, p.tenPhongBan)
        from NguoiDung u join u.phongBan p
        where u.trangThai = 1 and (:tuKhoa = ''
            or locate(lower(:tuKhoa), lower(u.hoTen)) > 0
            or locate(lower(:tuKhoa), lower(u.email)) > 0)
        order by u.hoTen, u.maNguoiDung
        """)
    List<NhanVienResponse> timNhanVien(
            @Param("tuKhoa") String tuKhoa);
}