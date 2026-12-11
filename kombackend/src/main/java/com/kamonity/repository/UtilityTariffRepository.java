package com.kamonity.repository;

import com.kamonity.model.Meter;
import com.kamonity.model.UtilityTariff;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface UtilityTariffRepository extends JpaRepository<UtilityTariff, Long> {
    List<UtilityTariff> findByUtilityOrderByEffectiveFromDesc(Meter.UtilityType utility);
    Optional<UtilityTariff> findFirstByUtilityAndEffectiveFromBeforeOrderByEffectiveFromDesc(
            Meter.UtilityType utility, LocalDate effectiveFrom);
    Page<UtilityTariff> findByUtility(Meter.UtilityType utility, Pageable pageable);
    void deleteById(Long id);
}