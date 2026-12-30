package com.nhom1.meeting.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class NguoiThamDuId implements Serializable {

    private static final long serialVersionUID = 1L;

    @Column(name = "ma_cuoc_hop", nullable = false)
    private Integer maCuocHop;

    @Column(name = "ma_nguoi_dung", nullable = false)
    private Integer maNguoiDung;

    public NguoiThamDuId() {
    }

    public NguoiThamDuId(Integer maCuocHop, Integer maNguoiDung) {
        this.maCuocHop = maCuocHop;
        this.maNguoiDung = maNguoiDung;
    }

    public Integer getMaCuocHop() {
        return maCuocHop;
    }

    public void setMaCuocHop(Integer maCuocHop) {
        this.maCuocHop = maCuocHop;
    }

    public Integer getMaNguoiDung() {
        return maNguoiDung;
    }

    public void setMaNguoiDung(Integer maNguoiDung) {
        this.maNguoiDung = maNguoiDung;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;

        if (!(o instanceof NguoiThamDuId that)) return false;

        return Objects.equals(maCuocHop, that.maCuocHop)
                && Objects.equals(maNguoiDung, that.maNguoiDung);
    }

    @Override
    public int hashCode() {
        return Objects.hash(maCuocHop, maNguoiDung);
    }
}