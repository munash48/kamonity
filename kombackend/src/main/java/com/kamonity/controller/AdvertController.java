package com.kamonity.controller;

import com.kamonity.model.Advert;
import com.kamonity.config.WriteAccess;
import com.kamonity.model.User;
import com.kamonity.repository.AdvertRepository;
import com.kamonity.repository.MediaAssetRepository;
import com.kamonity.repository.UserRepository;
import com.kamonity.service.PaymentProvider;
import com.kamonity.service.PaymentProvider.PaymentResult;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.jsoup.Jsoup;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.ByteArrayInputStream;
import java.net.URI;
import java.util.Locale;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDateTime;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/adverts")
public class AdvertController {
    private final AdvertRepository adverts;
    private final WriteAccess writeAccess;
    private final UserRepository users;
    private final MediaAssetRepository mediaAssets;
    private final PaymentProvider paymentProvider;
    private final com.kamonity.repository.AdvertClickRepository advertClicks;
    private final com.kamonity.repository.AdPaymentLedgerRepository paymentLedger;
    @org.springframework.beans.factory.annotation.Value("${media.storage-dir:./uploads}") private String storage;
    @org.springframework.beans.factory.annotation.Value("${adverts.max-image-bytes:5242880}") private long maxImageBytes;
    @org.springframework.beans.factory.annotation.Value("${adverts.price-per-day-ugx:1000}") private long pricePerDayUgx;

    public AdvertController(AdvertRepository adverts, UserRepository users,
                            MediaAssetRepository mediaAssets, PaymentProvider paymentProvider, WriteAccess writeAccess, com.kamonity.repository.AdvertClickRepository advertClicks, com.kamonity.repository.AdPaymentLedgerRepository paymentLedger) {
        this.adverts = adverts;
        this.writeAccess = writeAccess;
        this.users = users;
        this.mediaAssets = mediaAssets;
        this.paymentProvider = paymentProvider;
        this.advertClicks = advertClicks;
        this.paymentLedger = paymentLedger;
    }

    @GetMapping("/pricing")
    public Map<String,Long> pricing(){return Map.of("pricePerDayUgx",pricePerDayUgx);}

    @GetMapping("/mine")
    public List<AdvertSummary> mine(@RequestParam Long userId,@RequestHeader(value="Authorization",required=false)String authorization) {
        User owner=writeAccess.requireUser(userId,false);
        return adverts.findByOwnerIdAndActiveTrueOrderByCreatedAtDesc(owner.getId()).stream().map(this::toSummary).toList();
    }

    @GetMapping("/mine/{id}")
    public AdvertSummary mineOne(@PathVariable Long id,@RequestParam Long userId){return toSummary(adverts.findByIdAndOwnerIdAndActiveTrue(id,userId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Advertisement not found")));}

    @GetMapping("/active")
    public List<AdvertSummary> activeAdverts(@RequestParam(required=false)String viewer) {
        java.time.LocalDateTime now=java.time.LocalDateTime.now();
        List<Advert> shuffled=adverts.findRunningRandom(now,org.springframework.data.domain.PageRequest.of(0,100));
        long randomSeed=java.util.concurrent.ThreadLocalRandom.current().nextLong()^(viewer==null?0L:viewer.hashCode());
        java.util.Collections.shuffle(shuffled,new java.util.Random(randomSeed));
        return shuffled.stream().limit(5).map(this::toSummary).toList();
    }

    @PostMapping("/{id}/click")
    @Transactional
    public Map<String,Object> click(@PathVariable Long id,@RequestHeader(value="X-Viewer-Key",required=false)String viewerKey){
        Advert advert=adverts.findRunningById(id,java.time.LocalDateTime.now()).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Advert is not currently running."));
        String key=viewerKey==null||viewerKey.isBlank()?UUID.randomUUID().toString():viewerKey;
        String visitorHash=sha256(key);
        advertClicks.save(new com.kamonity.model.AdvertClick(advert,visitorHash));
        return Map.of("recorded",true,"clicks",advertClicks.countForAdvert(id));
    }

    private String sha256(String value){try{return java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(value.getBytes(java.nio.charset.StandardCharsets.UTF_8)));}catch(Exception e){throw new IllegalStateException(e);}}

    @GetMapping("/pending")
    @org.springframework.security.access.prepost.PreAuthorize("hasRole('ADMIN')")
    public List<Advert> pendingAdverts(@RequestParam(required = false) Long userId) {
        // In a real app, this would be admin-only
        // For now, allow filtering by user
        if (userId != null) {
            return adverts.findByOwnerIdOrderByCreatedAtDesc(userId).stream()
                .filter(a -> a.getStatus() == Advert.Status.PENDING)
                .toList();
        }
        return adverts.findAll().stream()
            .filter(a -> a.getStatus() == Advert.Status.PENDING)
            .toList();
    }

    @PostMapping("/{id}/approve")
    @org.springframework.security.access.prepost.PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public Advert approve(@PathVariable Long id, @RequestParam Long adminId) {
        Advert advert = adverts.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Advert not found"));
        if (advert.getStatus() != Advert.Status.PENDING) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Advert not pending");
        }
        // In a real app, check admin role
        advert.approve();
        return adverts.save(advert);
    }

    @PostMapping("/{id}/reject")
    @org.springframework.security.access.prepost.PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public Advert reject(@PathVariable Long id, @RequestParam Long adminId, @RequestParam String reason) {
        Advert advert = adverts.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Advert not found"));
        if (advert.getStatus() != Advert.Status.PENDING) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Advert not pending");
        }
        // In a real app, check admin role
        advert.setStatus(Advert.Status.REJECTED);
        advert.setRejectedReason(reason);
        // Refund if payment was made
        if (advert.getTransactionId() != null) {
            paymentProvider.refund(advert.getTransactionId());
        }
        return adverts.save(advert);
    }

