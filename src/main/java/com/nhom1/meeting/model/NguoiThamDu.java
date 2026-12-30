package com.nhom1.meeting.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "nguoi_tham_du")
public class NguoiThamDu {

    @EmbeddedId
    private NguoiThamDuId id;

    @MapsId("maCuocHop")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ma_cuoc_hop", nullable = false)
    private CuocHop cuocHop;

    @MapsId("maNguoiDung")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ma_nguoi_dung", nullable = false)
    private NguoiDung nguoiDung;

    @Column(name = "vai_tro_hop", nullable = false, length = 20)
    private String vaiTroHop = "THANH_VIEN";

    @Column(name = "ma_chu_tri", insertable = false, updatable = false)
    private Byte maChuTri;

    @Column(name = "trang_thai_phan_hoi", nullable = false, length = 20)
    private String trangThaiPhanHoi = "CHO_XAC_NHAN";

    @Column(name = "thoi_gian_phan_hoi")
    private LocalDateTime thoiGianPhanHoi;

    @Column(name = "thoi_gian_checkin")
    private LocalDateTime thoiGianCheckin;

    @Column(name = "thoi_gian_checkout")
    private LocalDateTime thoiGianCheckout;

    @Column(name = "ngay_tao", insertable = false, updatable = false)
    private LocalDateTime ngayTao;

    public NguoiThamDu() {
    }

    public NguoiThamDuId getId() {
        return id;
    }

    public void setId(NguoiThamDuId id) {
        this.id = id;
    }

    public CuocHop getCuocHop() {
        return cuocHop;
    }

    public void setCuocHop(CuocHop cuocHop) {
        this.cuocHop = cuocHop;
    }

    public NguoiDung getNguoiDung() {
        return nguoiDung;
    }

    public void setNguoiDung(NguoiDung nguoiDung) {
        this.nguoiDung = nguoiDung;
    }

    public String getVaiTroHop() {
        return vaiTroHop;
    }

    public void setVaiTroHop(String vaiTroHop) {
        this.vaiTroHop = vaiTroHop;
    }

    public Byte getMaChuTri() {
        return maChuTri;
    }

    public String getTrangThaiPhanHoi() {
        return trangThaiPhanHoi;
    }

    public void setTrangThaiPhanHoi(String trangThaiPhanHoi) {
        this.trangThaiPhanHoi = trangThaiPhanHoi;
    }

    public LocalDateTime getThoiGianPhanHoi() {
        return thoiGianPhanHoi;
    }

    public void setThoiGianPhanHoi(LocalDateTime thoiGianPhanHoi) {
        this.thoiGianPhanHoi = thoiGianPhanHoi;
    }

    public LocalDateTime getThoiGianCheckin() {
        return thoiGianCheckin;
    }

    public void setThoiGianCheckin(LocalDateTime thoiGianCheckin) {
        this.thoiGianCheckin = thoiGianCheckin;
    }

    public LocalDateTime getThoiGianCheckout() {
        return thoiGianCheckout;
    }

    public void setThoiGianCheckout(LocalDateTime thoiGianCheckout) {
        this.thoiGianCheckout = thoiGianCheckout;
    }

    public LocalDateTime getNgayTao() {
        return ngayTao;
    }
}
