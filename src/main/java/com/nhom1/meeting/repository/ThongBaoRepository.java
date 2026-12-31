package com.nhom1.meeting.repository;

import com.nhom1.meeting.model.ThongBao;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ThongBaoRepository
        extends JpaRepository<ThongBao, Integer> {

    @Modifying(flushAutomatically = true)
    @Query(value = """
        INSERT INTO thong_bao (ma_nguoi_nhan, ma_cuoc_hop, loai_thong_bao, kenh_gui, tieu_de, noi_dung, da_doc)
        SELECT ma_nguoi_dung, ma_cuoc_hop, 'CAP_NHAT', 'CA_HAI', LEFT(:tieuDe, 255), :noiDung, 0
        FROM nguoi_tham_du WHERE ma_cuoc_hop = :ma
        """, nativeQuery = true)
    void thongBaoCapNhat(@Param("ma") Integer ma, @Param("tieuDe") String tieuDe,
            @Param("noiDung") String noiDung);
}
