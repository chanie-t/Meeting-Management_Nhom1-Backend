package com.nhom1.meeting.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "dat_phong")
public class DatPhong {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ma_dat_phong")
    private Integer maDatPhong;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ma_cuoc_hop", nullable = false)
    private CuocHop cuocHop;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ma_phong", nullable = false)
    private PhongHop phongHop;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ma_nguoi_dat", nullable = false)
    private NguoiDung nguoiDat;

    @Column(name = "thoi_gian_nhan_phong", nullable = false)
    private LocalDateTime thoiGianNhanPhong;

    @Column(name = "thoi_gian_tra_phong", nullable = false)
    private LocalDateTime thoiGianTraPhong;

    @Column(name = "trang_thai", nullable = false, length = 20)
    private String trangThai = "DA_DAT";

    @Column(name = "ly_do_huy", length = 500)
    private String lyDoHuy;

    @Column(name = "ngay_tao",
            insertable = false,
            updatable = false)
    private LocalDateTime ngayTao;

    public DatPhong() {
    }

    public Integer getMaDatPhong() {
        return maDatPhong;
    }

    public CuocHop getCuocHop() {
        return cuocHop;
    }

    public void setCuocHop(CuocHop cuocHop) {
        this.cuocHop = cuocHop;
    }

    public PhongHop getPhongHop() {
        return phongHop;
    }

    public void setPhongHop(PhongHop phongHop) {
        this.phongHop = phongHop;
    }

    public NguoiDung getNguoiDat() {
        return nguoiDat;
    }

    public void setNguoiDat(NguoiDung nguoiDat) {
        this.nguoiDat = nguoiDat;
    }

    public LocalDateTime getThoiGianNhanPhong() {
        return thoiGianNhanPhong;
    }

    public void setThoiGianNhanPhong(LocalDateTime thoiGianNhanPhong) {
        this.thoiGianNhanPhong = thoiGianNhanPhong;
    }

    public LocalDateTime getThoiGianTraPhong() {
        return thoiGianTraPhong;
    }

    public void setThoiGianTraPhong(LocalDateTime thoiGianTraPhong) {
        this.thoiGianTraPhong = thoiGianTraPhong;
    }

    public String getTrangThai() {
        return trangThai;
    }

    public void setTrangThai(String trangThai) {
        this.trangThai = trangThai;
    }

    public String getLyDoHuy() {
        return lyDoHuy;
    }

    public void setLyDoHuy(String lyDoHuy) {
        this.lyDoHuy = lyDoHuy;
    }

    public LocalDateTime getNgayTao() {
        return ngayTao;
    }
}
