package com.kamonity.repository;

import com.kamonity.model.Land;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface LandRepository extends JpaRepository<Land, Long> {
    List<Land> findByOwnerIdOrderByCreatedAtDesc(Long ownerId);
    Page<Land> findByStatusNotIn(List<String> statuses, Pageable pageable);
    Page<Land> findByDistrictContainingIgnoreCaseAndStatusNotIn(String district, List<String> statuses, Pageable pageable);
    Optional<Land> findByIdAndStatusNot(Long id, String status);
    Optional<Land> findByPlotNumberIgnoreCaseAndDistrictIgnoreCaseAndStatusNotIn(String plotNumber, String district, List<String> statuses);
    boolean existsByPlotNumberIgnoreCaseAndDistrictIgnoreCaseAndStatusNotIn(String plotNumber, String district, List<String> statuses);

    @Query("SELECT l FROM Land l WHERE LOWER(l.name) LIKE LOWER(CONCAT('%', :query, '%')) AND l.status = 'AVAILABLE'")
    Page<Land> searchByName(@Param("query") String query, Pageable pageable);

    @Query("SELECT l FROM Land l WHERE LOWER(l.district) LIKE LOWER(CONCAT('%', :query, '%')) AND l.status = 'AVAILABLE'")
    Page<Land> searchByDistrict(@Param("query") String query, Pageable pageable);
}