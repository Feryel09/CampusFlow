package com.campusflow.user.repository;

import com.campusflow.user.entity.Role;
import com.campusflow.user.entity.RoleName;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface RoleRepository extends JpaRepository<Role, Long> {

    Optional<Role> findByName(RoleName name);

    boolean existsByName(RoleName name);

    /** Vrai si au moins un rôle utilise cette permission (empêche de la supprimer). */
    @Query("select count(r) > 0 from Role r join r.permissions p where p.id = :permissionId")
    boolean existsByPermissionId(@Param("permissionId") Long permissionId);
}
