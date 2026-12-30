package com.nhom1.meeting.repository;

import com.nhom1.meeting.model.HanCheDatPhong;
import com.nhom1.meeting.model.HanCheDatPhongId;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HanCheDatPhongRepository
        extends JpaRepository<HanCheDatPhong, HanCheDatPhongId> {

}