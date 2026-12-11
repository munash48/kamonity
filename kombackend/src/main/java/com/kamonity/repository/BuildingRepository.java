package com.kamonity.repository;

import com.kamonity.model.Building;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BuildingRepository extends JpaRepository<Building, Long> {
    List<Building> findByOwnerIdOrderByCreatedAtDesc(Long ownerId);
    List<Building> findByLandId(Long landId);
    Page<Building> findByStatusNotIn(List<String> statuses, Pageable pageable);
    Optional<Building> findByIdAndStatusNot(Long id, String status);
    long countByLandId(Long landId);
}