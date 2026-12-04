package com.kamonity.repository;

import com.kamonity.model.AccountVerificationRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import java.util.List;
import java.util.Optional;

public interface AccountVerificationRequestRepository extends JpaRepository<AccountVerificationRequest,Long> {
    @EntityGraph(attributePaths="user") List<AccountVerificationRequest> findAllByStatusOrderByRequestedAtAsc(AccountVerificationRequest.Status status);
    @EntityGraph(attributePaths={"user","reviewedBy"}) Optional<AccountVerificationRequest> findFirstByUser_IdAndStatusOrderByRequestedAtDesc(Long userId,AccountVerificationRequest.Status status);
    boolean existsByTransactionIdAndStatusNot(String transactionId,AccountVerificationRequest.Status status);
    List<AccountVerificationRequest> findAllByStatusAndReviewedAtNotNull(AccountVerificationRequest.Status status);
    long countByStatus(AccountVerificationRequest.Status status);
    long countByStatusAndExpiresAtAfter(AccountVerificationRequest.Status status,java.time.Instant now);
    Optional<AccountVerificationRequest> findFirstByUser_IdAndStatusAndExpiresAtAfterOrderByRequestedAtDesc(Long userId,AccountVerificationRequest.Status status,java.time.Instant now);
    boolean existsByUser_IdAndStatus(Long userId,AccountVerificationRequest.Status status);
}
