package org.revisia.identity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "user_accounts")
public class UserAccount {
    @Id
    private String id;
    @Column(nullable = false, unique = true, length = 254)
    private String email;
    @Column(nullable = false, length = 150)
    private String fullName;
    @Column(nullable = false, length = 20)
    private String role;
    @Column(nullable = false, length = 100)
    private String passwordHash;

    protected UserAccount() { }

    public UserAccount(String id, String email, String fullName, String role, String passwordHash) {
        if (!role.equals("TEACHER") && !role.equals("STUDENT")) {
            throw new IllegalArgumentException("Rôle invalide");
        }
        this.id = id;
        this.email = email;
        this.fullName = fullName;
        this.role = role;
        this.passwordHash = passwordHash;
    }

    public String getId() { return id; }
    public String getEmail() { return email; }
    public String getFullName() { return fullName; }
    public String getRole() { return role; }
    public String getPasswordHash() { return passwordHash; }
}
