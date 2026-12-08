package stock.order.matching.engine.user_service.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.bootstrap-admin")
public record BootstrapAdminProperties(String username, String email, String password) {
    public boolean isConfigured() {
        return notBlank(username) && notBlank(email) && notBlank(password);
    }

    private static boolean notBlank(String s) {
        return s != null && !s.isBlank();
    }
}