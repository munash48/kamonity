package com.kamonity.repository;

import com.kamonity.model.AdPaymentLedger;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.time.Instant;
import java.util.List;

public interface AdPaymentLedgerRepository extends JpaRepository<AdPaymentLedger,Long> {
    boolean existsByTransactionId(String transactionId);
    boolean existsByProviderEventId(String providerEventId);
    @Query("select l from AdPaymentLedger l join fetch l.advert order by l.verifiedAt desc")
    List<AdPaymentLedger> findAllWithAdvert();
    @Query("select l from AdPaymentLedger l join fetch l.advert where l.advert.id=:advertId order by l.verifiedAt desc")
    List<AdPaymentLedger> findAllByAdvertId(@org.springframework.data.repository.query.Param("advertId")Long advertId);
}
