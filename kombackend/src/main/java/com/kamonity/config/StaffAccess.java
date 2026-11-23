package com.kamonity.config;

import com.kamonity.model.User;
import com.kamonity.repository.UserAdminPermissionRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component("staffAccess")
public class StaffAccess {
    private final UserAdminPermissionRepository permissions;
    public StaffAccess(UserAdminPermissionRepository permissions){this.permissions=permissions;}
    public boolean has(String permission){
        Authentication auth=SecurityContextHolder.getContext().getAuthentication();
        if(auth==null||!auth.isAuthenticated())return false;
        if(auth.getAuthorities().stream().anyMatch(a->a.getAuthority().equals("ROLE_ADMIN")))return true;
        Object principal=auth.getPrincipal();
        if(!(principal instanceof User user)||!"STAFF".equals(user.getRole()))return false;
        return permissions.findAllByUser_IdOrderById_PermissionCode(user.getId()).stream().anyMatch(p->permission.equals(p.getPermissionCode()));
    }
}