    @PostMapping(value="/mine", consumes=org.springframework.http.MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public AdvertSummary createForUser(@RequestParam Long userId,@RequestParam String title,@RequestParam String description,
            @RequestParam String linkUrl,@RequestParam int durationDays,@RequestParam String transactionDetails,@RequestParam MultipartFile file) {
        User user=writeAccess.requireUser(userId,true);
        validateAdFields(title,description,linkUrl,file,true);
        validateDurationAndPayment(durationDays,transactionDetails);
        String key=saveAdvertImage(file);
            Advert advert=new Advert(user,key,Advert.MediaType.IMAGE,title.trim(),description.trim(),null,linkUrl.trim());
            advert.setAdContent(title.trim(),description.trim(),key,linkUrl.trim(),Advert.MediaType.IMAGE,userId);
            advert.setPricing(durationDays,pricePerDayUgx,Jsoup.clean(transactionDetails.trim(),org.jsoup.safety.Safelist.none()));
            return toSummary(adverts.save(advert));
    }

    @PutMapping(value="/mine/{id}", consumes=org.springframework.http.MediaType.MULTIPART_FORM_DATA_VALUE)
    @Transactional
    public AdvertSummary updateForUser(@PathVariable Long id,@RequestParam Long userId,@RequestParam String title,@RequestParam String description,@RequestParam String linkUrl,@RequestParam int durationDays,@RequestParam String transactionDetails,@RequestParam(required=false) MultipartFile file) {
        writeAccess.requireUser(userId,true);
        Advert old=adverts.findByIdAndOwnerIdAndActiveTrue(id,userId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Advertisement not found"));
        if(old.getStatus()==Advert.Status.APPROVED){if(file==null||file.isEmpty())throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Editing an approved advertisement requires a new image and approval version.");}
        else if(old.getStatus()!=Advert.Status.PENDING&&old.getStatus()!=Advert.Status.REJECTED)throw new ResponseStatusException(HttpStatus.CONFLICT,"This advertisement cannot be edited.");
        boolean newVersion=old.getStatus()==Advert.Status.APPROVED;
        validateAdFields(title,description,linkUrl,file,newVersion);
        validateDurationAndPayment(durationDays,transactionDetails);
        Advert target=old;
        if(old.getStatus()==Advert.Status.APPROVED){target=new Advert(old.getOwner(),old.getMediaKey(),old.getMediaType(),title.trim(),description.trim(),null,linkUrl.trim());target.setSupersedes(old);}
        String mediaKey=file!=null&&!file.isEmpty()?saveAdvertImage(file):old.getMediaKey();
        target.setAdContent(title.trim(),description.trim(),mediaKey,linkUrl.trim(),Advert.MediaType.IMAGE,userId);
        target.setPricing(durationDays,pricePerDayUgx,Jsoup.clean(transactionDetails.trim(),org.jsoup.safety.Safelist.none()));
        target.setStatus(Advert.Status.PENDING);
        return toSummary(adverts.save(target));
    }

    @DeleteMapping("/mine/{id}")
    @Transactional
    public org.springframework.http.ResponseEntity<Void> deletePending(@PathVariable Long id,@RequestParam Long userId){
        writeAccess.requireUser(userId,true);
        Advert ad=adverts.findByIdAndOwnerIdAndActiveTrue(id,userId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Advertisement not found"));
        if(ad.getStatus()!=Advert.Status.PENDING&&ad.getStatus()!=Advert.Status.REJECTED)throw new ResponseStatusException(HttpStatus.CONFLICT,"Only pending or rejected advertisements can be deleted by their creator.");
        ad.softDelete();return org.springframework.http.ResponseEntity.noContent().build();
    }

    private void validateDurationAndPayment(int durationDays,String transactionDetails){if(durationDays<1||durationDays>365)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Choose a duration from 1 day to 1 year.");if(transactionDetails==null||transactionDetails.trim().isEmpty()||transactionDetails.trim().length()>1000)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Transaction ID/details are required (up to 1,000 characters).");}
    private void validateAdFields(String title,String description,String linkUrl,MultipartFile file,boolean imageRequired){
        if(title==null||title.trim().isEmpty()||title.trim().length()>100)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Title is required and must be at most 100 characters.");
        if(description==null||description.trim().isEmpty()||description.trim().length()>500)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Description is required and must be at most 500 characters.");
        try{URI uri=URI.create(linkUrl==null?"":linkUrl.trim());if(!uri.isAbsolute()||!("http".equalsIgnoreCase(uri.getScheme())||"https".equalsIgnoreCase(uri.getScheme()))||uri.getHost()==null)throw new Exception();}catch(Exception e){throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Enter a valid HTTP or HTTPS destination URL.");}
        if(file==null||file.isEmpty()){if(imageRequired)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Advertisement image is required and must be within the configured size limit.");return;}
        if(file.getSize()>maxImageBytes)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Advertisement image exceeds the configured size limit.");
        String mime=file.getContentType()==null?"":file.getContentType().toLowerCase(Locale.ROOT);if(!List.of("image/jpeg","image/png","image/webp").contains(mime))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Upload a JPG, JPEG, PNG, or WEBP image.");
        try{BufferedImage decoded=ImageIO.read(new ByteArrayInputStream(file.getBytes()));if(decoded==null||decoded.getWidth()<1||decoded.getHeight()<1)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Image file is invalid.");}catch(IOException e){throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Image file is invalid.");}
    }
    private String saveAdvertImage(MultipartFile file){try{String mime=file.getContentType().toLowerCase(Locale.ROOT);String ext=switch(mime){case "image/jpeg"->"jpg";case "image/png"->"png";case "image/webp"->"webp";default->throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Unsupported image type.");};Path dir=Path.of(storage).toAbsolutePath().normalize();java.nio.file.Files.createDirectories(dir);String key="advert-"+UUID.randomUUID()+"."+ext;java.nio.file.Files.copy(file.getInputStream(),dir.resolve(key));return key;}catch(IOException e){throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,"Could not store advertisement image.");}}

    @Transactional
    @PostMapping("/create")
    public AdvertSummary create(
            @RequestParam Long userId,
            @RequestParam String line1,
            @RequestParam String line2,
            @RequestParam String line3,
            @RequestParam String linkUrl,
            @RequestParam(required = false) Long mediaAssetId,
            @RequestHeader("X-Transaction-Id") String transactionId
    ) {
        User user = users.findById(userId).orElseThrow(() ->
            new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        // Validate text fields
        if (line1 != null && line1.length() > 60) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Line 1 too long");
        if (line2 != null && line2.length() > 60) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Line 2 too long");
        if (line3 != null && line3.length() > 60) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Line 3 too long");

        // Validate URL
        if (linkUrl != null && !linkUrl.startsWith("https://")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Link must be HTTPS");
        }

        // Clean text content
        line1 = Jsoup.clean(line1 != null ? line1 : "", org.jsoup.safety.Safelist.none()).trim();
        line2 = Jsoup.clean(line2 != null ? line2 : "", org.jsoup.safety.Safelist.none()).trim();
        line3 = Jsoup.clean(line3 != null ? line3 : "", org.jsoup.safety.Safelist.none()).trim();
        linkUrl = Jsoup.clean(linkUrl != null ? linkUrl : "", org.jsoup.safety.Safelist.none()).trim();

        String mediaKey = null;
        Advert.MediaType mediaType = null;

        if (mediaAssetId != null) {
            var mediaAsset = mediaAssets.findById(mediaAssetId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Media not found"));
            if (!mediaAsset.getOwner().getId().equals(userId) || !"READY".equals(mediaAsset.getStatus())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Media must be owned by user and READY");
            }
            mediaKey = mediaAsset.getStorageKey();
            String mime = mediaAsset.getMediaType().toLowerCase();
            if (mime.contains("video") || mime.contains("gif")) {
                mediaType = Advert.MediaType.VIDEO;
            } else {
                mediaType = Advert.MediaType.IMAGE;
            }
        }

        Advert advert = new Advert(user, mediaKey, mediaType, line1, line2, line3, linkUrl);
        advert.setTransactionId(transactionId);
        // Generate unique transaction ID if not provided
        if (advert.getTransactionId() == null) {
            advert.setTransactionId(UUID.randomUUID().toString());
        }

        return toSummary(adverts.save(advert));
    }

    @PostMapping("/start-payment")
    public Map<String, Object> startPayment(@RequestParam Long userId, @RequestParam Double amount) {
        User user = users.findById(userId).orElseThrow(() ->
            new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        PaymentResult result = paymentProvider.initiatePayment(
            user.getId(),
            amount,
            "USD",
            "Community Advert"
        );

        return Map.of(
            "paymentUrl", result.paymentUrl(),
            "transactionId", result.transactionId(),
            "amount", amount,
            "currency", "USD"
        );
    }

    @PostMapping("/verify-payment")
    public Map<String, Boolean> verifyPayment(@RequestParam String transactionId) {
        boolean verified = paymentProvider.verifyPayment(transactionId);
        return Map.of("verified", verified);
    }

    private PaymentUsage ownerPaymentUsage(Advert advert){
        var verified=paymentLedger.findAllByAdvertId(advert.getId()).stream().findFirst().orElse(null);
        if(verified==null)return new PaymentUsage(false,advert.getDurationDays()==null?0:advert.getDurationDays(),0,0,0,0,advert.getPaymentCurrency());
        java.time.Instant now=java.time.Instant.now();long totalDays=java.time.Duration.between(verified.getCampaignStartAt(),verified.getCampaignEndAt()).toDays();long elapsed=now.isBefore(verified.getCampaignStartAt())?0:now.isAfter(verified.getCampaignEndAt())?totalDays:java.time.Duration.between(verified.getCampaignStartAt(),now).toDays()+1;elapsed=Math.max(0,Math.min(totalDays,elapsed));long remaining=Math.max(0,totalDays-elapsed);java.math.BigDecimal used=verified.getPaidAmount().multiply(java.math.BigDecimal.valueOf(elapsed)).divide(java.math.BigDecimal.valueOf(totalDays),4,java.math.RoundingMode.DOWN);if(elapsed>=totalDays)used=verified.getPaidAmount();java.math.BigDecimal unused=verified.getPaidAmount().subtract(used).max(java.math.BigDecimal.ZERO);return new PaymentUsage(true,totalDays,remaining,verified.getPaidAmount().doubleValue(),used.doubleValue(),unused.doubleValue(),verified.getCurrency());
    }

    private AdvertSummary toSummary(Advert a) {
        return new AdvertSummary(
            a.getId(),
            a.getOwnerName(),
            a.getMediaKey(),
            a.getMediaType(),
            a.getLine1(),
            a.getLine2(),
            a.getLine3(),
            a.getLinkUrl(),
            a.getStatus(),
            a.getTransactionId(),
            a.getAmount(),
            a.getCurrency(),
            a.getCreatedAt().toString(),
            a.getApprovedAt() != null ? a.getApprovedAt().toString() : null,
            a.getTitle(),a.getDescription(),a.getRejectionReason(),a.getRejectedAt()==null?null:a.getRejectedAt().toString(),a.isActive(),a.getLastModifiedBy(),a.getLastModifiedDate()==null?null:a.getLastModifiedDate().toString(),a.getSupersedes()==null?null:a.getSupersedes().getId(),a.getApprovalVersion(),a.getDurationDays(),a.getPricePerDayUgx(),a.getTotalAmountUgx(),a.getTransactionDetails(),a.getPaymentCurrency(),advertClicks.countForAdvert(a.getId()),a.getExpiresAt()==null?null:a.getExpiresAt().toString(),ownerPaymentUsage(a)
        );
    }

    public record PaymentUsage(boolean paymentVerified,long totalPaidDays,long remainingDays,double totalAmountPaid,double amountUsed,double amountNotUsed,String currency){}

    public record AdvertSummary(
            Long id,
            String ownerName,
            String mediaKey,
            Advert.MediaType mediaType,
            String line1,
            String line2,
            String line3,
            String linkUrl,
            Advert.Status status,
            String transactionId,
            Double amount,
            String currency,
            String createdAt,
            String approvedAt,
            String title,String description,String rejectionReason,String rejectedAt,boolean active,Long lastModifiedBy,String lastModifiedDate,Long supersedesId,int approvalVersion,Integer durationDays,Long pricePerDayUgx,Long totalAmountUgx,String transactionDetails,String paymentCurrency,long clickCount,String expiresAt,PaymentUsage paymentUsage
    ) {}
}