package com.medicare.service;

import java.util.Locale;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import com.medicare.repository.UserRepository;

@Service
public class MedicareUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public MedicareUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        var account = userRepository.findByEmailIgnoreCase(email.trim().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new UsernameNotFoundException("Invalid email or password"));

        return User.withUsername(account.getEmail())
                .password(account.getPassword())
                .authorities("ROLE_" + account.getRole().getName().toUpperCase(Locale.ROOT))
                .disabled(!account.isActive())
                .build();
    }
}
