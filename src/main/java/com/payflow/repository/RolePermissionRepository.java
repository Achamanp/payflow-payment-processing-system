package com.payflow.repository;

import com.payflow.entity.*;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface RolePermissionRepository extends JpaRepository<RolePermission, PermissionKey> {
  @Query("select x.actionName from RolePermission x where x.roleName=?1")
  List<String> permissions(String roleName);
}
