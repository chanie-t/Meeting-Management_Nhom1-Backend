package com.nhom1.meeting.repository;

import java.sql.SQLException;
import java.sql.Types;
import java.util.regex.Pattern;

import com.nhom1.meeting.dto.TaoCuocHopRequest;
import com.nhom1.meeting.dto.TaoCuocHopResponse;
import com.nhom1.meeting.exception.LoiNghiepVu;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.ObjectMapper;

@Repository
public class DatPhongHopProcedure {

    private final JdbcTemplate jdbc;
    private final ObjectMapper json;
    private static final Pattern LOI_DP = Pattern.compile("^(DP(?:0[1-9]|1[0-2])):\\s*(.+)$", Pattern.DOTALL);

    public DatPhongHopProcedure(JdbcTemplate jdbc, ObjectMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    public TaoCuocHopResponse tao(Integer nguoiTao, TaoCuocHopRequest r) {
        var phong = r.datPhong();
        String dsMoi = r.dsNguoiMoi() == null ? "[]" : json.writeValueAsString(r.dsNguoiMoi());
        return jdbc.execute((ConnectionCallback<TaoCuocHopResponse>) con -> {
            try (var call = con.prepareCall("{call sp_dat_phong_hop(?,?,?,?,?,?,?,?,?,?,?)}")) {
                call.setInt(1, nguoiTao);
                call.setString(2, r.tieuDe());
                call.setString(3, r.noiDung());
                call.setObject(4, r.thoiGianBatDau());
                call.setObject(5, r.thoiGianKetThuc());
                call.setString(6, dsMoi);
                call.setObject(7, phong == null ? null : phong.maPhong());
                call.setObject(8, phong == null ? null : phong.thoiGianNhanPhong());
                call.setObject(9, phong == null ? null : phong.thoiGianTraPhong());
                call.registerOutParameter(10, Types.INTEGER);
                call.registerOutParameter(11, Types.LONGVARCHAR);
                call.execute();
                return new TaoCuocHopResponse(call.getInt(10), call.getString(11));
            } catch (SQLException e) {
                var loi = LOI_DP.matcher(String.valueOf(e.getMessage()));
                if (!"45000".equals(e.getSQLState()) || !loi.matches()) {
                    throw e;
                }
                HttpStatus status = switch (loi.group(1)) {
                    case "DP03", "DP07" -> HttpStatus.FORBIDDEN;
                    case "DP05", "DP08", "DP09", "DP10" -> HttpStatus.CONFLICT;
                    default -> HttpStatus.BAD_REQUEST;
                };
                throw new LoiNghiepVu(status, loi.group(1), loi.group(2));
            }
        });
    }
}
