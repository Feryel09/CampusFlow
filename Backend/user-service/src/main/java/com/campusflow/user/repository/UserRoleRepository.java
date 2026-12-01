package com.campusflow.user.repository;

import com.campusflow.user.entity.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface UserRoleRepository extends JpaRepository<UserRole, Long> {

    /** Vrai si au moins un utilisateur possède ce rôle (empêche de le supprimer). */
    boolean existsByRoleId(Long roleId);
}
