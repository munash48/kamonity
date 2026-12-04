package com.kamonity.controller;

import com.kamonity.config.WriteAccess;
import com.kamonity.model.AccountVerificationRequest;
import com.kamonity.model.User;
import com.kamonity.repository.AccountVerificationRequestRepository;
import com.kamonity.repository.UserRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import java.util.List;

@RestController @RequestMapping("/api/v1")
public class AccountVerificationController {
    public static final long MONTHLY_FEE_UGX=10000L;
    private final WriteAccess access; private final AccountVerificationRequestRepository requests; private final UserRepository users;
    public AccountVerificationController(WriteAccess access,AccountVerificationRequestRepository requests,UserRepository users){this.access=access;this.requests=requests;this.users=users;}

    @GetMapping("/users/me/verification") @Transactional(readOnly=true)
    public VerificationStatus mine(){User actor=access.requireUser(null,false);return current(actor.getId());}

    @PostMapping("/users/me/verification") @Transactional
    public VerificationStatus request(@Valid @RequestBody VerificationInput input){User actor=access.requireUser(null,true);if(!List.of("MOBILE_MONEY","BANK_TRANSFER").contains(input.paymentMethod()))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Unsupported payment method.");AccountVerificationRequest.SubscriptionTerm term;try{term=AccountVerificationRequest.SubscriptionTerm.valueOf(input.subscriptionTerm()==null?"MONTHLY":input.subscriptionTerm().toUpperCase(java.util.Locale.ROOT));}catch(IllegalArgumentException e){throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Subscription term must be MONTHLY or ANNUAL.");}String transaction=input.transactionId()==null?"":input.transactionId().trim();if("MOBILE_MONEY".equals(input.paymentMethod())&&(transaction.isBlank()||transaction.length()>120))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Enter the mobile-money transaction ID.");if("BANK_TRANSFER".equals(input.paymentMethod()))transaction="";if(requests.existsByUser_IdAndStatus(actor.getId(),AccountVerificationRequest.Status.PENDING))throw new ResponseStatusException(HttpStatus.CONFLICT,"A verification request is already awaiting review.");if("MOBILE_MONEY".equals(input.paymentMethod())&&requests.existsByTransactionIdAndStatusNot(transaction,AccountVerificationRequest.Status.REJECTED))throw new ResponseStatusException(HttpStatus.CONFLICT,"This transaction ID is already attached to a verification request.");requests.save(new AccountVerificationRequest(actor,AccountVerificationRequest.PaymentMethod.valueOf(input.paymentMethod()),transaction.isBlank()?null:transaction,term));return current(actor.getId());}

    @GetMapping("/admin/dashboard/verifications") @Transactional(readOnly=true)
    @PreAuthorize("hasRole('ADMIN')") public List<VerificationStatus> pending(){return requests.findAllByStatusOrderByRequestedAtAsc(AccountVerificationRequest.Status.PENDING).stream().map(this::dto).toList();}

    @PatchMapping("/admin/dashboard/verifications/{id}") @Transactional
    @PreAuthorize("hasRole('ADMIN')") public VerificationStatus review(@PathVariable Long id,@Valid @RequestBody VerificationReview review){if(!List.of("APPROVED","REJECTED").contains(review.status()))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Status must be APPROVED or REJECTED.");User admin=access.requireUser(null,true);AccountVerificationRequest row=requests.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Verification request not found."));if(row.getStatus()!=AccountVerificationRequest.Status.PENDING)throw new ResponseStatusException(HttpStatus.CONFLICT,"Verification request is no longer pending.");if("APPROVED".equals(review.status()))row.approve(admin,clean(review.note()));else row.reject(admin,clean(review.note()));return dto(requests.save(row));}

    @GetMapping("/users/{userId}/public-profile-verification") @Transactional(readOnly=true)
    public java.util.Map<String,Boolean> publicVerification(@PathVariable Long userId){users.findById(userId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"User not found."));return java.util.Map.of("verified",requests.findFirstByUser_IdAndStatusAndExpiresAtAfterOrderByRequestedAtDesc(userId,AccountVerificationRequest.Status.APPROVED,Instant.now()).isPresent());}

    private VerificationStatus current(Long userId){return requests.findFirstByUser_IdAndStatusOrderByRequestedAtDesc(userId,AccountVerificationRequest.Status.APPROVED).filter(row->row.getExpiresAt()!=null&&row.getExpiresAt().isAfter(Instant.now())).map(this::dto).orElseGet(()->requests.findFirstByUser_IdAndStatusOrderByRequestedAtDesc(userId,AccountVerificationRequest.Status.PENDING).map(this::dto).orElseGet(()->new VerificationStatus(null,userId,null,null,MONTHLY_FEE_UGX,"NONE",null,null,null,null,null,null,null)));}
    private VerificationStatus dto(AccountVerificationRequest row){return new VerificationStatus(row.getId(),row.getUser().getId(),row.getUser().getName(),row.getUser().getEmail(),row.getAmountUgx(),row.getStatus().name(),row.getPaymentMethod().name(),row.getSubscriptionTerm().name(),row.getTransactionId(),row.getRequestedAt(),row.getReviewedAt(),row.getExpiresAt(),row.getAdminNote());}
    private String clean(String note){if(note==null)return null;return org.jsoup.Jsoup.clean(note,org.jsoup.safety.Safelist.none()).trim();}
    public record VerificationInput(@NotBlank String paymentMethod,String subscriptionTerm,String transactionId){}
    public record VerificationReview(@NotBlank String status,String note){}
    public record VerificationStatus(Long id,Long userId,String userName,String email,long amountUgx,String status,String paymentMethod,String subscriptionTerm,String transactionId,Instant requestedAt,Instant reviewedAt,Instant expiresAt,String adminNote){}
}
