package com.ims.service;

import com.ims.dto.AuthDtos;
import com.ims.dto.PageResponse;
import com.ims.entity.Business;
import com.ims.entity.Role;
import com.ims.entity.RoleName;
import com.ims.entity.User;
import com.ims.exception.BadRequestException;
import com.ims.exception.ConflictException;
import com.ims.exception.ResourceNotFoundException;
import com.ims.mapper.EntityMapper;
import com.ims.repository.BusinessRepository;
import com.ims.repository.RoleRepository;
import com.ims.repository.UserRepository;
import com.ims.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final BusinessRepository businessRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditLogService auditLogService;
    private final EntityMapper mapper;
    private final SecurityUtils securityUtils;

    @Transactional(readOnly = true)
    public PageResponse<AuthDtos.UserResponse> getUsers(Long requestedBusinessId, String search, int page, int size) {
        Long scopedBusinessId = securityUtils.resolveOptionalBusinessId(requestedBusinessId);
        Page<User> result = userRepository.searchUsers(
                scopedBusinessId,
                search,
                PageRequest.of(page, size, Sort.by("createdAt").descending())
        );
        return mapper.toPageResponse(result, result.getContent().stream().map(mapper::toUserResponse).toList());
    }

    @Transactional(readOnly = true)
    public AuthDtos.UserResponse getUserById(Long id) {
        return mapper.toUserResponse(findScopedOrThrow(id));
    }

    @Transactional
    public AuthDtos.UserResponse createUser(AuthDtos.UserCreateRequest req) {
        boolean isSuperAdmin = securityUtils.isSuperAdmin();
        Set<Role> roles = resolveRoles(req.roles(), isSuperAdmin);
        boolean creatingSuperAdmin = roles.stream().anyMatch(r -> r.getName() == RoleName.ROLE_SUPER_ADMIN);

        Business targetBusiness = null;
        if (!creatingSuperAdmin) {
            Long businessId = securityUtils.requireBusinessId(req.businessId());
            targetBusiness = businessRepository.findById(businessId)
                    .orElseThrow(() -> new ResourceNotFoundException("Business not found with id: " + businessId));
        }

        String username = req.username().trim();
        String email = req.email().trim().toLowerCase();
        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw new ConflictException("Username '" + username + "' is already taken");
        }
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Email '" + email + "' is already registered");
        }

        User user = User.builder()
                .username(username)
                .fullName(req.fullName().trim())
                .email(email)
                .passwordHash(passwordEncoder.encode(req.password()))
                .active(req.active() == null || req.active())
                .business(targetBusiness)
                .roles(roles)
                .build();

        User saved = userRepository.save(user);
        auditLogService.record(
                targetBusiness != null ? targetBusiness.getId() : null,
                "CREATE_USER", "User", saved.getId(),
                "Created user '" + saved.getUsername() + "' with roles " + req.roles()
        );
        return mapper.toUserResponse(saved);
    }

    @Transactional
    public AuthDtos.UserResponse updateUser(Long id, AuthDtos.UserUpdateRequest req) {
        User user = findScopedOrThrow(id);
        boolean isSuperAdmin = securityUtils.isSuperAdmin();
        String email = req.email().trim().toLowerCase();

        userRepository.findByEmailIgnoreCase(email)
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new ConflictException("Email '" + email + "' is already registered");
                });

        String currentUsername = securityUtils.getCurrentUsername();
        if (currentUsername != null && currentUsername.equalsIgnoreCase(user.getUsername())
                && Boolean.FALSE.equals(req.active())) {
            throw new BadRequestException("You cannot deactivate your own account");
        }

        user.setFullName(req.fullName().trim());
        user.setEmail(email);
        if (req.newPassword() != null && !req.newPassword().isBlank()) {
            user.setPasswordHash(passwordEncoder.encode(req.newPassword()));
        }
        user.setRoles(resolveRoles(req.roles(), isSuperAdmin));
        if (req.active() != null) {
            user.setActive(req.active());
        }

        User saved = userRepository.save(user);
        auditLogService.record(
                saved.getBusiness() != null ? saved.getBusiness().getId() : null,
                "UPDATE_USER", "User", saved.getId(),
                "Updated user '" + saved.getUsername() + "'"
        );
        return mapper.toUserResponse(saved);
    }

    @Transactional
    public void resetPassword(Long id, AuthDtos.ResetPasswordRequest req) {
        User user = findScopedOrThrow(id);
        user.setPasswordHash(passwordEncoder.encode(req.newPassword()));
        userRepository.save(user);
        auditLogService.record(
                user.getBusiness() != null ? user.getBusiness().getId() : null,
                "RESET_PASSWORD", "User", user.getId(),
                "Password reset for user '" + user.getUsername() + "'"
        );
    }

    @Transactional
    public void deleteUser(Long id) {
        User user = findScopedOrThrow(id);
        String currentUsername = securityUtils.getCurrentUsername();
        if (currentUsername != null && currentUsername.equalsIgnoreCase(user.getUsername())) {
            throw new BadRequestException("You cannot delete your own account");
        }
        Long bizId = user.getBusiness() != null ? user.getBusiness().getId() : null;
        userRepository.delete(user);
        auditLogService.record(bizId, "DELETE_USER", "User", id, "Deleted user '" + user.getUsername() + "'");
    }

    private User findScopedOrThrow(Long id) {
        if (securityUtils.isSuperAdmin()) {
            return userRepository.findById(id)
                    .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
        }
        Long businessId = securityUtils.requireBusinessId(null);
        return userRepository.findByIdAndBusinessId(id, businessId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found in your business"));
    }

    private Set<Role> resolveRoles(Set<String> roleNames, boolean isSuperAdmin) {
        Set<Role> roles = new HashSet<>();
        for (String raw : roleNames) {
            String normalized = raw.trim().toUpperCase();
            if (!normalized.startsWith("ROLE_")) {
                normalized = "ROLE_" + normalized;
            }
            RoleName roleName;
            try {
                roleName = RoleName.valueOf(normalized);
            } catch (IllegalArgumentException ex) {
                throw new BadRequestException("Invalid role: " + raw);
            }
            if (!isSuperAdmin && roleName != RoleName.ROLE_BUSINESS_STAFF) {
                throw new AccessDeniedException("Business administrators can only assign BUSINESS_STAFF role.");
            }
            Role role = roleRepository.findByName(roleName)
                    .orElseThrow(() -> new ResourceNotFoundException("Role not found: " + roleName));
            roles.add(role);
        }
        return roles;
    }
}
