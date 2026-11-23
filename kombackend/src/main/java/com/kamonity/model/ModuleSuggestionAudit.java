package com.kamonity.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name="module_suggestion_audit", indexes=@Index(name="idx_module_suggestion_audit_suggestion_created",columnList="suggestion_id,created_at"))
public class ModuleSuggestionAudit {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="suggestion_id",nullable=false) private SystemSuggestion suggestion;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="admin_user_id",nullable=false) private User admin;
    @Column(name="old_status",nullable=false,length=20) private String oldStatus;
    @Column(name="new_status",nullable=false,length=20) private String newStatus;
    @Column(length=500) private String note;
    @Column(name="created_at",nullable=false,updatable=false) private Instant createdAt=Instant.now();
    protected ModuleSuggestionAudit(){}
    public ModuleSuggestionAudit(SystemSuggestion suggestion,User admin,String oldStatus,String newStatus,String note){this.suggestion=suggestion;this.admin=admin;this.oldStatus=oldStatus;this.newStatus=newStatus;this.note=note;}
    public Long getId(){return id;}
    public SystemSuggestion getSuggestion(){return suggestion;}
    public User getAdmin(){return admin;}
    public String getOldStatus(){return oldStatus;}
    public String getNewStatus(){return newStatus;}
    public String getNote(){return note;}
    public Instant getCreatedAt(){return createdAt;}
}
