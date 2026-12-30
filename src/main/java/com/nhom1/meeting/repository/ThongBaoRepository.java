package com.nhom1.meeting.repository;

import com.nhom1.meeting.model.ThongBao;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ThongBaoRepository
        extends JpaRepository<ThongBao, Integer> {

}