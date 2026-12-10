package org.delcom.ifs25037springbootsmartcanteen.framework.auth;

import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.server.VaadinRequest;
import com.vaadin.flow.server.VaadinResponse;
import com.vaadin.flow.server.VaadinService;
import com.vaadin.flow.server.VaadinSession;
import com.vaadin.flow.server.WrappedSession;
import jakarta.servlet.http.Cookie;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.User;
import org.delcom.ifs25037springbootsmartcanteen.domain.repository.IUserRepository;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class AuthSession {
    public static final String USER_ID_KEY = "smartcanteen.userId";
    public static final String LOGGED_OUT_KEY = "smartcanteen.loggedOut";
    public static final String COOKIE_NAME = "smartcanteen_token";
    private static final int REMEMBER_DAYS_SECONDS = 7 * 24 * 60 * 60;
    private static final int TOKEN_BYTES = 32;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final Map<String, TokenRecord> REMEMBER_TOKENS = new ConcurrentHashMap<>();

    private record TokenRecord(int userId, Instant expiresAt) {
        boolean isExpired(Instant now) {
            return now.isAfter(expiresAt);
        }
    }

    private AuthSession() {
    }

    public static void login(User user) {
        login(user, true);
    }

    public static void login(User user, boolean rememberMe) {
        VaadinSession vaadinSession = VaadinSession.getCurrent();
        if (vaadinSession != null) {
            vaadinSession.setAttribute(USER_ID_KEY, user.getId());
            vaadinSession.setAttribute(LOGGED_OUT_KEY, Boolean.FALSE);
        }
        VaadinRequest request = VaadinService.getCurrentRequest();
        if (request != null) {
            WrappedSession wrapped = request.getWrappedSession(true);
            wrapped.setAttribute(USER_ID_KEY, user.getId());
            wrapped.setAttribute(LOGGED_OUT_KEY, Boolean.FALSE);
        }
        VaadinResponse response = VaadinService.getCurrentResponse();
        if (response != null) {
            boolean secureRequest = request != null && request.isSecure();
            if (rememberMe) {
                pruneExpiredTokens();
                String token = generateOpaqueToken();
                REMEMBER_TOKENS.put(token, new TokenRecord(user.getId(), Instant.now().plusSeconds(REMEMBER_DAYS_SECONDS)));
                response.addCookie(buildCookie(token, REMEMBER_DAYS_SECONDS, secureRequest));
            } else {
                response.addCookie(buildCookie("", 0, secureRequest));
            }
        }
    }

    public static void logout() {
        VaadinSession vaadinSession = VaadinSession.getCurrent();
        if (vaadinSession != null) {
            vaadinSession.setAttribute(USER_ID_KEY, null);
            vaadinSession.setAttribute(LOGGED_OUT_KEY, Boolean.TRUE);
        }
        VaadinRequest request = VaadinService.getCurrentRequest();
        if (request != null) {
            WrappedSession wrapped = request.getWrappedSession(false);
            if (wrapped != null) {
                wrapped.removeAttribute(USER_ID_KEY);
                wrapped.setAttribute(LOGGED_OUT_KEY, Boolean.TRUE);
            }
            String existingToken = extractCookieValue(request, COOKIE_NAME);
            if (existingToken != null) {
                REMEMBER_TOKENS.remove(existingToken);
            }
        }
        VaadinResponse response = VaadinService.getCurrentResponse();
        if (response != null) {
            boolean secureRequest = request != null && request.isSecure();
            response.addCookie(buildCookie("", 0, secureRequest));
        }
    }

    /**
     * Memastikan pengguna sudah login dan berperan ADMIN. Jika tidak, navigasi dialihkan
     * (ke login atau beranda) dan method mengembalikan false.
     */
    public static boolean ensureAdmin(BeforeEnterEvent event, IUserRepository userRepository) {
        Optional<User> currentOpt = currentUser(userRepository);
        if (currentOpt.isEmpty()) {
            event.forwardTo("login");
            return false;
        }
        if (!currentOpt.get().isAdmin()) {
            event.forwardTo("");
            return false;
        }
        return true;
    }

    public static Optional<User> currentUser(IUserRepository userRepository) {
        if (isExplicitlyLoggedOut()) {
            return Optional.empty();
        }
        Integer userId = resolveUserId();
        if (userId == null) {
            return Optional.empty();
        }
        Optional<User> user = userRepository.findById(userId);
        if (user.isEmpty()) {
            return Optional.empty();
        }
        return user;
    }

    private static boolean isExplicitlyLoggedOut() {
        VaadinSession vaadinSession = VaadinSession.getCurrent();
        if (vaadinSession != null && Boolean.TRUE.equals(vaadinSession.getAttribute(LOGGED_OUT_KEY))) {
            return true;
        }
        VaadinRequest request = VaadinService.getCurrentRequest();
        if (request != null) {
            WrappedSession wrapped = request.getWrappedSession(false);
            if (wrapped != null && Boolean.TRUE.equals(wrapped.getAttribute(LOGGED_OUT_KEY))) {
                return true;
            }
        }
        return false;
    }

    private static Integer resolveUserId() {
        VaadinSession vaadinSession = VaadinSession.getCurrent();
        if (vaadinSession != null && vaadinSession.getAttribute(USER_ID_KEY) instanceof Integer id) {
            return id;
        }
        VaadinRequest request = VaadinService.getCurrentRequest();
        if (request == null) {
            return null;
        }
        Integer resolved = userIdFromWrappedSession(request);
        if (resolved == null) {
            resolved = userIdFromRememberToken(request);
        }
        if (resolved != null && vaadinSession != null) {
            vaadinSession.setAttribute(USER_ID_KEY, resolved);
        }
        return resolved;
    }

    private static Integer userIdFromWrappedSession(VaadinRequest request) {
        WrappedSession wrapped = request.getWrappedSession(false);
        if (wrapped != null && wrapped.getAttribute(USER_ID_KEY) instanceof Integer id) {
            return id;
        }
        return null;
    }

    private static Integer userIdFromRememberToken(VaadinRequest request) {
        String token = extractCookieValue(request, COOKIE_NAME);
        if (token == null) {
            return null;
        }
        TokenRecord tokenRecord = REMEMBER_TOKENS.get(token);
        if (tokenRecord == null || tokenRecord.isExpired(Instant.now())) {
            REMEMBER_TOKENS.remove(token);
            return null;
        }
        return tokenRecord.userId();
    }

    private static Cookie buildCookie(String value, int maxAgeSeconds, boolean secure) {
        Cookie cookie = new Cookie(COOKIE_NAME, value);
        cookie.setPath("/");
        cookie.setMaxAge(maxAgeSeconds);
        cookie.setHttpOnly(true);
        cookie.setSecure(secure);
        cookie.setAttribute("SameSite", "Lax");
        return cookie;
    }

    private static String extractCookieValue(VaadinRequest request, String cookieName) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        for (Cookie cookie : cookies) {
            if (cookieName.equals(cookie.getName()) && cookie.getValue() != null && !cookie.getValue().isBlank()) {
                return cookie.getValue().trim();
            }
        }
        return null;
    }

    private static String generateOpaqueToken() {
        byte[] bytes = new byte[TOKEN_BYTES];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static void pruneExpiredTokens() {
        Instant now = Instant.now();
        REMEMBER_TOKENS.entrySet().removeIf(entry -> entry.getValue().isExpired(now));
    }
}
