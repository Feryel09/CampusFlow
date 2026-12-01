package com.campusflow.user.service;

import com.campusflow.user.dto.PermissionRequest;
import com.campusflow.user.dto.PermissionResponse;
import com.campusflow.user.entity.Permission;
import com.campusflow.user.exception.ConflictException;
import com.campusflow.user.exception.ResourceNotFoundException;
import com.campusflow.user.mapper.UserMapper;
import com.campusflow.user.repository.PermissionRepository;
import com.campusflow.user.repository.RoleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class PermissionService {

    private final PermissionRepository permissionRepository;
    private final RoleRepository roleRepository;

    public PermissionService(PermissionRepository permissionRepository, RoleRepository roleRepository) {
        this.permissionRepository = permissionRepository;
        this.roleRepository = roleRepository;
    }

    @Transactional(readOnly = true)
    public List<PermissionResponse> findAll() {
        return permissionRepository.findAll().stream().map(UserMapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public PermissionResponse findById(Long id) {
        return UserMapper.toResponse(getPermission(id));
    }

    public PermissionResponse create(PermissionRequest request) {
        if (permissionRepository.existsByName(request.name())) {
            throw new ConflictException("Permission " + request.name() + " already exists");
        }
        return UserMapper.toResponse(permissionRepository.save(new Permission(request.name(), request.description())));
    }

    public PermissionResponse update(Long id, PermissionRequest request) {
        Permission permission = getPermission(id);
        if (permissionRepository.existsByNameAndIdNot(request.name(), id)) {
            throw new ConflictException("Permission " + request.name() + " already exists");
        }
        permission.setName(request.name());
        permission.setDescription(request.description());
        return UserMapper.toResponse(permissionRepository.saveAndFlush(permission));
    }

    public void delete(Long id) {
        Permission permission = getPermission(id);
        if (roleRepository.existsByPermissionId(id)) {
            throw new ConflictException("Permission " + permission.getName() + " is used by a role and cannot be deleted");
        }
        permissionRepository.delete(permission);
    }

    private Permission getPermission(Long id) {
        return permissionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Permission", id));
    }
}
