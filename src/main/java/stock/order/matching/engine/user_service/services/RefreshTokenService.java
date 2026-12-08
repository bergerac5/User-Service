package stock.order.matching.engine.user_service.services;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;

import stock.order.matching.engine.user_service.config.JwtProperties;
import stock.order.matching.engine.user_service.models.RefreshToken;
import stock.order.matching.engine.user_service.repositories.RefreshTokenRepository;

/**
 * Opaque random refresh tokens. Only the SHA-256 hash is stored, so a DB leak
 * exposes no usable token.
 */
@Service
public class RefreshTokenService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final RefreshTokenRepository repository;
    private final JwtProperties props;

    public RefreshTokenService(RefreshTokenRepository repository, JwtProperties props) {
        this.repository = repository;
        this.props = props;
    }

    /**
     * Stores a new token and returns the raw value, which the client sees only
     * once.
     */
    public String issue(UUID userId) {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        repository.save(new RefreshToken(userId, hash(raw), Instant.now().plus(props.refreshTokenTtl())));
        return raw;
    }

    public Optional<RefreshToken> find(String raw) {
        return repository.findByTokenHash(hash(raw));
    }

    public void revokeAll(UUID userId) {
        repository.revokeAllForUser(userId, Instant.now());
    }

    static String hash(String raw) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}