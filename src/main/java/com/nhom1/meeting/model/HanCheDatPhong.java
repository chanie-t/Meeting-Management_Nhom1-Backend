package com.nhom1.meeting.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "han_che_dat_phong")
public class HanCheDatPhong {

    @EmbeddedId
    private HanCheDatPhongId id;

    @MapsId("maPhong")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ma_phong", nullable = false)
    private PhongHop phongHop;

    @MapsId("maNguoiDung")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ma_nguoi_dung", nullable = false)
    private NguoiDung nguoiDung;

    @Column(name = "ly_do", length = 500)
    private String lyDo;

    @Column(name = "ngay_tao",
            insertable = false,
            updatable = false)
    private LocalDateTime ngayTao;

    public HanCheDatPhong() {
    }

    public HanCheDatPhongId getId() {
        return id;
    }

    public void setId(HanCheDatPhongId id) {
        this.id = id;
    }

    public PhongHop getPhongHop() {
        return phongHop;
    }

    public void setPhongHop(PhongHop phongHop) {
        this.phongHop = phongHop;
    }

    public NguoiDung getNguoiDung() {
        return nguoiDung;
    }

    public void setNguoiDung(NguoiDung nguoiDung) {
        this.nguoiDung = nguoiDung;
    }

    public String getLyDo() {
        return lyDo;
    }

    public void setLyDo(String lyDo) {
        this.lyDo = lyDo;
    }

    public LocalDateTime getNgayTao() {
        return ngayTao;
    }
}
