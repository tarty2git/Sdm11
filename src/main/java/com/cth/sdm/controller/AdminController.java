package com.cth.sdm.controller;

import com.cth.sdm.model.User;
import com.cth.sdm.service.UserService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.List;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final UserService userService;

    public AdminController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public String adminDashboard(Model model, Authentication authentication) {
        String username = authentication.getName();
        model.addAttribute("username", username);
        model.addAttribute("appName", userService.getConfigValue("application_name", "Software Development Document Environment"));

        // Load configurations
        model.addAttribute("authMode", userService.getConfigValue("auth_mode", "DATABASE"));
        model.addAttribute("ldapUrl", userService.getConfigValue("ldap_url", "ldap://localhost:389"));
        model.addAttribute("ldapDomain", userService.getConfigValue("ldap_domain", "cth.com"));
        model.addAttribute("pickupFolder", userService.getConfigValue("pickup_folder", "documents-pickup"));
        model.addAttribute("mfaEnabled", userService.getConfigValue("mfa_enabled", "false"));
        model.addAttribute("notificationsEnabled", userService.getConfigValue("notifications_enabled", "false"));

        // Load list of users
        List<User> users = userService.getAllUsers();
        model.addAttribute("users", users);

        // Load audit logs
        model.addAttribute("auditLogs", userService.getAuditLogs());

        return "admin";
    }

    @PostMapping("/config/update")
    public String updateConfig(@RequestParam String appName,
                               @RequestParam String authMode,
                               @RequestParam String ldapUrl,
                               @RequestParam String ldapDomain,
                               @RequestParam String pickupFolder,
                               @RequestParam(required = false, defaultValue = "false") String mfaEnabled,
                               @RequestParam(required = false, defaultValue = "false") String notificationsEnabled,
                               Authentication authentication) {
        String username = authentication.getName();
        userService.setConfigValue("application_name", appName);
        userService.setConfigValue("auth_mode", authMode);
        userService.setConfigValue("ldap_url", ldapUrl);
        userService.setConfigValue("ldap_domain", ldapDomain);
        userService.setConfigValue("pickup_folder", pickupFolder);
        userService.setConfigValue("mfa_enabled", "true".equals(mfaEnabled) ? "true" : "false");
        userService.setConfigValue("notifications_enabled", "true".equals(notificationsEnabled) ? "true" : "false");

        userService.logAction(username, "UPDATE_CONFIG_ALL", "Updated global system configurations.");
        return "redirect:/admin?success=Configuration updated successfully!";
    }

    @PostMapping("/user/lock")
    public String lockUser(@RequestParam String targetUser, Authentication authentication) {
        userService.lockUser(targetUser);
        userService.logAction(authentication.getName(), "ADMIN_LOCK_USER", "Locked user: " + targetUser);
        return "redirect:/admin?success=User " + targetUser + " locked.";
    }

    @PostMapping("/user/unlock")
    public String unlockUser(@RequestParam String targetUser, Authentication authentication) {
        userService.unlockUser(targetUser);
        userService.logAction(authentication.getName(), "ADMIN_UNLOCK_USER", "Unlocked user: " + targetUser);
        return "redirect:/admin?success=User " + targetUser + " unlocked.";
    }

    @PostMapping("/user/reset-password")
    public String resetPassword(@RequestParam String targetUser,
                                @RequestParam String newPassword,
                                Authentication authentication) {
        userService.resetPassword(targetUser, newPassword);
        userService.logAction(authentication.getName(), "ADMIN_RESET_PASSWORD", "Reset password for: " + targetUser);
        return "redirect:/admin?success=Password reset for user " + targetUser + ".";
    }

    // --- Template Upload (Only Admin Users can upload templates) ---
    @PostMapping("/template/upload")
    public String uploadTemplate(@RequestParam("templateFile") MultipartFile file,
                                 Authentication authentication) {
        String username = authentication.getName();
        String filename = file.getOriginalFilename();

        if (file.isEmpty() || filename == null) {
            return "redirect:/admin?error=Template file is empty";
        }

        try {
            File templateDir = new File("documents-templates");
            if (!templateDir.exists()) {
                templateDir.mkdirs();
            }

            File targetFile = new File(templateDir, filename);
            Files.copy(file.getInputStream(), targetFile.toPath(), StandardCopyOption.REPLACE_EXISTING);

            userService.logAction(username, "UPLOAD_TEMPLATE", "Uploaded template document: " + filename);
            return "redirect:/admin?success=Template " + filename + " uploaded successfully to system templates folder!";
        } catch (Exception e) {
            return "redirect:/admin?error=Template upload failed: " + e.getMessage();
        }
    }
}
