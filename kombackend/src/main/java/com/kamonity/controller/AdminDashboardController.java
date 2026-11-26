package com.kamonity.controller;

import com.kamonity.model.*;
import com.kamonity.repository.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/v1/admin/dashboard")
public class AdminDashboardController {
    private static final Set<String> REPORT_DECISIONS=Set.of("DISMISSED","ACTIONED");
    private static final Set<String> STAFF_PERMISSIONS=Set.of("REVIEW_REPORTS","REVIEW_ADVERTS","REVIEW_SUGGESTIONS","MANAGE_USERS");
    private final UserRepository users;
    private final AdvertRepository adverts;
    private final PostRepository posts;
    private final PostReportRepository reports;
    private final SystemSuggestionRepository suggestions;
    private final UserAdminPermissionRepository permissions;
    private final AdPaymentLedgerRepository paymentLedger;

    public AdminDashboardController(UserRepository users,AdvertRepository adverts,PostRepository posts,PostReportRepository reports,SystemSuggestionRepository suggestions,UserAdminPermissionRepository permissions,AdPaymentLedgerRepository paymentLedger){this.users=users;this.adverts=adverts;this.posts=posts;this.reports=reports;this.suggestions=suggestions;this.permissions=permissions;this.paymentLedger=paymentLedger;}

    @GetMapping("/summary")
    public Summary summary(){currentAdmin();java.util.Map<String,Long> suggestionCounts=suggestions.countGroupedByStatus().stream().collect(java.util.stream.Collectors.toMap(row->String.valueOf(row[0]),row->((Number)row[1]).longValue()));return new Summary(adverts.countByStatusAndActiveTrue(Advert.Status.APPROVED),adverts.countByStatusAndActiveTrue(Advert.Status.PENDING),adverts.countByStatusAndActiveTrue(Advert.Status.REJECTED),suggestionCounts.getOrDefault("APPROVED",suggestionCounts.getOrDefault("PLANNED",0L)),suggestionCounts.getOrDefault("NEW",0L)+suggestionCounts.getOrDefault("UNDER_REVIEW",0L),suggestionCounts.getOrDefault("REJECTED",suggestionCounts.getOrDefault("DECLINED",0L)),reports.countByReviewStatus("OPEN"),posts.count(),users.count(),users.countByRole("STAFF"));}

    @GetMapping("/insights")
    public Insights insights(){currentAdmin();java.util.Map<String,java.math.BigDecimal> earned=new java.util.TreeMap<>(),paid=new java.util.TreeMap<>();java.time.Instant now=java.time.Instant.now();for(AdPaymentLedger payment:paymentLedger.findAllWithAdvert()){earned.merge(payment.getCurrency(),payment.earnedAt(now),java.math.BigDecimal::add);paid.merge(payment.getCurrency(),payment.getPaidAmount(),java.math.BigDecimal::add);}List<MoneyTotal> earnings=earned.entrySet().stream().map(entry->new MoneyTotal(entry.getKey(),entry.getValue().doubleValue(),paid.getOrDefault(entry.getKey(),java.math.BigDecimal.ZERO).doubleValue())).toList();List<LeaderboardRow> leaderboard=users.findAll().stream().sorted(java.util.Comparator.comparingDouble(User::getPoints).reversed().thenComparing(User::getName,String.CASE_INSENSITIVE_ORDER)).limit(10).map(user->new LeaderboardRow(user.getId(),user.getName(),user.getPoints())).toList();List<TrendingRow> trending=posts.findTop10ByStatusInOrderByPointsDescVoteCountDescCreatedAtDesc(List.of("ACTIVE","REINSTATED")).stream().map(post->new TrendingRow(post.getId(),post.getAuthorName(),post.getContent(),post.getPoints(),post.getVotes(),post.getReportCount(),post.getCreatedAt())).toList();return new Insights(earnings,leaderboard,trending);}

