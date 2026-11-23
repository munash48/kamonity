package com.kamonity.repository;

import com.kamonity.model.Advert;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface AdvertRepository extends JpaRepository<Advert, Long> {
    @Query("SELECT a FROM Advert a WHERE a.status = 'APPROVED' AND a.active = true AND a.approvedAt IS NOT NULL AND a.expiresAt IS NOT NULL AND a.approvedAt <= :now AND a.expiresAt > :now AND NOT EXISTS (SELECT newer.id FROM Advert newer WHERE newer.supersedes = a AND newer.active = true) ORDER BY function('rand')")
    List<Advert> findRunningRandom(@Param("now")java.time.LocalDateTime now,org.springframework.data.domain.Pageable pageable);

    @Query("SELECT a FROM Advert a WHERE a.id=:id AND a.status='APPROVED' AND a.active=true AND a.approvedAt<=:now AND a.expiresAt>:now")
    java.util.Optional<Advert> findRunningById(@Param("id")Long id,@Param("now")java.time.LocalDateTime now);

    long countByStatus(Advert.Status status);
    long countByStatusAndActiveTrue(Advert.Status status);
    @Query("select a.currency, sum(a.amount) from Advert a where a.status='APPROVED' and a.active=true group by a.currency") List<Object[]> sumApprovedActiveAmountByCurrency();
    List<Advert> findByStatusAndActiveTrueOrderByCreatedAtDesc(Advert.Status status);

    @Query("SELECT COUNT(a) FROM Advert a WHERE a.status = 'APPROVED' AND a.createdAt < :cutoff AND a.expiresAt IS NULL")
    long countApprovedOlderThan(@Param("cutoff") java.time.LocalDateTime cutoff);

    List<Advert> findByOwnerIdOrderByCreatedAtDesc(Long ownerId);
    @Query("select a from Advert a where a.owner.id=:ownerId and a.active=true order by a.createdAt desc") List<Advert> findByOwnerIdAndActiveTrueOrderByCreatedAtDesc(@Param("ownerId")Long ownerId);
    @Query("select count(c) from AdvertClick c where c.advert.id=:advertId") long countClicks(@Param("advertId")Long advertId);
    java.util.Optional<Advert> findByIdAndOwnerIdAndActiveTrue(Long id, Long ownerId);
}