package com.nhom1.meeting.repository;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import com.nhom1.meeting.dto.PhongTrongResponse;
import com.nhom1.meeting.exception.LoiNghiepVu;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class PhongTrongProcedure {

    private final JdbcTemplate jdbc;

    public PhongTrongProcedure(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<PhongTrongResponse> timPhongTrong(
            Integer maNguoiDung,
            java.time.LocalDateTime gioNhan,
            java.time.LocalDateTime gioTra,
            Integer soNguoi,
            String viTri) {

        return jdbc.execute((ConnectionCallback<List<PhongTrongResponse>>) con -> {
            try (var call = con.prepareCall("{call sp_xem_phong_trong(?,?,?,?,?)}")) {
                call.setObject(1, maNguoiDung);
                call.setObject(2, gioNhan);
                call.setObject(3, gioTra);
                call.setObject(4, soNguoi);
                call.setObject(5, viTri);

                boolean coKetQua = call.execute();
                List<PhongTrongResponse> ketQua = new ArrayList<>();

                if (coKetQua) {
                    try (var rs = call.getResultSet()) {
                        while (rs.next()) {
                            ketQua.add(new PhongTrongResponse(
                                    rs.getInt("ma_phong"),
                                    rs.getString("ten_phong"),
                                    rs.getString("vi_tri"),
                                    rs.getInt("suc_chua"),
                                    rs.getString("mo_ta"),
                                    rs.getInt("bi_han_che") != 0,
                                    rs.getString("ly_do_han_che")));
                        }
                    }
                }

                return ketQua;

            } catch (SQLException e) {
                if (!"45000".equals(e.getSQLState())) {
                    throw e;
                }

                throw new LoiNghiepVu(
                        HttpStatus.BAD_REQUEST,
                        "PT01",
                        e.getMessage());
            }
        });
    }
}