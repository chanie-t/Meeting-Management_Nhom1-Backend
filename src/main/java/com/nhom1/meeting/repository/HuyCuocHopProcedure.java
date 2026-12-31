package com.nhom1.meeting.repository;

import java.sql.SQLException;
import java.util.regex.Pattern;

import com.nhom1.meeting.exception.LoiNghiepVu;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class HuyCuocHopProcedure {
    private static final Pattern LOI_HUY = Pattern.compile("^(DL02|CH0[1-4]):\\s*(.+)$", Pattern.DOTALL);
    private final JdbcTemplate jdbc;

    public HuyCuocHopProcedure(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void huy(Integer nguoiHuy, Integer maCuocHop, String lyDo) {
        jdbc.execute((ConnectionCallback<Void>) con -> {
            try (var call = con.prepareCall("{call sp_huy_cuoc_hop(?,?,?)}")) {
                call.setInt(1, nguoiHuy);
                call.setInt(2, maCuocHop);
                call.setString(3, lyDo);
                call.execute();
                return null;
            } catch (SQLException e) {
                var loi = LOI_HUY.matcher(String.valueOf(e.getMessage()));
                if (!"45000".equals(e.getSQLState()) || !loi.matches()) {
                    throw e;
                }
                HttpStatus status = switch (loi.group(1)) {
                    case "DL02" -> HttpStatus.NOT_FOUND;
                    case "CH01" -> HttpStatus.FORBIDDEN;
                    case "CH02", "CH03" -> HttpStatus.CONFLICT;
                    case "CH04" -> HttpStatus.BAD_REQUEST;
                    default -> throw e;
                };
                throw new LoiNghiepVu(status, loi.group(1), loi.group(2));
            }
        });
    }
}
