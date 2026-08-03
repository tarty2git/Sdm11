package com.cth.sdm;

import com.cth.sdm.model.User;
import com.cth.sdm.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
public class AuthenticationConfigTest {

    @Autowired
    private UserService userService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    public void testUserRegistrationAndBCryptEncoding() {
        String username = "testmaker_" + System.currentTimeMillis();
        User user = userService.registerUser(username, "maker123", "MAKER");

        assertNotNull(user);
        assertEquals(username, user.getUsername());
        assertEquals("MAKER", user.getRole());
        assertTrue(passwordEncoder.matches("maker123", user.getPassword()));
        assertFalse(user.isLocked());
    }

    @Test
    public void testFailedLoginLockoutLimit() {
        String username = "testlocked_" + System.currentTimeMillis();
        userService.registerUser(username, "secret", "MAKER");

        // 1st failure
        userService.incrementFailedAttempts(username);
        Optional<User> userOpt1 = userService.findByUsername(username);
        assertTrue(userOpt1.isPresent());
        assertEquals(1, userOpt1.get().getFailedLoginAttempts());
        assertFalse(userOpt1.get().isLocked());

        // 2nd failure
        userService.incrementFailedAttempts(username);
        Optional<User> userOpt2 = userService.findByUsername(username);
        assertEquals(2, userOpt2.get().getFailedLoginAttempts());
        assertFalse(userOpt2.get().isLocked());

        // 3rd failure (Limit reached)
        userService.incrementFailedAttempts(username);
        Optional<User> userOpt3 = userService.findByUsername(username);
        assertEquals(3, userOpt3.get().getFailedLoginAttempts());
        assertTrue(userOpt3.get().isLocked()); // Account is locked
    }

    @Test
    public void testAdminUnlockAccount() {
        String username = "testunlock_" + System.currentTimeMillis();
        userService.registerUser(username, "secret", "MAKER");

        // Lock account
        userService.lockUser(username);
        Optional<User> lockedUser = userService.findByUsername(username);
        assertTrue(lockedUser.isPresent() && lockedUser.get().isLocked());

        // Unlock account
        userService.unlockUser(username);
        Optional<User> unlockedUser = userService.findByUsername(username);
        assertTrue(unlockedUser.isPresent());
        assertFalse(unlockedUser.get().isLocked());
        assertEquals(0, unlockedUser.get().getFailedLoginAttempts());
    }
}
