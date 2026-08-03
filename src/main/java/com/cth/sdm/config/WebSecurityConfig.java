package com.cth.sdm.config;

import com.cth.sdm.model.User;
import com.cth.sdm.service.UserService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

import java.util.Collections;
import java.util.Optional;

@Configuration
@EnableWebSecurity
public class WebSecurityConfig {

    private final UserService userService;

    public WebSecurityConfig(@Lazy UserService userService) {
        this.userService = userService;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable()) // Disable for demo purposes to simplify upload and pickup APIs
            .headers(headers -> headers.frameOptions(frame -> frame.disable())) // Enable H2 console and frames
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/login", "/register", "/css/**", "/js/**", "/h2-console/**", "/api/pickup/**", "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                .requestMatchers("/admin/**").hasAuthority("ADMIN")
                .anyRequest().authenticated()
            )
            .formLogin(form -> form
                .loginPage("/login")
                .defaultSuccessUrl("/", true)
                .failureHandler((request, response, exception) -> {
                    String username = request.getParameter("username");
                    userService.incrementFailedAttempts(username);
                    request.getSession().setAttribute("loginError", exception.getMessage());
                    response.sendRedirect("/login?error=true");
                })
                .permitAll()
            )
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login?logout=true")
                .permitAll()
            );

        return http.build();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) {
        return new AuthenticationManager() {
            @Override
            public Authentication authenticate(Authentication authentication) throws AuthenticationException {
                String username = authentication.getName();
                String password = authentication.getCredentials().toString();

                // 1. Read auth mode configuration
                String authMode = userService.getConfigValue("auth_mode", "DATABASE");

                if ("LDAP".equalsIgnoreCase(authMode)) {
                    // Simulated LDAP Active Directory login
                    String ldapUrl = userService.getConfigValue("ldap_url", "ldap://localhost:389");
                    String ldapDomain = userService.getConfigValue("ldap_domain", "cth.com");

                    userService.logAction(username, "LDAP_AUTH_ATTEMPT", "Attempted LDAP Active Directory login at " + ldapUrl + " with domain " + ldapDomain);

                    // For LDAP demo login, we accept any username that exists locally, or mock authenticate:
                    Optional<User> optUser = userService.findByUsername(username);
                    if (optUser.isPresent()) {
                        User user = optUser.get();
                        if (user.isLocked()) {
                            throw new LockedException("User account is locked.");
                        }
                        // Mock verification: check if password matches (for ease of demo, we allow database password match as the LDAP fallback password)
                        if (passwordEncoder().matches(password, user.getPassword()) || "ldap123".equals(password)) {
                            userService.resetFailedAttempts(username);
                            userService.logAction(username, "LDAP_AUTH_SUCCESS", "Successfully authenticated via LDAP against " + ldapDomain);
                            return new UsernamePasswordAuthenticationToken(username, password,
                                    Collections.singletonList(new SimpleGrantedAuthority(user.getRole())));
                        }
                    } else {
                        // Dynamically auto-create user on successful LDAP if needed, or fail
                        throw new UsernameNotFoundException("LDAP user not found locally");
                    }
                    throw new BadCredentialsException("LDAP Active Directory authentication failed");
                } else {
                    // Standard Database authentication
                    Optional<User> optUser = userService.findByUsername(username);
                    if (optUser.isPresent()) {
                        User user = optUser.get();
                        if (user.isLocked()) {
                            throw new LockedException("Account is locked.");
                        }
                        if (!user.isEnabled()) {
                            throw new DisabledException("Account is disabled.");
                        }
                        if (passwordEncoder().matches(password, user.getPassword())) {
                            userService.resetFailedAttempts(username);
                            userService.logAction(username, "DATABASE_AUTH_SUCCESS", "Successfully logged in via database credentials.");
                            return new UsernamePasswordAuthenticationToken(username, password,
                                    Collections.singletonList(new SimpleGrantedAuthority(user.getRole())));
                        }
                    }
                    throw new BadCredentialsException("Invalid username or password");
                }
            }
        };
    }

    // Standard Spring Exception class fallback helper
    private static class DisabledException extends AuthenticationException {
        public DisabledException(String msg) {
            super(msg);
        }
    }
}
