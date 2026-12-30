package com.nhom1.meeting.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class HanCheDatPhongId implements Serializable {

    private static final long serialVersionUID = 1L;

    @Column(name = "ma_nguoi_dung", nullable = false)
    private Integer maNguoiDung;

    @Column(name = "ma_phong", nullable = false)
    private Integer maPhong;

    public HanCheDatPhongId() {
    }

    public HanCheDatPhongId(Integer maNguoiDung, Integer maPhong) {
        this.maNguoiDung = maNguoiDung;
        this.maPhong = maPhong;
    }

    public Integer getMaNguoiDung() {
        return maNguoiDung;
    }

    public void setMaNguoiDung(Integer maNguoiDung) {
        this.maNguoiDung = maNguoiDung;
    }

    public Integer getMaPhong() {
        return maPhong;
    }

    public void setMaPhong(Integer maPhong) {
        this.maPhong = maPhong;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;

        if (!(o instanceof HanCheDatPhongId that)) return false;

        return Objects.equals(maNguoiDung, that.maNguoiDung)
                && Objects.equals(maPhong, that.maPhong);
    }

    @Override
    public int hashCode() {
        return Objects.hash(maNguoiDung, maPhong);
    }
}