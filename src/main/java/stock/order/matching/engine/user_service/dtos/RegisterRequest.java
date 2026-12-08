package stock.order.matching.engine.user_service.dtos;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank @Size(max = 35) String fullName,

        // max 20 matches users.username VARCHAR(20)
        @NotBlank @Size(min = 3, max = 20) @Pattern(regexp = "[A-Za-z0-9_.-]+", message = "only letters, digits, '_', '.' and '-' allowed") String username,

        @NotBlank @Email @Size(max = 254) String email,

        // BCrypt only uses the first 72 bytes, so cap the length
        @NotBlank @Size(min = 10, max = 72) String password) {
}