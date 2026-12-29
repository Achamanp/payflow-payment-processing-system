package com.payflow.repository;

import com.payflow.entity.*;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface BankPermissionRepository extends JpaRepository<BankPermission, String> {}
