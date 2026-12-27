package com.ims.config;

import com.ims.entity.Role;
import com.ims.entity.RoleName;
import com.ims.entity.User;
import com.ims.repository.RoleRepository;
import com.ims.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Component
@Profile("prod")
@RequiredArgsConstructor
public class ProductionAdminBootstrap implements CommandLineRunner {

    private static final Logger log =
            LoggerFactory.getLogger(ProductionAdminBootstrap.class);

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.bootstrap-admin.enabled:false}")
    private boolean bootstrapEnabled;

    @Value("${app.bootstrap-admin.username:}")
    private String username;

    @Value("${app.bootstrap-admin.full-name:}")
    private String fullName;

    @Value("${app.bootstrap-admin.email:}")
    private String email;

    @Value("${app.bootstrap-admin.password:}")
    private String password;

    @Override
    @Transactional
    public void run(String... args) {

        if (!bootstrapEnabled) {
            log.info("Production admin bootstrap is disabled.");
            return;
        }

        // Never create another platform administrator.
        if (userRepository.existsByRoleName(RoleName.ROLE_SUPER_ADMIN)) {
            log.info("Production super-admin already exists. Bootstrap skipped.");
            return;
        }

        validateCredentials();

        Role superAdminRole = roleRepository
                .findByName(RoleName.ROLE_SUPER_ADMIN)
                .orElseThrow(() -> new IllegalStateException(
                        "ROLE_SUPER_ADMIN not found. Check Flyway migrations."
                ));

        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw new IllegalStateException(
                    "Bootstrap username already exists but is not a super-admin."
            );
        }

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new IllegalStateException(
                    "Bootstrap email already exists. Use another email."
            );
        }

        User admin = User.builder()
                .username(username.trim())
                .fullName(fullName.trim())
                .email(email.trim())
                .passwordHash(passwordEncoder.encode(password))
                .active(true)
                .business(null)
                .roles(Set.of(superAdminRole))
                .build();

        userRepository.save(admin);

        log.info("Initial production super-admin created successfully.");
    }

    private void validateCredentials() {

        if (username == null || username.isBlank()
                || fullName == null || fullName.isBlank()
                || email == null || email.isBlank()
                || password == null || password.isBlank()) {

            throw new IllegalStateException(
                    "Production bootstrap credentials are incomplete."
            );
        }

        if (username.trim().length() > 50
                || fullName.trim().length() > 120
                || email.trim().length() > 120) {
            throw new IllegalStateException(
                    "Production bootstrap credentials exceed database limits."
            );
        }

        if (password.length() < 12) {
            throw new IllegalStateException(
                    "Production administrator password must be at least 12 characters."
            );
        }
    }
}
