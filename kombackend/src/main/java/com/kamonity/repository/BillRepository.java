package com.kamonity.repository;

import com.kamonity.model.Bill;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BillRepository extends JpaRepository<Bill, Long> {
    Page<Bill> findByMeterIdAndStatus(Long meterId, Bill.BillStatus status, Pageable pageable);
    List<Bill> findByMeterIdAndStatus(Long meterId, Bill.BillStatus status);
    Page<Bill> findByStatus(Bill.BillStatus status, Pageable pageable);
    long countByMeterIdAndStatus(Long meterId, Bill.BillStatus status);
    List<Bill> findByBillingPeriod(String billingPeriod);
}