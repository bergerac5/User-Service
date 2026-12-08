package stock.order.matching.engine.user_service.services;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import stock.order.matching.engine.user_service.config.BootstrapAdminProperties;
import stock.order.matching.engine.user_service.models.enums.Roles;
import stock.order.matching.engine.user_service.repositories.UsersRepository;

/**
 * Creates the first ADMIN from environment variables, once, if no user with
 * that name exists.
 */
@Component
public class BootstrapAdminRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(BootstrapAdminRunner.class);

    private final BootstrapAdminProperties props;
    private final UsersRepository users;
    private final AuthService authService;

    public BootstrapAdminRunner(BootstrapAdminProperties props, UsersRepository users, AuthService authService) {
        this.props = props;
        this.users = users;
        this.authService = authService;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!props.isConfigured() || users.existsByEmailIgnoreCase(props.email())) {
            return;
        }
        authService.createUser("Administrator", props.username(), props.email(), props.password(), Roles.ADMIN);
        log.info("Bootstrap admin '{}' created", props.username());
    }
}