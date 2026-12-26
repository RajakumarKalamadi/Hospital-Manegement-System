
package com.medicare.service;

import com.medicare.entity.Role;
import com.medicare.repository.RoleRepository;
import com.medicare.exception.DuplicateResourceException;
import com.medicare.exception.ResourceNotFoundException;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;

@Service
public class RoleService {

    private final RoleRepository roleRepository;

    private static final Set<String> ALLOWED_ROLES =
            Set.of("ADMIN", "DOCTOR", "PATIENT");

    public RoleService(RoleRepository roleRepository) {
        this.roleRepository = roleRepository;
    }

    public Role createRole(Role role) {

        String roleName = role.getName().trim().toUpperCase();

        if (!ALLOWED_ROLES.contains(roleName)) {
            throw new IllegalArgumentException(
                    "Invalid role. Allowed roles: ADMIN, DOCTOR, PATIENT"
            );
        }

        if (roleRepository.existsByNameIgnoreCase(roleName)) {
            throw new DuplicateResourceException(
                    "Role already exists: " + roleName
            );
        }

        role.setName(roleName);

        return roleRepository.save(role);
    }

    public List<Role> getAllRoles() {
        return roleRepository.findAll();
    }

    public Role getRoleById(Long id) {

        return roleRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Role not found with ID: " + id
                        )
                );
    }
}
