package com.kamonity.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name="user_admin_permissions")
public class UserAdminPermission {
    @EmbeddedId private Id id;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @MapsId("userId") @JoinColumn(name="user_id") private User user;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="granted_by_user_id", nullable=false) private User grantedBy;
    @Column(name="granted_at", nullable=false, updatable=false) private Instant grantedAt=Instant.now();
    protected UserAdminPermission(){}
    public UserAdminPermission(User user,String permissionCode,User grantedBy){this.user=user;this.grantedBy=grantedBy;this.id=new Id(user.getId(),permissionCode);}
    public String getPermissionCode(){return id.getPermissionCode();}
    @Embeddable public static class Id implements java.io.Serializable {
        @Column(name="user_id") private Long userId;
        @Column(name="permission_code",length=50) private String permissionCode;
        protected Id(){}
        public Id(Long userId,String permissionCode){this.userId=userId;this.permissionCode=permissionCode;}
        public Long getUserId(){return userId;} public String getPermissionCode(){return permissionCode;}
        @Override public boolean equals(Object other){return other instanceof Id x&&java.util.Objects.equals(userId,x.userId)&&java.util.Objects.equals(permissionCode,x.permissionCode);}
        @Override public int hashCode(){return java.util.Objects.hash(userId,permissionCode);}
    }
}
