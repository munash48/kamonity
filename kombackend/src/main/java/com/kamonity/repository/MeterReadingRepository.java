package com.kamonity.repository;

import com.kamonity.model.MeterReading;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface MeterReadingRepository extends JpaRepository<MeterReading, Long> {
    List<MeterReading> findByMeterIdOrderByReadingDateAsc(Long meterId);
    Page<MeterReading> findByReadingDateBetween(LocalDate start, LocalDate end, Pageable pageable);
    List<MeterReading> findByMeterIdAndStatus(Long meterId, MeterReading.ReadingStatus status);
    List<MeterReading> findByMeterIdAndReadingDateBefore(Long meterId, LocalDate date);
    boolean existsByMeterIdAndReadingDate(Long meterId, LocalDate readingDate);
    long countByMeterId(Long meterId);
}