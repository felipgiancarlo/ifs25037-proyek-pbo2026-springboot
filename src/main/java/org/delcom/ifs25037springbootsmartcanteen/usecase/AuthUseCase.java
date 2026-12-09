package org.delcom.ifs25037springbootsmartcanteen.usecase;

import org.delcom.ifs25037springbootsmartcanteen.domain.PasswordHasher;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.Role;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.User;
import org.delcom.ifs25037springbootsmartcanteen.domain.exception.ValidationException;
import org.delcom.ifs25037springbootsmartcanteen.domain.repository.IUserRepository;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class AuthUseCase {
    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final long LOCKOUT_SECONDS = 60L;

    private final IUserRepository userRepository;
    private final Clock clock;
    private final Map<String, FailedAttempt> failedAttempts = new ConcurrentHashMap<>();

    private record FailedAttempt(int count, Instant lockedUntil) {
    }

    public AuthUseCase(IUserRepository userRepository) {
        this(userRepository, Clock.systemUTC());
    }

    AuthUseCase(IUserRepository userRepository, Clock clock) {
        this.userRepository = userRepository;
        this.clock = clock;
    }

    public User register(String username, String name, String rawPassword) throws ValidationException {
        String normalizedUsername = normalizeUsername(username);
        if (normalizedUsername.length() < 3) {
            throw new ValidationException("Username minimal 3 karakter");
        }
        if (name == null || name.isBlank()) {
            throw new ValidationException("Nama lengkap wajib diisi");
        }
        if (rawPassword == null || rawPassword.length() < 8) {
            throw new ValidationException("Password minimal 8 karakter");
        }
        if (userRepository.existsByUsername(normalizedUsername)) {
            throw new ValidationException("Username '" + normalizedUsername + "' sudah terdaftar");
        }

        User user = new User(
                null,
                normalizedUsername,
                name.trim(),
                PasswordHasher.hash(rawPassword),
                Role.USER,
                null,
                LocalDateTime.now()
        );
        return userRepository.save(user);
    }

    public User login(String username, String rawPassword) throws ValidationException {
        if (username == null || username.isBlank() || rawPassword == null || rawPassword.isBlank()) {
            throw new ValidationException("Username dan password wajib diisi");
        }
        String normalized = normalizeUsername(username);
        Instant now = clock.instant();
        FailedAttempt attempt = failedAttempts.get(normalized);
        if (attempt != null && attempt.lockedUntil() != null) {
            if (now.isBefore(attempt.lockedUntil())) {
                throw new ValidationException("Terlalu banyak percobaan login gagal. Coba lagi dalam 1 menit");
            }
            failedAttempts.remove(normalized);
        }
        Optional<User> userOpt = userRepository.findByUsername(normalized);
        if (userOpt.isEmpty() || !PasswordHasher.verify(rawPassword, userOpt.get().getPasswordHash())) {
            recordFailure(normalized, now);
            throw new ValidationException("Username atau password tidak sesuai");
        }
        failedAttempts.remove(normalized);
        return userOpt.get();
    }

    private void recordFailure(String normalizedUsername, Instant now) {
        failedAttempts.compute(normalizedUsername, (k, prev) -> {
            int nextCount = (prev == null) ? 1 : prev.count() + 1;
            Instant lockedUntil = nextCount >= MAX_FAILED_ATTEMPTS ? now.plusSeconds(LOCKOUT_SECONDS) : null;
            return new FailedAttempt(nextCount, lockedUntil);
        });
    }

    public User ensureRootAdmin(String rootUsername, String rootPassword) throws ValidationException {
        String normalized = normalizeUsername(rootUsername);
        if (normalized.isEmpty()) {
            throw new ValidationException("Root username tidak boleh kosong");
        }
        if (rootPassword == null || rootPassword.isBlank()) {
            throw new ValidationException("Root password tidak boleh kosong");
        }

        Optional<User> existing = userRepository.findByUsername(normalized);
        if (existing.isPresent()) {
            User current = existing.get();
            User updated = current.isAdmin() ? current : current.withRole(Role.ADMIN);
            if (!PasswordHasher.verify(rootPassword, updated.getPasswordHash())) {
                updated = updated.withProfile(updated.getName(), PasswordHasher.hash(rootPassword));
            }
            return updated == current ? current : userRepository.save(updated);
        }

        User admin = new User(
                null,
                normalized,
                "Administrator Kantin",
                PasswordHasher.hash(rootPassword),
                Role.ADMIN,
                null,
                LocalDateTime.now()
        );
        return userRepository.save(admin);
    }

    private String normalizeUsername(String username) {
        if (username == null) {
            return "";
        }
        return username.trim().toLowerCase(Locale.ROOT);
    }
}
