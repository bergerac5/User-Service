package stock.order.matching.engine.user_service.models;

import java.sql.Timestamp;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import stock.order.matching.engine.user_service.models.enums.Roles;

@Entity
@Table(name = "users")
public class Users {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID id;
    @Column(name = "full_name", length = 35)
    private String fullName;
    @Column(name = "username", unique = true, length = 20)
    private String username;
    @Column(name = "email", unique = true, length = 25)
    private String email;
    @Column(name = "password", length = 100)
    private String password;
    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 20)
    private Roles role;
    @Column(name = "created_at")
    private Timestamp createdAt;
    @Column(name = "updated_at")
    private Timestamp updatedAt;
    @Column(name = "logged_in_at")
    private Timestamp loggedInAt;
    @Column(name = "logged_out_at")
    private Timestamp loggedOutAt;

    public Users() {
    }

    public Users(UUID id, String fullName, String username, String email, String password, Roles role,
            Timestamp createdAt, Timestamp updatedAt, Timestamp loggedInAt, Timestamp loggedOutAt) {
        this.id = id;
        this.fullName = fullName;
        this.username = username;
        this.email = email;
        this.password = password;
        this.role = role;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.loggedInAt = loggedInAt;
        this.loggedOutAt = loggedOutAt;
    }

    public UUID getId() {
        return this.id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getFullName() {
        return this.fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getUsername() {
        return this.username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getEmail() {
        return this.email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return this.password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public Roles getRole() {
        return this.role;
    }

    public void setRole(Roles role) {
        this.role = role;
    }

    public Timestamp getCreatedAt() {
        return this.createdAt;
    }

    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }

    public Timestamp getUpdatedAt() {
        return this.updatedAt;
    }

    public void setUpdatedAt(Timestamp updatedAt) {
        this.updatedAt = updatedAt;
    }

    public Timestamp getLoggedInAt() {
        return this.loggedInAt;
    }

    public void setLoggedInAt(Timestamp loggedInAt) {
        this.loggedInAt = loggedInAt;
    }

    public Timestamp getLoggedOutAt() {
        return this.loggedOutAt;
    }

    public void setLoggedOutAt(Timestamp loggedOutAt) {
        this.loggedOutAt = loggedOutAt;
    }

}
