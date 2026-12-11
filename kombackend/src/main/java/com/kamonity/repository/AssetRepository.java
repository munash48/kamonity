package com.kamonity.repository;

import com.kamonity.model.Asset;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AssetRepository extends JpaRepository<Asset, Long> {
    Optional<Asset> findByAssetTag(String assetTag);
    Page<Asset> findByOwnerId(Long ownerId, Pageable pageable);
    Page<Asset> findByCategory(String category, Pageable pageable);
    Page<Asset> findByStatus(String status, Pageable pageable);
    List<Asset> findByAssignedToId(Long assignedToId);
    List<Asset> findByCategoryAndStatus(String category, String status);
}