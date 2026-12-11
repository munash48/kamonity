package com.kamonity.repository;

import com.kamonity.model.Room;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RoomRepository extends JpaRepository<Room, Long> {
    List<Room> findByOwnerIdOrderByCreatedAtDesc(Long ownerId);
    List<Room> findByBuildingId(Long buildingId);
    Page<Room> findByStatusNotIn(List<String> statuses, Pageable pageable);
    Page<Room> findByBuildingIdAndStatusNotIn(Long buildingId, List<String> statuses, Pageable pageable);
    Optional<Room> findByIdAndStatusNot(Long id, String status);
    long countByBuildingId(Long buildingId);
    long countByStatus(String status);
}