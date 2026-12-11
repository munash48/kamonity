package com.kamonity.repository;

import com.kamonity.model.AssetMetadata;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AssetMetadataRepository extends JpaRepository<AssetMetadata, Long> {
    Optional<AssetMetadata> findByAssetId(Long assetId);
}