package com.ledgerpk.user.internal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "users")
public class User {

    @Id
    private UUID id;

    private String phone;

    @Column(name = "full_name")
    private String fullName;

    @Column(name = "password_hash")
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    private Role role;

    protected User() {
        // for JPA
    }

    public static User create(String phone, String fullName, String passwordHash) {
        User user = new User();
        user.id = UUID.randomUUID();
        user.phone = phone;
        user.fullName = fullName;
        user.passwordHash = passwordHash;
        user.role = Role.USER;
        return user;
    }

    public UUID getId() {
        return id;
    }

    public String getPhone() {
        return phone;
    }


    public String getFullName() {
        return fullName;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void changePasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public Role getRole() {
        return role;
    }
}