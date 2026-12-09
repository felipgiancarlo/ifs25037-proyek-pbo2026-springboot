package org.delcom.ifs25037springbootsmartcanteen.adapter.repository;

import org.delcom.ifs25037springbootsmartcanteen.domain.entity.Role;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.User;
import org.delcom.ifs25037springbootsmartcanteen.domain.repository.IUserRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;

import javax.sql.DataSource;
import java.sql.PreparedStatement;
import java.sql.Timestamp;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class JdbcUserRepository implements IUserRepository {
    private static final RowMapper<User> USER_ROW_MAPPER = (rs, rowNum) -> new User(
            rs.getInt("id"),
            rs.getString("username"),
            rs.getString("name"),
            rs.getString("password_hash"),
            Role.valueOf(rs.getString("role")),
            rs.getString("photo_path"),
            rs.getTimestamp("created_at").toLocalDateTime()
    );

    private final JdbcTemplate jdbcTemplate;

    public JdbcUserRepository(DataSource dataSource) {
        this.jdbcTemplate = new JdbcTemplate(dataSource);
    }

    @Override
    public User save(User user) {
        if (user.getId() == null) {
            KeyHolder keyHolder = new GeneratedKeyHolder();
            jdbcTemplate.update(conn -> {
                PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO users (username, name, password_hash, role, photo_path, created_at) VALUES (?, ?, ?, ?, ?, ?)",
                        new String[]{"id"}
                );
                ps.setString(1, user.getUsername());
                ps.setString(2, user.getName());
                ps.setString(3, user.getPasswordHash());
                ps.setString(4, user.getRole().name());
                ps.setString(5, user.getPhotoPath());
                ps.setTimestamp(6, Timestamp.valueOf(user.getCreatedAt()));
                return ps;
            }, keyHolder);
            int id = Objects.requireNonNull(keyHolder.getKey()).intValue();
            return user.withId(id);
        }

        jdbcTemplate.update(
                "UPDATE users SET username = ?, name = ?, password_hash = ?, role = ?, photo_path = ? WHERE id = ?",
                user.getUsername(),
                user.getName(),
                user.getPasswordHash(),
                user.getRole().name(),
                user.getPhotoPath(),
                user.getId()
        );
        return user;
    }

    @Override
    public Optional<User> findById(Integer id) {
        List<User> results = jdbcTemplate.query(
                "SELECT id, username, name, password_hash, role, photo_path, created_at FROM users WHERE id = ?",
                USER_ROW_MAPPER,
                id
        );
        return results.stream().findFirst();
    }

    @Override
    public Optional<User> findByUsername(String username) {
        List<User> results = jdbcTemplate.query(
                "SELECT id, username, name, password_hash, role, photo_path, created_at FROM users WHERE username = ?",
                USER_ROW_MAPPER,
                username
        );
        return results.stream().findFirst();
    }

    @Override
    public boolean existsByUsername(String username) {
        List<Integer> rows = jdbcTemplate.query(
                "SELECT 1 FROM users WHERE username = ?",
                (rs, rowNum) -> rs.getInt(1),
                username
        );
        return !rows.isEmpty();
    }

    @Override
    public List<User> findAll() {
        return jdbcTemplate.query(
                "SELECT id, username, name, password_hash, role, photo_path, created_at FROM users ORDER BY id ASC",
                USER_ROW_MAPPER
        );
    }

    @Override
    public void deleteById(Integer id) {
        jdbcTemplate.update("DELETE FROM users WHERE id = ?", id);
    }
}
