package org.delcom.ifs25037springbootsmartcanteen.adapter.repository;

import org.delcom.ifs25037springbootsmartcanteen.domain.entity.FoodCategory;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.MealSession;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.WasteRecord;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.WeatherCondition;
import org.delcom.ifs25037springbootsmartcanteen.domain.repository.IWasteRecordRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;

import javax.sql.DataSource;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.Timestamp;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class JdbcWasteRecordRepository implements IWasteRecordRepository {
    private static final String BASE_SELECT = """
            SELECT id, user_id, menu_name, category, meal_session, weather_condition,
                   recorded_date, prepared_portions, sold_portions, unit_cost_rp,
                   recommended_next_portions, notes, proof_image_path, created_at
            FROM waste_records
            """;

    private static final RowMapper<WasteRecord> ROW_MAPPER = (rs, rowNum) -> new WasteRecord(
            rs.getInt("id"),
            rs.getInt("user_id"),
            rs.getString("menu_name"),
            FoodCategory.valueOf(rs.getString("category")),
            MealSession.valueOf(rs.getString("meal_session")),
            WeatherCondition.valueOf(rs.getString("weather_condition")),
            rs.getDate("recorded_date").toLocalDate(),
            rs.getInt("prepared_portions"),
            rs.getInt("sold_portions"),
            rs.getLong("unit_cost_rp"),
            rs.getInt("recommended_next_portions"),
            rs.getString("notes"),
            rs.getString("proof_image_path"),
            rs.getTimestamp("created_at").toLocalDateTime()
    );

    private final JdbcTemplate jdbcTemplate;

    public JdbcWasteRecordRepository(DataSource dataSource) {
        this.jdbcTemplate = new JdbcTemplate(dataSource);
    }

    @Override
    public WasteRecord save(WasteRecord record) {
        if (record.getId() == null) {
            KeyHolder keyHolder = new GeneratedKeyHolder();
            jdbcTemplate.update(conn -> {
                PreparedStatement ps = conn.prepareStatement("""
                        INSERT INTO waste_records (
                            user_id, menu_name, category, meal_session, weather_condition,
                            recorded_date, prepared_portions, sold_portions, unit_cost_rp,
                            recommended_next_portions, notes, proof_image_path, created_at
                        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                        """, new String[]{"id"});
                ps.setInt(1, record.getUserId());
                ps.setString(2, record.getMenuName());
                ps.setString(3, record.getCategory().name());
                ps.setString(4, record.getMealSession().name());
                ps.setString(5, record.getWeatherCondition().name());
                ps.setDate(6, Date.valueOf(record.getRecordedDate()));
                ps.setInt(7, record.getPreparedPortions());
                ps.setInt(8, record.getSoldPortions());
                ps.setLong(9, record.getUnitCostRp());
                ps.setInt(10, record.getRecommendedNextPortions());
                ps.setString(11, record.getNotes());
                ps.setString(12, record.getProofImagePath());
                ps.setTimestamp(13, Timestamp.valueOf(record.getCreatedAt()));
                return ps;
            }, keyHolder);
            int id = Objects.requireNonNull(keyHolder.getKey()).intValue();
            return record.withId(id);
        }

        jdbcTemplate.update("""
                UPDATE waste_records SET
                    menu_name = ?, category = ?, meal_session = ?, weather_condition = ?,
                    recorded_date = ?, prepared_portions = ?, sold_portions = ?, unit_cost_rp = ?,
                    recommended_next_portions = ?, notes = ?, proof_image_path = ?
                WHERE id = ?
                """,
                record.getMenuName(),
                record.getCategory().name(),
                record.getMealSession().name(),
                record.getWeatherCondition().name(),
                Date.valueOf(record.getRecordedDate()),
                record.getPreparedPortions(),
                record.getSoldPortions(),
                record.getUnitCostRp(),
                record.getRecommendedNextPortions(),
                record.getNotes(),
                record.getProofImagePath(),
                record.getId()
        );
        return record;
    }

    @Override
    public Optional<WasteRecord> findById(Integer id) {
        List<WasteRecord> results = jdbcTemplate.query(BASE_SELECT + " WHERE id = ?", ROW_MAPPER, id);
        return results.stream().findFirst();
    }

    @Override
    public List<WasteRecord> findByUserId(Integer userId) {
        return jdbcTemplate.query(BASE_SELECT + " WHERE user_id = ? ORDER BY recorded_date DESC, id DESC", ROW_MAPPER, userId);
    }

    @Override
    public List<WasteRecord> findAll() {
        return jdbcTemplate.query(BASE_SELECT + " ORDER BY recorded_date DESC, id DESC", ROW_MAPPER);
    }

    @Override
    public void deleteById(Integer id) {
        jdbcTemplate.update("DELETE FROM waste_records WHERE id = ?", id);
    }
}
