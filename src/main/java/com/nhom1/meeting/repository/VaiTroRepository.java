
package com.nhom1.meeting.repository;

import com.nhom1.meeting.model.VaiTro;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface VaiTroRepository extends JpaRepository<VaiTro, Integer> {

    Optional<VaiTro> findByTenVaiTro(String tenVaiTro);

    List<VaiTro> findByTrangThaiOrderByMaVaiTro(Byte trangThai);
}
