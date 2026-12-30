package com.nhom1.meeting.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "cuoc_hop")
public class CuocHop {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ma_cuoc_hop")
    private Integer maCuocHop;


    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ma_nguoi_tao", nullable = false)
    private NguoiDung nguoiTao;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ma_cuoc_hop_goc")
    private CuocHop cuocHopGoc;

    @Column(name = "tieu_de", nullable = false, length = 255)
    private String tieuDe;

    @Column(name = "noi_dung", columnDefinition = "TEXT")
    private String noiDung;

    @Column(name = "thoi_gian_bat_dau", nullable = false)
    private LocalDateTime thoiGianBatDau;

    @Column(name = "thoi_gian_ket_thuc", nullable = false)
    private LocalDateTime thoiGianKetThuc;

    @Column(name = "trang_thai", nullable = false, length = 20)
    private String trangThai = "DA_LEN_LICH";

    @Column(name = "ly_do_huy", length = 500)
    private String lyDoHuy;

    @Column(name = "loai_dinh_ky", nullable = false, length = 20)
    private String loaiDinhKy = "KHONG";

    @Column(name = "ngay_ket_thuc_lap")
    private LocalDate ngayKetThucLap;

    @Column(name = "ma_qr_checkin", unique = true, length = 100)
    private String maQrCheckin;

    @Column(name = "ma_lich_ngoai", length = 255)
    private String maLichNgoai;

    @Column(name = "ngay_tao",
            insertable = false,
            updatable = false)
    private LocalDateTime ngayTao;

    @Column(name = "ngay_cap_nhat",
            insertable = false,
            updatable = false)
    private LocalDateTime ngayCapNhat;

    public CuocHop() {
    }

    public Integer getMaCuocHop() {
        return maCuocHop;
    }

    public NguoiDung getNguoiTao() {
        return nguoiTao;
    }

    public void setNguoiTao(NguoiDung nguoiTao) {
        this.nguoiTao = nguoiTao;
    }

    public CuocHop getCuocHopGoc() {
        return cuocHopGoc;
    }

    public void setCuocHopGoc(CuocHop cuocHopGoc) {
        this.cuocHopGoc = cuocHopGoc;
    }

    public String getTieuDe() {
        return tieuDe;
    }

    public void setTieuDe(String tieuDe) {
        this.tieuDe = tieuDe;
    }

    public String getNoiDung() {
        return noiDung;
    }

    public void setNoiDung(String noiDung) {
        this.noiDung = noiDung;
    }

    public LocalDateTime getThoiGianBatDau() {
        return thoiGianBatDau;
    }

    public void setThoiGianBatDau(LocalDateTime thoiGianBatDau) {
        this.thoiGianBatDau = thoiGianBatDau;
    }

    public LocalDateTime getThoiGianKetThuc() {
        return thoiGianKetThuc;
    }

    public void setThoiGianKetThuc(LocalDateTime thoiGianKetThuc) {
        this.thoiGianKetThuc = thoiGianKetThuc;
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

    public String getLoaiDinhKy() {
        return loaiDinhKy;
    }

    public void setLoaiDinhKy(String loaiDinhKy) {
        this.loaiDinhKy = loaiDinhKy;
    }

    public LocalDate getNgayKetThucLap() {
        return ngayKetThucLap;
    }

    public void setNgayKetThucLap(LocalDate ngayKetThucLap) {
        this.ngayKetThucLap = ngayKetThucLap;
    }

    public String getMaQrCheckin() {
        return maQrCheckin;
    }

    public void setMaQrCheckin(String maQrCheckin) {
        this.maQrCheckin = maQrCheckin;
    }

    public String getMaLichNgoai() {
        return maLichNgoai;
    }

    public void setMaLichNgoai(String maLichNgoai) {
        this.maLichNgoai = maLichNgoai;
    }


    public LocalDateTime getNgayTao() {
        return ngayTao;
    }


    public LocalDateTime getNgayCapNhat() {
        return ngayCapNhat;
    }

}
