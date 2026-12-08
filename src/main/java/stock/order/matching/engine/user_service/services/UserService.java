package stock.order.matching.engine.user_service.services;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import stock.order.matching.engine.user_service.exceptions.NotFoundException;
import stock.order.matching.engine.user_service.models.Users;
import stock.order.matching.engine.user_service.models.enums.Roles;
import stock.order.matching.engine.user_service.repositories.UsersRepository;

@Service
public class UserService {

    private final UsersRepository users;
    private final RefreshTokenService refreshTokens;

    public UserService(UsersRepository users, RefreshTokenService refreshTokens) {
        this.users = users;
        this.refreshTokens = refreshTokens;
    }

    @Transactional(readOnly = true)
    public Users get(UUID id) {
        return users.findById(id).orElseThrow(() -> new NotFoundException("User not found"));
    }

    @Transactional(readOnly = true)
    public Page<Users> list(Pageable pageable) {
        return users.findAll(pageable);
    }

    @Transactional
    public Users changeRole(UUID id, Roles role) {
        Users user = get(id);
        user.setRole(role);
        user.setUpdatedAt(Timestamp.from(Instant.now()));
        // Access tokens already issued still carry the old role until they expire (15
        // min).
        // Revoking refresh tokens forces a fresh login after that.
        refreshTokens.revokeAll(id);
        return user;
    }
}