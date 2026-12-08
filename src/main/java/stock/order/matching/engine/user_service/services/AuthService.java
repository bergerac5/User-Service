package stock.order.matching.engine.user_service.services;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Locale;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import stock.order.matching.engine.user_service.dtos.LoginRequest;
import stock.order.matching.engine.user_service.dtos.RegisterRequest;
import stock.order.matching.engine.user_service.dtos.TokenResponse;
import stock.order.matching.engine.user_service.exceptions.ConflictException;
import stock.order.matching.engine.user_service.exceptions.InvalidCredentialsException;
import stock.order.matching.engine.user_service.exceptions.InvalidTokenException;
import stock.order.matching.engine.user_service.models.RefreshToken;
import stock.order.matching.engine.user_service.models.Users;
import stock.order.matching.engine.user_service.models.enums.Roles;
import stock.order.matching.engine.user_service.repositories.UsersRepository;

@Service
public class AuthService {

    private final UsersRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokens;
    // Checked against when the username doesn't exist, so response time doesn't
    // reveal valid usernames
    private final String dummyHash;

    public AuthService(UsersRepository users, PasswordEncoder passwordEncoder,
            JwtService jwtService, RefreshTokenService refreshTokens) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.refreshTokens = refreshTokens;
        this.dummyHash = passwordEncoder.encode("not-a-real-password");
    }

    @Transactional
    public Users register(RegisterRequest req) {
        return createUser(req.fullName(), req.username(), req.email(), req.password(), Roles.TRADER);
    }

    @Transactional
    public Users createUser(String fullName, String username, String email, String rawPassword, Roles role) {
        if (users.existsByUsernameIgnoreCase(username)) {
            throw new ConflictException("Username is already taken");
        }
        if (users.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Email is already registered");
        }
        Users user = new Users();
        user.setFullName(fullName);
        user.setUsername(username);
        user.setEmail(email.toLowerCase(Locale.ROOT));
        user.setPassword(passwordEncoder.encode(rawPassword)); // the BCrypt hash, never the raw password
        user.setRole(role);
        user.setCreatedAt(Timestamp.from(Instant.now()));
        return users.save(user);
    }

    @Transactional
    public TokenResponse login(LoginRequest req) {
        Users user = users.findByEmailIgnoreCase(req.email()).orElse(null);
        String hashToCheck = user != null ? user.getPassword() : dummyHash;
        boolean passwordOk = passwordEncoder.matches(req.password(), hashToCheck);
        if (user == null || !passwordOk) {
            throw new InvalidCredentialsException();
        }
        user.setLoggedInAt(Timestamp.from(Instant.now()));
        return issueTokens(user);
    }

    /**
     * Rotates the refresh token. Presenting a token that was already used is
     * treated as theft:
     * every session of that user is revoked. noRollbackFor stops that revocation
     * from being undone
     * by the exception we throw right after it.
     */
    @Transactional(noRollbackFor = InvalidTokenException.class)
    public TokenResponse refresh(String rawToken) {
        RefreshToken stored = refreshTokens.find(rawToken)
                .orElseThrow(() -> new InvalidTokenException("Invalid refresh token"));

        if (stored.isRevoked()) {
            refreshTokens.revokeAll(stored.getUserId());
            throw new InvalidTokenException("Refresh token was already used; all sessions revoked");
        }
        if (stored.isExpired()) {
            throw new InvalidTokenException("Refresh token expired");
        }

        Users user = users.findById(stored.getUserId())
                .orElseThrow(() -> new InvalidTokenException("Invalid refresh token"));

        stored.revoke();
        return issueTokens(user);
    }

    @Transactional
    public void logout(String rawToken) {
        refreshTokens.find(rawToken).ifPresent(token -> {
            token.revoke();
            users.findById(token.getUserId()).ifPresent(u -> u.setLoggedOutAt(Timestamp.from(Instant.now())));
        });
    }

    private TokenResponse issueTokens(Users user) {
        String access = jwtService.issueAccessToken(user);
        String refresh = refreshTokens.issue(user.getId());
        return TokenResponse.bearer(access, refresh, jwtService.accessTokenTtlSeconds());
    }
}