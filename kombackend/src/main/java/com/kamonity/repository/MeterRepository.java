package com.kamonity.repository;

import com.kamonity.model.Meter;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MeterRepository extends JpaRepository<Meter, Long> {
    List<Meter> findByOwnerIdOrderByCreatedAtDesc(Long ownerId);
    List<Meter> findByUtilityAndStatus(Meter.UtilityType utility, Meter.MeterStatus status);
    List<Meter> findBySpaceKindAndSpaceId(String spaceKind, Long spaceId);
    Page<Meter> findByStatus(Meter.MeterStatus status, Pageable pageable);
    Optional<Meter> findByIdAndStatusNot(Long id, Meter.MeterStatus status);
    Optional<Meter> findByMeterNumberIgnoreCaseAndUtility(String meterNumber, Meter.UtilityType utility);
    long countByOwnerIdAndStatus(Long ownerId, Meter.MeterStatus status);
}