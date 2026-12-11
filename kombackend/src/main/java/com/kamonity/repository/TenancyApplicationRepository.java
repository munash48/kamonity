package com.kamonity.repository;

import com.kamonity.model.Room;
import com.kamonity.model.TenancyApplication;
import com.kamonity.model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TenancyApplicationRepository extends JpaRepository<TenancyApplication, Long> {
    Page<TenancyApplication> findByApplicantId(Long applicantId, Pageable pageable);
    Page<TenancyApplication> findByStatus(TenancyApplication.ApplicationStatus status, Pageable pageable);
    List<TenancyApplication> findByRoomAndStatus(Room room, TenancyApplication.ApplicationStatus status);
    List<TenancyApplication> findByApplicantIdAndStatus(Long applicantId, TenancyApplication.ApplicationStatus status);
    List<TenancyApplication> findByStatusOrderByCreatedAtDesc(TenancyApplication.ApplicationStatus status);
}