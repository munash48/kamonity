package com.kamonity.repository;
import com.kamonity.model.SystemSuggestion;
import org.springframework.data.domain.Page;import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;import org.springframework.data.jpa.repository.Query;import org.springframework.data.repository.query.Param;
import java.time.Instant;import java.util.List;
public interface SystemSuggestionRepository extends JpaRepository<SystemSuggestion,Long>{
 long countByUser_IdAndCreatedAtGreaterThanEqual(Long userId,Instant since);
 long countByStatus(String status);
 @Query("select s.status, count(s) from SystemSuggestion s group by s.status") List<Object[]> countGroupedByStatus();
 boolean existsByUser_IdAndContentHashAndCreatedAtGreaterThanEqual(Long userId,String hash,Instant since);
 @Query("select s from SystemSuggestion s where s.nameNormalized=:normalized and s.status in :statuses order by s.createdAt asc") List<SystemSuggestion> findOpenByNormalizedName(@Param("normalized") String normalized,@Param("statuses") List<String> statuses);
 @Query("select s from SystemSuggestion s where (:status is null or s.status=:status) and (:fromDate is null or s.createdAt>=:fromDate) and (:toDate is null or s.createdAt<=:toDate) and (:q is null or lower(s.name) like lower(concat('%',:q,'%')) or lower(s.description) like lower(concat('%',:q,'%')))" ) Page<SystemSuggestion> search(@Param("status") String status,@Param("fromDate") Instant fromDate,@Param("toDate") Instant toDate,@Param("q") String query,Pageable pageable);
 @Query("select count(s) from SystemSuggestion s where s.nameNormalized=:normalized") long countSupporters(@Param("normalized") String normalized);
}
