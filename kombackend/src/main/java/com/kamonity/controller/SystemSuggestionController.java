package com.kamonity.controller;

import com.kamonity.model.*;
import com.kamonity.config.WriteAccess;
import com.kamonity.repository.*;
import com.opencsv.CSVWriter;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.BucketConfiguration;
import io.github.bucket4j.distributed.proxy.ProxyManager;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.jsoup.Jsoup;
import org.jsoup.safety.Safelist;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.*;
import java.util.*;

@RestController
public class SystemSuggestionController {
 private static final List<String> OPEN=List.of("NEW","UNDER_REVIEW","PLANNED");
 private static final List<String> STATUSES=List.of("NEW","UNDER_REVIEW","PLANNED","DECLINED","DUPLICATE");
 private final UserRepository users; private final WriteAccess writeAccess; private final SystemSuggestionRepository suggestions; private final ModuleSuggestionAuditRepository audits; private final ObjectProvider<ProxyManager<String>> rateLimits; private final boolean jwtRequired;
 public SystemSuggestionController(UserRepository users,WriteAccess writeAccess,SystemSuggestionRepository suggestions,ModuleSuggestionAuditRepository audits,ObjectProvider<ProxyManager<String>> rateLimits,@Value("${SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_ISSUER_URI:}") String issuer){this.users=users;this.writeAccess=writeAccess;this.suggestions=suggestions;this.audits=audits;this.rateLimits=rateLimits;this.jwtRequired=!issuer.isBlank();}

