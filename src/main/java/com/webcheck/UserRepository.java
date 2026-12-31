package com.webcheck;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class UserRepository {
    private final JdbcTemplate jdbc;

    public UserRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<UserRecord> findByLogin(String login) {
        List<UserRecord> rows = jdbc.query(
                "SELECT id,name,email,password_hash,role FROM users WHERE LOWER(email)=LOWER(?) OR LOWER(name)=LOWER(?) LIMIT 1",
                (rs, n) -> new UserRecord(rs.getLong("id"), rs.getString("name"), rs.getString("email"), rs.getString("password_hash"), rs.getString("role")),
                login, login);
        return rows.stream().findFirst();
    }

    public Optional<User> findById(long id) {
        List<User> rows = jdbc.query(
                "SELECT id,name,email,role FROM users WHERE id=?",
                (rs, n) -> new User(rs.getLong("id"), rs.getString("name"), rs.getString("email"), rs.getString("role")), id);
        return rows.stream().findFirst();
    }

    public boolean existsByEmail(String email) {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM users WHERE LOWER(email)=LOWER(?)", Integer.class, email);
        return count != null && count > 0;
    }

    public long create(String name, String email, String passwordHash, String role) {
        jdbc.update("INSERT INTO users(name,email,password_hash,role) VALUES(?,?,?,?)", name, email, passwordHash, role);
        Long id = jdbc.queryForObject("SELECT id FROM users WHERE LOWER(email)=LOWER(?)", Long.class, email);
        return id == null ? 0 : id;
    }

    public void updateProfile(long id, String name, String role) {
        jdbc.update("UPDATE users SET name=?, role=?, updated_at=CURRENT_TIMESTAMP WHERE id=?", name, role, id);
    }

    public record UserRecord(long id, String name, String email, String passwordHash, String role) {}
}
