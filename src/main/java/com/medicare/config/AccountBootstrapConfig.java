package com.medicare.config;

import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import com.medicare.entity.Role;
import com.medicare.entity.User;
import com.medicare.repository.RoleRepository;
import com.medicare.repository.UserRepository;

@Configuration
public class AccountBootstrapConfig {

    @Bean
    CommandLineRunner bootstrapRolesAndOptionalAdmin(RoleRepository roleRepository,
            UserRepository userRepository, PasswordEncoder passwordEncoder,
            @Value("${medicare.bootstrap.admin.email:}") String adminEmail,
            @Value("${medicare.bootstrap.admin.password:}") String adminPassword,
            @Value("${medicare.bootstrap.admin.name:MediCare Administrator}") String adminName) {
        return args -> {
            for (String roleName : new String[] { "ADMIN", "DOCTOR", "PATIENT" }) {
                if (roleRepository.findByNameIgnoreCase(roleName).isEmpty()) {
                    roleRepository.save(new Role(roleName));
                }
            }
            if (adminEmail == null || adminEmail.isBlank()) return;
            if (adminPassword == null || adminPassword.length() < 12 || adminPassword.length() > 72) {
                throw new IllegalStateException("Bootstrap admin password must be 12 to 72 characters");
            }
            String normalizedEmail = adminEmail.trim().toLowerCase(Locale.ROOT);
            var existingUser = userRepository.findByEmailIgnoreCase(normalizedEmail);
            if (existingUser.isPresent()) {
                if (!"ADMIN".equalsIgnoreCase(existingUser.get().getRole().getName())) {
                    throw new IllegalStateException("Bootstrap admin email is already assigned to a non-admin account");
                }
                return;
            }
            Role adminRole = roleRepository.findByNameIgnoreCase("ADMIN").orElseThrow();
            User admin = new User();
            admin.setFullName(adminName.trim());
            admin.setEmail(normalizedEmail);
            admin.setPassword(passwordEncoder.encode(adminPassword));
            admin.setRole(adminRole);
            userRepository.save(admin);
        };
    }
}
