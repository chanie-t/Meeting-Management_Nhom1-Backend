package com.nhom1.meeting.repository;

import com.nhom1.meeting.model.NguoiThamDu;
import com.nhom1.meeting.model.NguoiThamDuId;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NguoiThamDuRepository
        extends JpaRepository<NguoiThamDu, NguoiThamDuId> {

}