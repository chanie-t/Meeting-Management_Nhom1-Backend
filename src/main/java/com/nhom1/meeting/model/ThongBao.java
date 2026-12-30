package com.nhom1.meeting.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "thong_bao")
public class ThongBao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ma_thong_bao")
    private Integer maThongBao;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ma_nguoi_nhan", nullable = false)
    private NguoiDung nguoiNhan;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ma_cuoc_hop")
    private CuocHop cuocHop;

    @Column(name = "loai_thong_bao", nullable = false, length = 20)
    private String loaiThongBao;

    @Column(name = "kenh_gui", nullable = false, length = 20)
    private String kenhGui = "CA_HAI";

    @Column(name = "tieu_de", nullable = false, length = 255)
    private String tieuDe;

    @Column(name = "noi_dung", nullable = false,
            columnDefinition = "TEXT")
    private String noiDung;

    @Column(name = "thoi_gian_gui",
            insertable = false,
            updatable = false)
    private LocalDateTime thoiGianGui;

    @Column(name = "da_doc", nullable = false)
    private Byte daDoc = 0;

    public ThongBao() {
    }

    public Integer getMaThongBao() {
        return maThongBao;
    }

    public NguoiDung getNguoiNhan() {
        return nguoiNhan;
    }

    public void setNguoiNhan(NguoiDung nguoiNhan) {
        this.nguoiNhan = nguoiNhan;
    }

    public CuocHop getCuocHop() {
        return cuocHop;
    }

    public void setCuocHop(CuocHop cuocHop) {
        this.cuocHop = cuocHop;
    }

    public String getLoaiThongBao() {
        return loaiThongBao;
    }

    public void setLoaiThongBao(String loaiThongBao) {
        this.loaiThongBao = loaiThongBao;
    }

    public String getKenhGui() {
        return kenhGui;
    }

    public void setKenhGui(String kenhGui) {
        this.kenhGui = kenhGui;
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

    public LocalDateTime getThoiGianGui() {
        return thoiGianGui;
    }

    public Byte getDaDoc() {
        return daDoc;
    }

    public void setDaDoc(Byte daDoc) {
        this.daDoc = daDoc;
    }
}
