package stock.order.matching.engine.user_service.repositories;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import stock.order.matching.engine.user_service.models.Users;

public interface UsersRepository extends JpaRepository<Users, UUID> {
    Optional<Users> findByUsernameIgnoreCase(String username);

    Optional<Users> findByEmailIgnoreCase(String email);

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByEmailIgnoreCase(String email);
}