package com.kamonity.controller;

import com.kamonity.config.WriteAccess;
import com.kamonity.model.Room;
import com.kamonity.model.TenancyApplication;
import com.kamonity.model.Tenancy;
import com.kamonity.model.User;
import com.kamonity.repository.RoomRepository;
import com.kamonity.repository.TenancyApplicationRepository;
import com.kamonity.repository.TenancyRepository;
import com.kamonity.repository.UserRepository;
import com.kamonity.service.PaymentProvider;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.jsoup.Jsoup;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/renting")
public class RentingController {
    private final TenancyApplicationRepository applications;
    private final TenancyRepository tenancies;
    private final RoomRepository rooms;
    private final UserRepository users;
    private final WriteAccess writeAccess;
    private final PaymentProvider paymentProvider;

    public RentingController(TenancyApplicationRepository applications, TenancyRepository tenancies,
                             RoomRepository rooms, UserRepository users, WriteAccess writeAccess,
                             PaymentProvider paymentProvider) {
        this.applications = applications;
        this.tenancies = tenancies;
        this.rooms = rooms;
        this.users = users;
        this.writeAccess = writeAccess;
        this.paymentProvider = paymentProvider;
    }

    @GetMapping("/applications")
    public List<TenancyApplicationSummary> myApplications(
            @RequestParam Long userId,
            @RequestHeader(value = "Authorization", required = false) String auth) {
        User user = writeAccess.requireUser(userId, false);
        return applications.findByApplicantIdAndStatus(userId,
                TenancyApplication.ApplicationStatus.PENDING).stream()
                .map(this::toSummary)
                .toList();
    }

    @GetMapping("/applications/pending")
    @PreAuthorize("hasRole('ADMIN')")
    public List<TenancyApplicationSummary> pendingApplications() {
        return applications.findByStatusOrderByCreatedAtDesc(
                TenancyApplication.ApplicationStatus.PENDING).stream()
                .map(this::toSummary)
                .toList();
    }

