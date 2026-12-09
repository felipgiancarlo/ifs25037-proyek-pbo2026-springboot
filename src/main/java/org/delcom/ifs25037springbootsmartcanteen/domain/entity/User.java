package org.delcom.ifs25037springbootsmartcanteen.domain.entity;

import java.time.LocalDateTime;

public class User {
    private final Integer id;
    private final String username;
    private final String name;
    private final String passwordHash;
    private final Role role;
    private final String photoPath;
    private final LocalDateTime createdAt;

    public User(Integer id, String username, String name, String passwordHash, Role role, String photoPath, LocalDateTime createdAt) {
        this.id = id;
        this.username = username;
        this.name = name;
        this.passwordHash = passwordHash;
        this.role = role;
        this.photoPath = photoPath;
        this.createdAt = createdAt;
    }

    public Integer getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getName() {
        return name;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public Role getRole() {
        return role;
    }

    public String getPhotoPath() {
        return photoPath;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }

    public User withId(Integer newId) {
        return new User(newId, username, name, passwordHash, role, photoPath, createdAt);
    }

    public User withProfile(String newName, String newPasswordHash) {
        return new User(id, username, newName, newPasswordHash, role, photoPath, createdAt);
    }

    public User withRole(Role newRole) {
        return new User(id, username, name, passwordHash, newRole, photoPath, createdAt);
    }

    public User withPhotoPath(String newPhotoPath) {
        return new User(id, username, name, passwordHash, role, newPhotoPath, createdAt);
    }
}
