package stock.order.matching.engine.user_service.dtos;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;

import stock.order.matching.engine.user_service.models.Users;
import stock.order.matching.engine.user_service.models.enums.Roles;

/** Never include the password hash in a response. */
public record UserResponse(UUID id, String fullName, String username, String email,
        Roles role, Instant createdAt, Instant loggedInAt, Instant loggedOutAt) {
    public static UserResponse from(Users u) {
        return new UserResponse(u.getId(), u.getFullName(), u.getUsername(), u.getEmail(), u.getRole(),
                toInstant(u.getCreatedAt()), toInstant(u.getLoggedInAt()), toInstant(u.getLoggedOutAt()));
    }

    private static Instant toInstant(Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toInstant();
    }
}