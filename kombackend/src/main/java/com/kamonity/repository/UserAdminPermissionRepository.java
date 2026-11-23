package com.kamonity.repository;

import com.kamonity.model.UserAdminPermission;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface UserAdminPermissionRepository extends JpaRepository<UserAdminPermission,UserAdminPermission.Id> {
    List<UserAdminPermission> findAllByUser_IdOrderById_PermissionCode(Long userId);
}