    @GetMapping("/ad-payments")
    @Transactional(readOnly=true)
    public List<AdPaymentRow> adPayments(){currentAdmin();java.time.Instant now=java.time.Instant.now();return paymentLedger.findAllWithAdvert().stream().map(entry->new AdPaymentRow(entry.getId(),entry.getAdvert().getId(),entry.getAdvert().getTitle(),entry.getCurrency(),entry.getPaidAmount().doubleValue(),entry.earnedAt(now).doubleValue(),entry.getCampaignStartAt(),entry.getCampaignEndAt(),entry.getVerifiedAt(),entry.getTransactionId())).toList();}

    @GetMapping("/reports")
    @Transactional(readOnly=true)
    public List<ReportRow> reports(@RequestParam(defaultValue="OPEN")String status,@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="50")int size){
        requirePermission("REVIEW_REPORTS");if(!Set.of("OPEN","DISMISSED","ACTIONED").contains(status))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid report status.");
        return reports.findAllByReviewStatusOrderByCreatedAtDesc(status,PageRequest.of(Math.max(0,page),Math.max(1,Math.min(size,100)))).map(r->new ReportRow(r.getId(),r.getPost().getId(),r.getPost().getAuthorName(),r.getPost().getContent(),r.getPost().getStatus(),r.getPost().getReportCount(),r.getReasonCode(),r.getDetails(),r.getCreatedAt(),r.getReviewStatus())).getContent();
    }

    @PatchMapping("/reports/{id}")
    @Transactional
    public ReportRow reviewReport(@PathVariable Long id,@Valid @RequestBody ReportDecision decision){
        if(!REPORT_DECISIONS.contains(decision.status()))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Decision must be DISMISSED or ACTIONED.");
        User admin=requirePermission("REVIEW_REPORTS");PostReport report=reports.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Report not found."));report.review(decision.status(),admin);
        if("ACTIONED".equals(decision.status()))report.getPost().setStatus("ADMIN_HIDDEN");
        PostReport saved=reports.save(report);Post post=saved.getPost();return new ReportRow(saved.getId(),post.getId(),post.getAuthorName(),post.getContent(),post.getStatus(),post.getReportCount(),saved.getReasonCode(),saved.getDetails(),saved.getCreatedAt(),saved.getReviewStatus());
    }

    @GetMapping("/adverts")
    public List<AdvertRow> pendingAdverts(@RequestParam(defaultValue="PENDING")String status){requirePermission("REVIEW_ADVERTS");Advert.Status parsed;try{parsed=Advert.Status.valueOf(status);}catch(IllegalArgumentException e){throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid advert status.");}return adverts.findByStatusAndActiveTrueOrderByCreatedAtDesc(parsed).stream().map(a->new AdvertRow(a.getId(),a.getOwnerName(),a.getTitle(),a.getDescription(),a.getLinkUrl(),a.getCreatedAt(),a.getTotalAmountUgx())).toList();}

    @PatchMapping("/adverts/{id}")
    @Transactional
    public AdvertRow reviewAdvert(@PathVariable Long id,@Valid @RequestBody AdvertDecision decision){requirePermission("REVIEW_ADVERTS");Advert advert=adverts.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Advert not found."));if(advert.getStatus()!=Advert.Status.PENDING)throw new ResponseStatusException(HttpStatus.CONFLICT,"Advert is not pending.");if("APPROVED".equals(decision.status()))advert.approve();else if("REJECTED".equals(decision.status())){advert.setStatus(Advert.Status.REJECTED);advert.setRejectedReason(decision.reason()==null?"Rejected by admin":decision.reason());}else throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Decision must be APPROVED or REJECTED.");Advert saved=adverts.save(advert);return new AdvertRow(saved.getId(),saved.getOwnerName(),saved.getTitle(),saved.getDescription(),saved.getLinkUrl(),saved.getCreatedAt(),saved.getTotalAmountUgx());}

    @GetMapping("/users")
    public List<UserRow> users(){currentAdmin();return users.findAll().stream().sorted(java.util.Comparator.comparing(User::getName,String.CASE_INSENSITIVE_ORDER)).map(u->new UserRow(u.getId(),u.getName(),u.getEmail(),u.getRole(),u.getStatus(),permissions.findAllByUser_IdOrderById_PermissionCode(u.getId()).stream().map(UserAdminPermission::getPermissionCode).toList())).toList();}

    @PatchMapping("/users/{id}/staff")
    @Transactional
    public UserRow assignStaff(@PathVariable Long id,@Valid @RequestBody StaffAssignment request){
        User admin=currentAdmin();User user=users.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"User not found."));
        if(user.getRole().equals("ADMIN"))throw new ResponseStatusException(HttpStatus.CONFLICT,"Admin role cannot be changed here.");
        user.setRole(request.enabled()?"STAFF":"USER");users.save(user);permissions.deleteAll(permissions.findAllByUser_IdOrderById_PermissionCode(id));
        if(request.enabled())for(String permission:request.permissions()){if(!STAFF_PERMISSIONS.contains(permission))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Unknown staff permission: "+permission);permissions.save(new UserAdminPermission(user,permission,admin));}
        return new UserRow(user.getId(),user.getName(),user.getEmail(),user.getRole(),user.getStatus(),permissions.findAllByUser_IdOrderById_PermissionCode(id).stream().map(UserAdminPermission::getPermissionCode).toList());
    }

    private User requirePermission(String permission){Authentication authentication=org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();User actor=currentAdmin();if(actor.getRole().equals("ADMIN"))return actor;if(actor.getRole().equals("STAFF")&&authentication.getAuthorities().stream().anyMatch(a->a.getAuthority().equals("ROLE_STAFF"))&&permissions.findAllByUser_IdOrderById_PermissionCode(actor.getId()).stream().anyMatch(p->permission.equals(p.getPermissionCode())))return actor;throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Missing staff permission: "+permission);}

    private User currentAdmin(){Authentication authentication=org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();if(authentication==null||!authentication.getAuthorities().stream().anyMatch(a->a.getAuthority().equals("ROLE_ADMIN")||a.getAuthority().equals("ROLE_STAFF")))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"ADMIN or authorized STAFF role required.");Object principal=authentication.getPrincipal();if(principal instanceof User u)return users.findById(u.getId()).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED));if(authentication instanceof JwtAuthenticationToken jwt){String id=jwt.getToken().getClaimAsString("user_id");if(id!=null)try{return users.findById(Long.parseLong(id)).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED));}catch(NumberFormatException ignored){}return users.findByEmail(jwt.getToken().getSubject()).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED));}throw new ResponseStatusException(HttpStatus.FORBIDDEN,"ADMIN identity required.");}

    public record Summary(long approvedAdverts,long pendingAdverts,long rejectedAdverts,long approvedSuggestions,long pendingSuggestions,long rejectedSuggestions,long openReports,long totalPosts,long totalUsers,long staffUsers){}
    public record MoneyTotal(String currency,double earnedAmount,double verifiedPaidAmount){}
    public record AdPaymentRow(Long id,Long advertId,String advertTitle,String currency,double paidAmount,double earnedAmount,java.time.Instant campaignStartAt,java.time.Instant campaignEndAt,java.time.Instant verifiedAt,String transactionId){}
    public record LeaderboardRow(Long userId,String name,double points){}
    public record TrendingRow(Long id,String author,String content,int points,int votes,int reportCount,java.time.LocalDateTime createdAt){}
    public record Insights(List<MoneyTotal> verifiedAdEarnings,List<LeaderboardRow> leaderboard,List<TrendingRow> trendingPosts){}
    public record ReportRow(Long id,Long postId,String author,String content,String postStatus,int reportCount,String reason,String details,java.time.Instant createdAt,String status){}
    public record ReportDecision(@NotBlank String status){}
    public record AdvertDecision(@NotBlank String status,String reason){}
    public record AdvertRow(Long id,String owner,String title,String description,String linkUrl,java.time.LocalDateTime createdAt,Long totalAmountUgx){}
    public record StaffAssignment(boolean enabled,List<String> permissions){}
    public record UserRow(Long id,String name,String email,String role,String status,List<String> permissions){}
}