    @PostMapping("/applications")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public ApplicationResponse createApplication(
            @Valid @RequestBody ApplicationInput input,
            @RequestHeader(value = "Authorization", required = false) String auth) {
        User user = writeAccess.requireUser(input.userId(), true);

        // Check if user already has an active tenancy in this room
        if (tenancies.findByRoomIdAndStatus(input.roomId(), Tenancy.TenancyStatus.ACTIVE).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Room already has an active tenant");
        }

        // Check if already applied
        if (applications.findByRoomAndStatus(
                rooms.findById(input.roomId()).orElseThrow(),
                TenancyApplication.ApplicationStatus.PENDING).size() > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Application already pending for this room");
        }

        Room room = rooms.findById(input.roomId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Room not found"));

        TenancyApplication app = new TenancyApplication(
                user, room, input.startDate(), input.occupants(),
                Jsoup.clean(input.note() != null ? input.note() : "", org.jsoup.safety.Safelist.none())
        );

        return toResponse(applications.save(app), user);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/applications/{id}/approve")
    @Transactional
    public TenancyApplicationSummary approveApplication(@PathVariable Long id, @RequestParam Long adminId) {
        writeAccess.requireUser(adminId, true);
        TenancyApplication app = applications.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found"));

        if (app.getStatus() != TenancyApplication.ApplicationStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Application not pending");
        }

        app.setStatus(TenancyApplication.ApplicationStatus.APPROVED);
        app.setDecidedBy(users.findById(adminId).orElseThrow());
        app.setDecidedAt(Instant.now());

        // Create tenancy
        Integer leaseMonths = 12; // Default lease duration in months
        LocalDate endDate = app.getStartDate().plusMonths(leaseMonths);

        Tenancy tenancy = new Tenancy(
                app.getRoom(), app.getApplicant(), app.getStartDate(),
                endDate, app.getRoom().getRentAmount(), app.getRoom().getDepositAmount()
        );

        // Calculate total rent amount for payment
        Double totalRent = tenancy.getMonthlyRent() * leaseMonths;

        // Start payment if needed (for deposit)
        if (totalRent != null && totalRent > 0) {
            paymentProvider.initiatePayment(
                    app.getApplicant().getId(),
                    totalRent,
                    "UGX",
                    "Security Deposit for Room " + app.getRoom().getRoomName()
            );
        }

        tenancies.save(tenancy);
        return toSummary(applications.save(app));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/applications/{id}/decline")
    @Transactional
    public TenancyApplicationSummary declineApplication(
            @PathVariable Long id, @RequestParam Long adminId, @RequestParam String reason) {
        writeAccess.requireUser(adminId, true);
        TenancyApplication app = applications.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found"));

        if (app.getStatus() != TenancyApplication.ApplicationStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Application not pending");
        }

        app.setStatus(TenancyApplication.ApplicationStatus.DECLINED);
        app.setDecidedBy(users.findById(adminId).orElseThrow());
        app.setDecidedAt(Instant.now());
        app.setReason(reason);

        return toSummary(applications.save(app));
    }

    @GetMapping("/rooms/{roomId}/applications")
    @PreAuthorize("hasRole('ADMIN')")
    public List<TenancyApplicationSummary> applicationsForRoom(@PathVariable Long roomId) {
        Room room = rooms.findById(roomId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Room not found"));
        return applications.findByRoomAndStatus(room,
                TenancyApplication.ApplicationStatus.PENDING).stream()
                .map(this::toSummary)
                .toList();
    }

    @GetMapping("/tenancies")
    @Transactional(readOnly = true)
    public List<TenancySummary> myTenancies(@RequestParam Long userId) {
        writeAccess.requireUser(userId, false);
        return tenancies.findByTenantIdAndStatus(userId,
                Tenancy.TenancyStatus.ACTIVE).stream()
                .map(this::toTenancySummary)
                .toList();
    }

    @GetMapping("/tenancies/active")
    @PreAuthorize("hasRole('ADMIN')")
    public List<TenancySummary> allActiveTenancies() {
        return tenancies.findByStatus(Tenancy.TenancyStatus.ACTIVE,
                org.springframework.data.domain.PageRequest.of(0, 100)).stream()
                .map(this::toTenancySummary)
                .toList();
    }

    private TenancyApplicationSummary toSummary(TenancyApplication app) {
        String roomName = app.getRoom() != null ? app.getRoom().getRoomName() : "Unknown";
        String landlord = "Unknown";
        if (app.getRoom() != null && app.getRoom().getBuilding() != null
                && app.getRoom().getBuilding().getOwner() != null) {
            landlord = app.getRoom().getBuilding().getOwner().getName();
        }

        return new TenancyApplicationSummary(
                app.getId(), app.getApplicant().getId(), app.getApplicant().getName(),
                app.getRoom().getId(), roomName, landlord,
                app.getStartDate(), app.getOccupants(), app.getNote(),
                app.getStatus().name(), app.getCreatedAt()
        );
    }

    private ApplicationResponse toResponse(TenancyApplication app, User user) {
        return new ApplicationResponse(
                app.getId(), app.getRoom().getId(),
                app.getStatus().name(), app.getCreatedAt(),
                "Application submitted. Awaiting approval."
        );
    }

    private TenancySummary toTenancySummary(Tenancy tenancy) {
        return new TenancySummary(
                tenancy.getId(), tenancy.getRoom().getId(),
                tenancy.getTenant().getId(), tenancy.getTenant().getName(),
                tenancy.getStartDate(), tenancy.getEndDate(),
                tenancy.getMonthlyRent(), tenancy.getSecurityDeposit(),
                tenancy.getStatus().name(), tenancy.getCreatedAt()
        );
    }

    public record ApplicationInput(
            @NotNull Long userId,
            @NotNull Long roomId,
            @NotNull LocalDate startDate,
            @NotNull @Min(1) Integer occupants,
            String note
    ) {}

    public record ApplicationResponse(
            Long id, Long roomId, String status, Instant createdAt, String message
    ) {}

    public record TenancyApplicationSummary(
            Long id, Long applicantId, String applicantName,
            Long roomId, String roomName, String landlord,
            LocalDate startDate, Integer occupants, String note,
            String status, Instant createdAt
    ) {}

    public record TenancySummary(
            Long id, Long roomId, Long tenantId, String tenantName,
            LocalDate startDate, LocalDate endDate,
            Double monthlyRent, Double securityDeposit,
            String status, Instant createdAt
    ) {}
}