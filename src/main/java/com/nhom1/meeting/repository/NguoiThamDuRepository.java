package com.nhom1.meeting.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import com.nhom1.meeting.dto.NguoiBanResponse;
import com.nhom1.meeting.dto.NguoiThamDuResponse;
import com.nhom1.meeting.model.NguoiThamDu;
import com.nhom1.meeting.model.NguoiThamDuId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NguoiThamDuRepository
        extends JpaRepository<NguoiThamDu, NguoiThamDuId> {

    @Query("""
        select new com.nhom1.meeting.dto.NguoiBanResponse(
            u.maNguoiDung, u.hoTen, h.thoiGianBatDau, h.thoiGianKetThuc)
        from NguoiThamDu n
        join n.nguoiDung u
        join n.cuocHop h
        where u.maNguoiDung in :dsMa
          and h.trangThai <> 'DA_HUY'
          and h.thoiGianBatDau < :ketThuc
          and h.thoiGianKetThuc > :batDau
          and (:boQua is null or h.maCuocHop <> :boQua)
        order by u.maNguoiDung, h.thoiGianBatDau
        """)
    List<NguoiBanResponse> timNguoiBan(
            @Param("dsMa") Set<Integer> dsMa,
            @Param("batDau") LocalDateTime batDau,
            @Param("ketThuc") LocalDateTime ketThuc,
            @Param("boQua") Integer boQuaCuocHop);

    @Query("""
        select new com.nhom1.meeting.dto.NguoiThamDuResponse(
            u.maNguoiDung, u.hoTen, n.vaiTroHop, n.trangThaiPhanHoi)
        from NguoiThamDu n join n.nguoiDung u
        where n.id.maCuocHop = :ma
        order by u.maNguoiDung
        """)
    List<NguoiThamDuResponse> danhSach(@Param("ma") Integer ma);

    long countByIdMaCuocHop(Integer ma);

    boolean existsByIdMaCuocHopAndIdMaNguoiDungIn(Integer ma, Set<Integer> dsMa);
}
