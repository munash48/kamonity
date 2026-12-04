package com.kamonity.model;

import jakarta.persistence.*;

@Entity
@Table(name = "users")
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String name;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false, precision = 12, scale = 1)
    private java.math.BigDecimal points = java.math.BigDecimal.ZERO;
    @Column(name="password_hash", length=100) private String passwordHash;
    @Column(nullable=false,length=20) private String role="USER";
    @Column(nullable=false,length=30) private String status="ACTIVE";
    @Column(length=40,unique=true) private String phone;
    @Column(name="must_change_password",nullable=false) private boolean mustChangePassword=false;
    @Column(name="profile_complete",nullable=false) private boolean profileComplete=true;
    @Column(name="failed_attempts",nullable=false) private int failedAttempts=0;
    @Column(name="locked_until") private java.time.Instant lockedUntil;
    @Column(name="avatar_url",length=500) private String avatarUrl;

    @Column(name = "created_at", nullable = false, updatable = false)
    private java.time.Instant createdAt = java.time.Instant.now();
    @Column(name = "updated_at", nullable = false)
    private java.time.Instant updatedAt = java.time.Instant.now();

    public User() {}

    public User(String name, String email) {
        this.name = name;
        this.email = email;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPasswordHash(){return passwordHash;} public void setPasswordHash(String v){passwordHash=v;}
    public String getRole(){return role;} public void setRole(String v){role=v;}
    public String getStatus(){return status;} public void setStatus(String v){status=v;}
    public String getPhone(){return phone;} public void setPhone(String v){phone=v;}
    public boolean isMustChangePassword(){return mustChangePassword;} public void setMustChangePassword(boolean v){mustChangePassword=v;}
    public boolean isProfileComplete(){return profileComplete;} public void setProfileComplete(boolean v){profileComplete=v;}
    public int getFailedAttempts(){return failedAttempts;} public void setFailedAttempts(int v){failedAttempts=v;}
    public java.time.Instant getLockedUntil(){return lockedUntil;} public void setLockedUntil(java.time.Instant v){lockedUntil=v;}
    public String getAvatarUrl(){return avatarUrl;} public void setAvatarUrl(String value){avatarUrl=value;}
    public double getPoints() { return points.doubleValue(); }
    public void setPoints(double points) { this.points = java.math.BigDecimal.valueOf(points); }
    public void addPoints(double amount) { this.points = points.add(java.math.BigDecimal.valueOf(amount)); }
    public void awardPoint() { addPoints(1); }
    @PreUpdate public void updateTimestamp() { this.updatedAt = java.time.Instant.now(); }
    public java.time.Instant getCreatedAt() { return createdAt; }
    public java.time.Instant getUpdatedAt() { return updatedAt; }
}