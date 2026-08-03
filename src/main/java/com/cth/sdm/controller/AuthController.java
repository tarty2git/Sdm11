package com.cth.sdm.controller;

import com.cth.sdm.model.User;
import com.cth.sdm.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class AuthController {

    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/login")
    public String login(HttpServletRequest request, Model model) {
        String errorMsg = (String) request.getSession().getAttribute("loginError");
        if (errorMsg != null) {
            model.addAttribute("error", errorMsg);
            request.getSession().removeAttribute("loginError");
        }
        model.addAttribute("appName", userService.getConfigValue("application_name", "Software Development Document Environment"));
        model.addAttribute("authMode", userService.getConfigValue("auth_mode", "DATABASE"));
        return "login";
    }

    @GetMapping("/register")
    public String registerPage(Model model) {
        model.addAttribute("appName", userService.getConfigValue("application_name", "Software Development Document Environment"));
        return "register";
    }

    @PostMapping("/register")
    public String registerUser(@RequestParam String username,
                               @RequestParam String password,
                               @RequestParam String role,
                               Model model) {
        try {
            User registered = userService.registerUser(username, password, role);

            // Toggleable SMS/Email trigger on user registration
            String mfaEnabled = userService.getConfigValue("mfa_enabled", "false");
            if ("true".equalsIgnoreCase(mfaEnabled)) {
                userService.logAction(username, "MFA_NOTIFICATION_SEND", "SIMULATED SMS/Email sent for verification code of account: " + username);
                model.addAttribute("info", "Verification code sent via SMS/Email (Simulated) for demo purposes!");
            } else {
                model.addAttribute("info", "Registration successful! You can now log in.");
            }
            return "login";
        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("appName", userService.getConfigValue("application_name", "Software Development Document Environment"));
            return "register";
        }
    }
}
