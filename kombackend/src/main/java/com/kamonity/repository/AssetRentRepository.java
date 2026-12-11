package com.kamonity.repository;

import com.kamonity.model.AssetRent;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AssetRentRepository extends JpaRepository<AssetRent, Long> {
    Page<AssetRent> findByTenantId(Long tenantId, Pageable pageable);
    Page<AssetRent> findByStatus(AssetRent.AssetRentStatus status, Pageable pageable);
    List<AssetRent> findByAssetIdAndStatus(Long assetId, AssetRent.AssetRentStatus status);
    List<AssetRent> findByTenantIdAndStatus(Long tenantId, AssetRent.AssetRentStatus status);
}