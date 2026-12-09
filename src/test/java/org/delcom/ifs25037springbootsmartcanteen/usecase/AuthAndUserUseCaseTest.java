package org.delcom.ifs25037springbootsmartcanteen.usecase;

import org.delcom.ifs25037springbootsmartcanteen.adapter.repository.UserRepository;
import org.delcom.ifs25037springbootsmartcanteen.domain.PasswordHasher;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.Role;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.User;
import org.delcom.ifs25037springbootsmartcanteen.domain.exception.EntityNotFoundException;
import org.delcom.ifs25037springbootsmartcanteen.domain.exception.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthAndUserUseCaseTest {
    private UserRepository userRepository;
    private AuthUseCase authUseCase;
    private UserUseCase userUseCase;

    @BeforeEach
    void setUp() {
        userRepository = new UserRepository();
        authUseCase = new AuthUseCase(userRepository);
        userUseCase = new UserUseCase(userRepository);
    }

    @Test
    void testRegisterValidationAndSuccess() throws Exception {
        assertThrows(ValidationException.class, () -> authUseCase.register(null, "Nama", "12345678"));
        assertThrows(ValidationException.class, () -> authUseCase.register("ab", "Nama", "12345678"));
        assertThrows(ValidationException.class, () -> authUseCase.register("ifs25037", null, "12345678"));
        assertThrows(ValidationException.class, () -> authUseCase.register("ifs25037", " ", "12345678"));
        assertThrows(ValidationException.class, () -> authUseCase.register("ifs25037", "Stan", null));
        assertThrows(ValidationException.class, () -> authUseCase.register("ifs25037", "Stan", "1234567"));

        User created = authUseCase.register(" IFS25037 ", "Stan Kantin Del", "pass1234");
        assertNotNull(created.getId());
        assertEquals("ifs25037", created.getUsername());
        assertEquals(Role.USER, created.getRole());

        assertThrows(ValidationException.class, () -> authUseCase.register("ifs25037", "Lain", "pass1234"));
    }

    @Test
    void testLoginAndEnsureRootAdmin() throws Exception {
        authUseCase.register("ifs25037", "Stan Del", "rahasia1");

        assertThrows(ValidationException.class, () -> authUseCase.login(null, "rahasia1"));
        assertThrows(ValidationException.class, () -> authUseCase.login(" ", "rahasia1"));
        assertThrows(ValidationException.class, () -> authUseCase.login("ifs25037", null));
        assertThrows(ValidationException.class, () -> authUseCase.login("ifs25037", " "));
        assertThrows(ValidationException.class, () -> authUseCase.login("unknown", "rahasia1"));
        assertThrows(ValidationException.class, () -> authUseCase.login("ifs25037", "salah123"));

        User loggedIn = authUseCase.login("IFS25037", "rahasia1");
        assertEquals("ifs25037", loggedIn.getUsername());

        assertThrows(ValidationException.class, () -> authUseCase.ensureRootAdmin(" ", "adminpass"));
        assertThrows(ValidationException.class, () -> authUseCase.ensureRootAdmin("admin", null));
        assertThrows(ValidationException.class, () -> authUseCase.ensureRootAdmin("admin", " "));

        User admin1 = authUseCase.ensureRootAdmin("admin", "adminpass");
        assertTrue(admin1.isAdmin());
        User admin2 = authUseCase.ensureRootAdmin("admin", "adminpass");
        assertEquals(admin1.getId(), admin2.getId());

        // Promotes existing non-admin user to ADMIN while password already matches
        User promoted = authUseCase.ensureRootAdmin("ifs25037", "rahasia1");
        assertTrue(promoted.isAdmin());

        // Upgrades password hash when root password differs from stored hash
        User upgradedHash = authUseCase.ensureRootAdmin("ifs25037", "newpass1");
        assertTrue(PasswordHasher.verify("newpass1", upgradedHash.getPasswordHash()));
    }

    @Test
    void testUserUseCaseCrudAndValidation() throws Exception {
        User user = authUseCase.register("ifs25037", "Stan Lama", "pass1234");
        assertEquals(1, userUseCase.findAllUsers().size());
        assertEquals("Stan Lama", userUseCase.findById(user.getId()).getName());

        assertThrows(EntityNotFoundException.class, () -> userUseCase.findById(999));
        assertThrows(ValidationException.class, () -> userUseCase.updateProfile(user.getId(), null, null));
        assertThrows(ValidationException.class, () -> userUseCase.updateProfile(user.getId(), " ", ""));
        assertThrows(ValidationException.class, () -> userUseCase.updateProfile(user.getId(), "Stan Baru", "1234567"));

        // Keep password when blank/null
        User keptPass = userUseCase.updateProfile(user.getId(), "Stan Baru", "");
        assertEquals("Stan Baru", keptPass.getName());
        assertEquals(user.getPasswordHash(), keptPass.getPasswordHash());

        User keptPassNull = userUseCase.updateProfile(user.getId(), "Stan Baru 2", null);
        assertEquals(user.getPasswordHash(), keptPassNull.getPasswordHash());

        // Update password when provided
        User updatedPass = userUseCase.updateProfile(user.getId(), "Stan Final", "baru1234");
        assertNotEquals(user.getPasswordHash(), updatedPass.getPasswordHash());
        assertTrue(PasswordHasher.verify("baru1234", updatedPass.getPasswordHash()));

        User withPhoto = userUseCase.updatePhoto(user.getId(), "/uploads/profiles/avatar.png");
        assertEquals("/uploads/profiles/avatar.png", withPhoto.getPhotoPath());
    }

    @Test
    void testLoginRateLimitLockoutAndUnlock() throws Exception {
        AtomicReference<Instant> nowRef = new AtomicReference<>(Instant.parse("2026-12-09T02:00:00Z"));
        Clock mutableClock = new Clock() {
            @Override public ZoneId getZone() { return ZoneId.of("UTC"); }
            @Override public Clock withZone(ZoneId zone) { return this; }
            @Override public Instant instant() { return nowRef.get(); }
        };
        AuthUseCase timedAuth = new AuthUseCase(userRepository, mutableClock);
        timedAuth.register("ifs25037", "Stan Del", "rahasia1");

        // 1 failure followed by success clears non-locked attempt state
        assertThrows(ValidationException.class, () -> timedAuth.login("ifs25037", "wrong1"));
        assertEquals("ifs25037", timedAuth.login("ifs25037", "rahasia1").getUsername());

        // 5 consecutive failures trigger lockout
        for (int i = 0; i < 5; i++) {
            assertThrows(ValidationException.class, () -> timedAuth.login("ifs25037", "wrong"));
        }

        ValidationException lockedEx = assertThrows(ValidationException.class,
                () -> timedAuth.login("ifs25037", "rahasia1"));
        assertTrue(lockedEx.getMessage().contains("Terlalu banyak percobaan"));

        // After lockout window expires, login succeeds again
        nowRef.set(nowRef.get().plusSeconds(61));
        assertEquals("ifs25037", timedAuth.login("ifs25037", "rahasia1").getUsername());
    }
}