 @PostMapping("/api/v1/module-suggestions") @ResponseStatus(HttpStatus.CREATED) @Transactional
 public SuggestionResponse create(@Valid @RequestBody CreateSuggestion req,Authentication auth){
  User user=writeAccess.requireUser(req.userId(),false);
  String name=clean(req.name()),description=clean(req.description());
  if(name.length()<3||name.length()>60||description.length()<20||description.length()>1000)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Name must be 3–60 characters and description 20–1,000 characters.");
  String hash=sha256((name+"\n"+description).toLowerCase(Locale.ROOT));
  if(suggestions.existsByUser_IdAndContentHashAndCreatedAtGreaterThanEqual(user.getId(),hash,Instant.now().minus(Duration.ofHours(24))))throw new ResponseStatusException(HttpStatus.CONFLICT,"You already sent this suggestion.");
  consumeDaily(user.getId());
  String normalized=name.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]","");
  List<SystemSuggestion> similar=suggestions.findOpenByNormalizedName(normalized,OPEN);
  SystemSuggestion saved=suggestions.save(new SystemSuggestion(user,name,normalized,description,hash));
  if(!similar.isEmpty())saved.review("DUPLICATE",null,null,similar.get(0));
  return new SuggestionResponse(saved.getId(),saved.getName(),saved.getDescription(),saved.getStatus(),saved.getCreatedAt());
 }

 @GetMapping("/api/v1/admin/module-suggestions")
 public Map<String,Object> list(@RequestParam(required=false)String status,@RequestParam(required=false)String q,@RequestParam(required=false)LocalDate from,@RequestParam(required=false)LocalDate to,@RequestParam(defaultValue="supporters")String sort,@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="20")int size){
  checkStatus(status); Instant fromAt=from==null?null:from.atStartOfDay(ZoneOffset.UTC).toInstant();Instant toAt=to==null?null:to.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().minusMillis(1);
  Page<SystemSuggestion> result=suggestions.search(status,fromAt,toAt,q==null||q.isBlank()?null:q.trim(),PageRequest.of(Math.max(0,page),Math.max(1,Math.min(100,size)),Sort.by("oldest".equals(sort)?Sort.Direction.ASC:Sort.Direction.DESC,"createdAt")));
  List<AdminRow> rows=result.getContent().stream().map(this::adminRow).toList(); if("supporters".equals(sort))rows=rows.stream().sorted(Comparator.comparingLong(AdminRow::supporterCount).reversed().thenComparing(AdminRow::createdAt,Comparator.reverseOrder())).toList();
  return Map.of("items",rows,"page",result.getNumber(),"size",result.getSize(),"totalItems",result.getTotalElements(),"totalPages",result.getTotalPages());
 }
 @GetMapping("/api/v1/admin/module-suggestions/{id}") @Transactional(readOnly=true) public AdminDetail detail(@PathVariable Long id){SystemSuggestion s=find(id);return new AdminDetail(adminRow(s),s.getUser().getName(),audits.findAllBySuggestion_IdOrderByCreatedAtAsc(id).stream().map(a->new AuditRow(a.getAdmin().getId(),a.getAdmin().getName(),a.getOldStatus(),a.getNewStatus(),a.getNote(),a.getCreatedAt())).toList());}
 @PatchMapping("/api/v1/admin/module-suggestions/{id}") @Transactional
 public AdminRow update(@PathVariable Long id,@Valid @RequestBody ReviewRequest req,Authentication auth){
  checkStatus(req.status()); if("DECLINED".equals(req.status())&&(req.adminNote()==null||clean(req.adminNote()).isBlank()))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Decline reason is required.");
  User admin=resolveAdmin(auth,req.adminUserId());SystemSuggestion s=find(id);String old=s.getStatus();SystemSuggestion primary=null;
  if("DUPLICATE".equals(req.status())){if(req.primarySuggestionId()==null||req.primarySuggestionId().equals(id))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Select a primary suggestion.");primary=find(req.primarySuggestionId());if(!primary.getNameNormalized().equals(s.getNameNormalized()))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Suggestions must have matching normalized names.");}
  String note=req.adminNote()==null?null:clean(req.adminNote());s.review(req.status(),note,admin,primary);audits.save(new ModuleSuggestionAudit(s,admin,old,req.status(),note));return adminRow(s);
 }
 @GetMapping("/api/v1/admin/module-suggestions/export")
 public void export(@RequestParam(required=false)String status,@RequestParam(required=false)String q,@RequestParam(required=false)LocalDate from,@RequestParam(required=false)LocalDate to,HttpServletResponse response)throws IOException{
  checkStatus(status);Instant fromAt=from==null?null:from.atStartOfDay(ZoneOffset.UTC).toInstant();Instant toAt=to==null?null:to.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().minusMillis(1);response.setContentType("text/csv");response.setHeader("Content-Disposition","attachment; filename=module-suggestions.csv");
  try(CSVWriter csv=new CSVWriter(response.getWriter())){csv.writeNext(new String[]{"id","name","description","supporters","status","createdAt","reviewer","adminNote"});int i=0;Page<SystemSuggestion> batch;do{batch=suggestions.search(status,fromAt,toAt,q==null||q.isBlank()?null:q.trim(),PageRequest.of(i++,100,Sort.by(Sort.Direction.DESC,"createdAt")));for(SystemSuggestion s:batch.getContent())csv.writeNext(new String[]{s.getId().toString(),s.getName(),s.getDescription(),Long.toString(suggestions.countSupporters(s.getNameNormalized())),s.getStatus(),s.getCreatedAt().toString(),s.getReviewedBy()==null?"":s.getReviewedBy().getName(),s.getAdminNote()==null?"":s.getAdminNote()});}while(batch.hasNext());}
 }
 private void consumeDaily(Long id){try{var config=BucketConfiguration.builder().addLimit(Bandwidth.builder().capacity(3).refillIntervally(3,Duration.ofDays(1)).build()).build();if(!rateLimits.getObject().builder().build("kommunity:module-suggestion:daily:"+id,()->config).tryConsume(1))throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,"You have reached today's limit of 3 suggestions. Please try again tomorrow.");}catch(ResponseStatusException e){throw e;}catch(Exception e){if(jwtRequired)throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"We couldn't send your suggestion. Please try again.");}}
 private User resolveUser(Authentication auth,Long demoId){if(auth instanceof JwtAuthenticationToken jwt){String claim=jwt.getToken().getClaimAsString("user_id");if(claim!=null)try{return users.findById(Long.parseLong(claim)).orElseThrow(()->unauth());}catch(NumberFormatException ignored){}String sub=jwt.getToken().getSubject();return users.findByEmail(sub).or(()->users.findByName(sub)).orElseThrow(()->unauth());}if(jwtRequired||auth!=null&&auth.isAuthenticated()&&!(auth.getPrincipal() instanceof String)||demoId==null)throw unauth();return users.findById(demoId).orElseThrow(()->unauth());}
 private User resolveAdmin(Authentication auth,Long demoAdminId){if(auth instanceof JwtAuthenticationToken jwt){if(!auth.getAuthorities().stream().anyMatch(a->a.getAuthority().equals("ROLE_ADMIN")))throw new ResponseStatusException(HttpStatus.FORBIDDEN);String claim=jwt.getToken().getClaimAsString("user_id");if(claim!=null)try{return users.findById(Long.parseLong(claim)).orElseThrow(()->new ResponseStatusException(HttpStatus.FORBIDDEN));}catch(NumberFormatException ignored){}return users.findByEmail(jwt.getToken().getSubject()).orElseThrow(()->new ResponseStatusException(HttpStatus.FORBIDDEN));}if(jwtRequired||demoAdminId==null)throw new ResponseStatusException(HttpStatus.FORBIDDEN);return users.findById(demoAdminId).orElseThrow(()->new ResponseStatusException(HttpStatus.FORBIDDEN));}
 private ResponseStatusException unauth(){return new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Please sign in to suggest a module.");}
 private void checkStatus(String status){if(status!=null&&!STATUSES.contains(status))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid status");}
 private String clean(String s){return Jsoup.clean(s,Safelist.none()).trim().replaceAll("\\s+"," ");}
 private String sha256(String value){try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));}catch(Exception e){throw new IllegalStateException(e);}}
 private SystemSuggestion find(Long id){return suggestions.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Suggestion not found"));}
 private AdminRow adminRow(SystemSuggestion s){return new AdminRow(s.getId(),s.getName(),s.getNameNormalized(),s.getDescription(),s.getStatus(),s.getPrimarySuggestion()==null?null:s.getPrimarySuggestion().getId(),s.getAdminNote(),s.getReviewedBy()==null?null:s.getReviewedBy().getName(),s.getCreatedAt(),s.getReviewedAt(),s.getUpdatedAt(),suggestions.countSupporters(s.getNameNormalized()));}
 public record CreateSuggestion(Long userId,@NotBlank @Size(min=3,max=60)String name,@NotBlank @Size(min=20,max=1000)String description){}
 public record SuggestionResponse(Long id,String name,String description,String status,Instant createdAt){}
 public record ReviewRequest(Long adminUserId,@NotBlank String status,@Size(max=500)String adminNote,Long primarySuggestionId){}
 public record AdminRow(Long id,String name,String nameNormalized,String description,String status,Long primarySuggestionId,String adminNote,String reviewer,Instant createdAt,Instant reviewedAt,Instant updatedAt,long supporterCount){}
 public record AuditRow(Long adminId,String admin,String oldStatus,String newStatus,String note,Instant createdAt){}
 public record AdminDetail(AdminRow suggestion,String suggester,List<AuditRow> audit){}
}
