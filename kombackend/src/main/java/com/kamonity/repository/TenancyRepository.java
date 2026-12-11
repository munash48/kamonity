package com.kamonity.repository;

import com.kamonity.model.Room;
import com.kamonity.model.Tenancy;
import com.kamonity.model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TenancyRepository extends JpaRepository<Tenancy, Long> {
    Page<Tenancy> findByTenantId(Long tenantId, Pageable pageable);
    Page<Tenancy> findByStatus(Tenancy.TenancyStatus status, Pageable pageable);
    List<Tenancy> findByRoomIdAndStatus(Long roomId, Tenancy.TenancyStatus status);
    Optional<Tenancy> findByRoomIdAndStatus(Long roomId, Tenancy.TenancyStatus status);
    List<Tenancy> findByTenantIdAndStatus(Long tenantId, Tenancy.TenancyStatus status);
    List<Tenancy> findByStatusAndEndDateBefore(Tenancy.TenancyStatus status, java.time.LocalDate date);
}