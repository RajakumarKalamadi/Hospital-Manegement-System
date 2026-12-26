package com.medicare.service;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.medicare.entity.PasswordResetCode;
import com.medicare.repository.PasswordResetCodeRepository;
import com.medicare.repository.UserRepository;

@Service
public class PasswordResetService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private final UserRepository userRepository;
    private final PasswordResetCodeRepository codeRepository;
    private final PasswordEncoder passwordEncoder;
    private final JavaMailSender mailSender;
    private final String from;

    public PasswordResetService(UserRepository userRepository, PasswordResetCodeRepository codeRepository,
            PasswordEncoder passwordEncoder, JavaMailSender mailSender,
            @Value("${medicare.mail.from:}") String from) {
        this.userRepository = userRepository;
        this.codeRepository = codeRepository;
        this.passwordEncoder = passwordEncoder;
        this.mailSender = mailSender;
        this.from = from;
    }

    @Transactional
    public void requestCode(String email) {
        var user = userRepository.findByEmailIgnoreCase(email.trim().toLowerCase(Locale.ROOT)).orElse(null);
        if (user == null || !user.isActive()) return;
        if (from == null || from.isBlank()) throw new IllegalStateException("Password reset email is not configured");
        LocalDateTime now = LocalDateTime.now();
        var existing = codeRepository.findByUserId(user.getId()).orElse(null);
        if (existing != null && existing.getRequestedAt().isAfter(now.minusMinutes(1))) {
            throw new IllegalArgumentException("Please wait one minute before requesting another code");
        }
        int number = RANDOM.nextInt(1_000_000);
        String otp = "%06d".formatted(number);
        PasswordResetCode reset = existing == null ? new PasswordResetCode() : existing;
        reset.setUser(user);
        reset.setCodeHash(passwordEncoder.encode(otp));
        reset.setRequestedAt(now);
        reset.setExpiresAt(now.plusMinutes(10));
        reset.setAttempts(0);
        codeRepository.save(reset);

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(user.getEmail());
        message.setSubject("MediCare password reset code");
        message.setText("Your MediCare password reset code is " + otp + ". It expires in 10 minutes. If you did not request this, ignore this email.");
        mailSender.send(message);
    }

    @Transactional
    public boolean confirm(String email, String otp, String newPassword) {
        var user = userRepository.findByEmailIgnoreCase(email.trim().toLowerCase(Locale.ROOT)).orElse(null);
        if (user == null || !user.isActive()) return false;
        var reset = codeRepository.findByUserId(user.getId()).orElse(null);
        if (reset == null) return false;
        if (reset.getExpiresAt().isBefore(LocalDateTime.now()) || reset.getAttempts() >= 5) {
            codeRepository.delete(reset);
            return false;
        }
        if (!passwordEncoder.matches(otp, reset.getCodeHash())) {
            reset.setAttempts(reset.getAttempts() + 1);
            codeRepository.save(reset);
            return false;
        }
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        codeRepository.delete(reset);
        return true;
    }
}
