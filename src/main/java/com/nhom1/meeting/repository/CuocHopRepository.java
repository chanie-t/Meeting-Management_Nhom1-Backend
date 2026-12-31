package com.nhom1.meeting.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import com.nhom1.meeting.dto.CuocHopResponse;
import com.nhom1.meeting.model.CuocHop;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CuocHopRepository extends JpaRepository<CuocHop, Integer> {

    @Query("""
        select new com.nhom1.meeting.dto.CuocHopResponse(
            h.maCuocHop, h.tieuDe, h.thoiGianBatDau, h.thoiGianKetThuc, h.trangThai,
            case when h.nguoiTao.maNguoiDung = :toi then true else false end, p.tenPhong)
        from CuocHop h
        left join DatPhong d on d.cuocHop = h and d.trangThai = 'DA_DAT'
        left join d.phongHop p
        where (h.nguoiTao.maNguoiDung = :toi or exists (
            select 1 from NguoiThamDu n where n.cuocHop = h and n.id.maNguoiDung = :toi))
          and (:tu is null or h.thoiGianKetThuc > :tu)
          and (:den is null or h.thoiGianBatDau < :den)
        order by h.thoiGianBatDau, h.maCuocHop
        """)
    List<CuocHopResponse> lichCuaToi(@Param("toi") Integer toi,
            @Param("tu") LocalDateTime tu, @Param("den") LocalDateTime den);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select h from CuocHop h where h.maCuocHop = :ma")
    Optional<CuocHop> khoaDeMoi(@Param("ma") Integer ma);
}
