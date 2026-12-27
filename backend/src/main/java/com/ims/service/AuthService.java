package com.ims.service;

import com.ims.dto.AuthDtos;
import com.ims.entity.User;
import com.ims.exception.BadRequestException;
import com.ims.mapper.EntityMapper;
import com.ims.repository.UserRepository;
import com.ims.security.JwtService;
import com.ims.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final SecurityUtils securityUtils;
    private final PasswordEncoder passwordEncoder;
    private final EntityMapper mapper;

    @Transactional(readOnly = true)
    public AuthDtos.AuthResponse login(AuthDtos.LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.username().trim(), request.password())
        );

        UserDetails userDetails = (UserDetails) authentication.getPrincipal();
        User user = userRepository.findByUsernameIgnoreCase(userDetails.getUsername())
                .orElseThrow(() -> new BadRequestException("User account not found"));

        Long businessId = user.getBusiness() != null ? user.getBusiness().getId() : null;
        String token = jwtService.generateToken(userDetails, businessId);

        return new AuthDtos.AuthResponse(
                token,
                "Bearer",
                jwtService.getExpirationMs(),
                mapper.toUserResponse(user)
        );
    }

    @Transactional(readOnly = true)
    public AuthDtos.UserResponse getCurrentUser() {
        return mapper.toUserResponse(securityUtils.getCurrentUserOrThrow());
    }

    @Transactional
    public void changePassword(AuthDtos.ChangePasswordRequest request) {
        User user = securityUtils.getCurrentUserOrThrow();
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BadRequestException("Current password is incorrect");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
    }
}
