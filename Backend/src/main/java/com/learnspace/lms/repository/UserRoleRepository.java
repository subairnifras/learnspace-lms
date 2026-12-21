package com.learnspace.lms.repository;

import com.learnspace.lms.entity.UserRole;
import com.learnspace.lms.entity.UserRoleId;
import com.learnspace.lms.enums.RoleName;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface UserRoleRepository
        extends JpaRepository<UserRole, UserRoleId> {

    List<UserRole> findAllByUser_Id(Long userId);

    List<UserRole> findAllByRole_Id(Long roleId);

    boolean existsByUser_IdAndRole_Id(
            Long userId,
            Long roleId
    );

    boolean existsByUser_IdAndRole_Name(
            Long userId,
            RoleName roleName
    );
}