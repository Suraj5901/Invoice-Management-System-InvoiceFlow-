package com.ims.security;

import com.ims.entity.RoleName;
import com.ims.entity.User;
import com.ims.exception.BadRequestException;
import com.ims.exception.ResourceNotFoundException;
import com.ims.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SecurityUtils {

    private final UserRepository userRepository;

    public String getCurrentUsername() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            return null;
        }
        return auth.getName();
    }

    public User getCurrentUserOrThrow() {
        String username = getCurrentUsername();
        if (username == null) {
            throw new ResourceNotFoundException("No authenticated user in security context");
        }
        return userRepository.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found"));
    }

    public boolean hasRole(User user, RoleName roleName) {
        return user.getRoles().stream().anyMatch(r -> r.getName() == roleName);
    }

    public boolean isSuperAdmin() {
        return hasRole(getCurrentUserOrThrow(), RoleName.ROLE_SUPER_ADMIN);
    }

    public boolean isBusinessAdmin() {
        return hasRole(getCurrentUserOrThrow(), RoleName.ROLE_BUSINESS_ADMIN);
    }

    public boolean isBusinessStaff() {
        return hasRole(getCurrentUserOrThrow(), RoleName.ROLE_BUSINESS_STAFF);
    }

    /**
     * Resolves the strictly authorized tenant businessId.
     * - Non-SUPER_ADMIN users are ALWAYS locked to their own businessId; attempting to
     *   pass a different businessId throws AccessDeniedException (anti-IDOR).
     * - SUPER_ADMIN must pass an explicit requestedBusinessId when operating on tenant-owned data.
     */
    public Long requireBusinessId(Long requestedBusinessId) {
        User user = getCurrentUserOrThrow();
        if (hasRole(user, RoleName.ROLE_SUPER_ADMIN)) {
            if (requestedBusinessId == null) {
                throw new BadRequestException("Please select a business for this administrative operation.");
            }
            return requestedBusinessId;
        }
        if (user.getBusiness() == null) {
            throw new AccessDeniedException("User is not assigned to any business.");
        }
        Long ownBusinessId = user.getBusiness().getId();
        if (requestedBusinessId != null && !ownBusinessId.equals(requestedBusinessId)) {
            throw new AccessDeniedException("Cross-business access is strictly prohibited.");
        }
        return ownBusinessId;
    }

    /**
     * Returns null for SUPER_ADMIN when no filter is supplied (system-wide view),
     * or strictly enforces own businessId for BUSINESS_ADMIN / BUSINESS_STAFF.
     */
    public Long resolveOptionalBusinessId(Long requestedBusinessId) {
        User user = getCurrentUserOrThrow();
        if (hasRole(user, RoleName.ROLE_SUPER_ADMIN)) {
            return requestedBusinessId;
        }
        if (user.getBusiness() == null) {
            throw new AccessDeniedException("User is not assigned to any business.");
        }
        Long ownBusinessId = user.getBusiness().getId();
        if (requestedBusinessId != null && !ownBusinessId.equals(requestedBusinessId)) {
            throw new AccessDeniedException("Cross-business access is strictly prohibited.");
        }
        return ownBusinessId;
    }
}
