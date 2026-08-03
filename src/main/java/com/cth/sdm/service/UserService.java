package com.cth.sdm.service;

import com.cth.sdm.model.AppConfigEntity;
import com.cth.sdm.model.AuditLogEntity;
import com.cth.sdm.model.User;
import com.cth.sdm.repository.AppConfigRepository;
import com.cth.sdm.repository.AuditLogRepository;
import com.cth.sdm.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final AppConfigRepository appConfigRepository;
    private final AuditLogRepository auditLogRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository,
                       AppConfigRepository appConfigRepository,
                       AuditLogRepository auditLogRepository,
                       PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.appConfigRepository = appConfigRepository;
        this.auditLogRepository = auditLogRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // --- Configuration Access ---
    public String getConfigValue(String key, String defaultValue) {
        return appConfigRepository.findById(key)
                .map(AppConfigEntity::getConfigValue)
                .orElse(defaultValue);
    }

    @Transactional
    public void setConfigValue(String key, String value) {
        AppConfigEntity entity = appConfigRepository.findById(key)
                .orElse(new AppConfigEntity(key, value, "Configured parameter"));
        entity.setConfigValue(value);
        appConfigRepository.save(entity);
        logAction("SYSTEM", "UPDATE_CONFIG", "Set " + key + " = " + value);
    }

    // --- Audit Logging ---
    @Transactional
    public void logAction(String username, String actionType, String details) {
        AuditLogEntity log = new AuditLogEntity();
        log.setUsername(username);
        log.setActionType(actionType);
        log.setDetails(details);
        log.setTimestamp(LocalDateTime.now());
        auditLogRepository.save(log);
    }

    public List<AuditLogEntity> getAuditLogs() {
        return auditLogRepository.findAllByOrderByTimestampDesc();
    }

    // --- User Maintenance ---
    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    public Optional<User> findByUsername(String username) {
        return userRepository.findByUsername(username);
    }

    @Transactional
    public User registerUser(String username, String password, String role) {
        if (userRepository.findByUsername(username).isPresent()) {
            throw new IllegalArgumentException("Username already exists");
        }
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(password));
        user.setRole(role);
        user.setEnabled(true);
        user.setLocked(false);
        user.setFailedLoginAttempts(0);
        user.setPasswordUpdatedAt(LocalDateTime.now());
        User saved = userRepository.save(user);
        logAction(username, "CREATE_ACCOUNT", "Account created with role " + role);
        return saved;
    }

    @Transactional
    public void incrementFailedAttempts(String username) {
        userRepository.findByUsername(username).ifPresent(user -> {
            int newAttempts = user.getFailedLoginAttempts() + 1;
            user.setFailedLoginAttempts(newAttempts);
            if (newAttempts >= 3) { // Lock after 3 attempts
                user.setLocked(true);
                logAction(username, "ACCOUNT_LOCK", "Account locked due to consecutive login failures.");
            } else {
                logAction(username, "FAILED_LOGIN", "Failed login attempt: " + newAttempts);
            }
            userRepository.save(user);
        });
    }

    @Transactional
    public void resetFailedAttempts(String username) {
        userRepository.findByUsername(username).ifPresent(user -> {
            user.setFailedLoginAttempts(0);
            userRepository.save(user);
        });
    }

    @Transactional
    public void lockUser(String username) {
        userRepository.findByUsername(username).ifPresent(user -> {
            user.setLocked(true);
            userRepository.save(user);
            logAction("ADMIN", "USER_LOCK", "Locked user: " + username);
        });
    }

    @Transactional
    public void unlockUser(String username) {
        userRepository.findByUsername(username).ifPresent(user -> {
            user.setLocked(false);
            user.setFailedLoginAttempts(0);
            userRepository.save(user);
            logAction("ADMIN", "USER_UNLOCK", "Unlocked user: " + username);
        });
    }

    @Transactional
    public void resetPassword(String username, String newPassword) {
        userRepository.findByUsername(username).ifPresent(user -> {
            user.setPassword(passwordEncoder.encode(newPassword));
            user.setPasswordUpdatedAt(LocalDateTime.now());
            user.setLocked(false);
            user.setFailedLoginAttempts(0);
            userRepository.save(user);
            logAction("ADMIN", "PASSWORD_RESET", "Password reset successfully for user: " + username);
        });
    }

    @Transactional
    public void updatePassword(String username, String oldPassword, String newPassword) {
        userRepository.findByUsername(username).ifPresent(user -> {
            if (!passwordEncoder.matches(oldPassword, user.getPassword())) {
                throw new IllegalArgumentException("Invalid old password");
            }
            user.setPassword(passwordEncoder.encode(newPassword));
            user.setPasswordUpdatedAt(LocalDateTime.now());
            userRepository.save(user);
            logAction(username, "PASSWORD_UPDATE", "User updated their own password.");
        });
    }

    public boolean isPasswordExpired(User user) {
        // Password expires in 90 days
        return user.getPasswordUpdatedAt().plusDays(90).isBefore(LocalDateTime.now());
    }
}
