package com.ims.service;

import com.ims.dto.AuthDtos;
import com.ims.dto.PageResponse;
import com.ims.entity.Role;
import com.ims.entity.RoleName;
import com.ims.entity.User;
import com.ims.exception.BadRequestException;
import com.ims.exception.ConflictException;
import com.ims.exception.ResourceNotFoundException;
import com.ims.mapper.EntityMapper;
import com.ims.repository.RoleRepository;
import com.ims.repository.UserRepository;
import com.ims.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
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
    private final PasswordEncoder passwordEncoder;
    private final EntityMapper mapper;
    private final SecurityUtils securityUtils;

    @Transactional(readOnly = true)
    public PageResponse<AuthDtos.UserResponse> getUsers(String search, int page, int size) {
        Page<User> result = userRepository.searchUsers(
                search,
                PageRequest.of(page, size, Sort.by("createdAt").descending())
        );
        return mapper.toPageResponse(result, result.getContent().stream().map(mapper::toUserResponse).toList());
    }

    @Transactional(readOnly = true)
    public AuthDtos.UserResponse getUserById(Long id) {
        return mapper.toUserResponse(findOrThrow(id));
    }

    @Transactional
    public AuthDtos.UserResponse createUser(AuthDtos.UserCreateRequest req) {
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
                .roles(resolveRoles(req.roles()))
                .build();

        return mapper.toUserResponse(userRepository.save(user));
    }

    @Transactional
    public AuthDtos.UserResponse updateUser(Long id, AuthDtos.UserUpdateRequest req) {
        User user = findOrThrow(id);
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
        user.setRoles(resolveRoles(req.roles()));
        if (req.active() != null) {
            user.setActive(req.active());
        }

        return mapper.toUserResponse(userRepository.save(user));
    }

    @Transactional
    public void deleteUser(Long id) {
        User user = findOrThrow(id);
        String currentUsername = securityUtils.getCurrentUsername();
        if (currentUsername != null && currentUsername.equalsIgnoreCase(user.getUsername())) {
            throw new BadRequestException("You cannot delete your own account");
        }
        userRepository.delete(user);
    }

    private User findOrThrow(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
    }

    private Set<Role> resolveRoles(Set<String> roleNames) {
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
            Role role = roleRepository.findByName(roleName)
                    .orElseThrow(() -> new ResourceNotFoundException("Role not found: " + roleName));
            roles.add(role);
        }
        return roles;
    }
}
