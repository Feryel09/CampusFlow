package com.campusflow.user.service;

import com.campusflow.user.dto.RoleRequest;
import com.campusflow.user.dto.RoleResponse;
import com.campusflow.user.dto.RoleUpdateRequest;
import com.campusflow.user.entity.Permission;
import com.campusflow.user.entity.Role;
import com.campusflow.user.exception.ConflictException;
import com.campusflow.user.exception.ResourceNotFoundException;
import com.campusflow.user.mapper.UserMapper;
import com.campusflow.user.repository.PermissionRepository;
import com.campusflow.user.repository.RoleRepository;
import com.campusflow.user.repository.UserRoleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@Transactional
public class RoleService {

    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final UserRoleRepository userRoleRepository;

    public RoleService(RoleRepository roleRepository, PermissionRepository permissionRepository,
                       UserRoleRepository userRoleRepository) {
        this.roleRepository = roleRepository;
        this.permissionRepository = permissionRepository;
        this.userRoleRepository = userRoleRepository;
    }

    @Transactional(readOnly = true)
    public List<RoleResponse> findAll() {
        return roleRepository.findAll().stream().map(UserMapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public RoleResponse findById(Long id) {
        return UserMapper.toResponse(getRole(id));
    }

    public RoleResponse create(RoleRequest request) {
        if (roleRepository.existsByName(request.name())) {
            throw new ConflictException("Role " + request.name() + " already exists");
        }
        Role role = new Role(request.name(), request.description());
        role.getPermissions().addAll(resolvePermissions(request.permissions()));
        return UserMapper.toResponse(roleRepository.save(role));
    }

    public RoleResponse update(Long id, RoleUpdateRequest request) {
        Role role = getRole(id);
        role.setDescription(request.description());
        if (request.permissions() != null) {
            role.getPermissions().clear();
            role.getPermissions().addAll(resolvePermissions(request.permissions()));
        }
        return UserMapper.toResponse(roleRepository.saveAndFlush(role));
    }

    public void delete(Long id) {
        Role role = getRole(id);
        if (userRoleRepository.existsByRoleId(id)) {
            throw new ConflictException("Role " + role.getName() + " is assigned to users and cannot be deleted");
        }
        roleRepository.delete(role);
    }

    private Set<Permission> resolvePermissions(Set<String> names) {
        Set<Permission> result = new HashSet<>();
        if (names == null) {
            return result;
        }
        for (String name : names) {
            result.add(permissionRepository.findByName(name)
                    .orElseThrow(() -> new ResourceNotFoundException("Permission " + name + " not found")));
        }
        return result;
    }

    private Role getRole(Long id) {
        return roleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Role", id));
    }
}
