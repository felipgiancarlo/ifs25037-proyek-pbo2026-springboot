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

    private static final String INSERT_SQL = """
            INSERT INTO waste_records (
                user_id, menu_name, category, meal_session, weather_condition,
                recorded_date, prepared_portions, sold_portions, unit_cost_rp,
                recommended_next_portions, notes, proof_image_path, created_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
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
    public WasteRecord save(WasteRecord wasteRecord) {
        if (wasteRecord.getId() == null) {
            KeyHolder keyHolder = new GeneratedKeyHolder();
            jdbcTemplate.update(conn -> {
                PreparedStatement ps = conn.prepareStatement(INSERT_SQL, new String[]{"id"});
                ps.setInt(1, wasteRecord.getUserId());
                ps.setString(2, wasteRecord.getMenuName());
                ps.setString(3, wasteRecord.getCategory().name());
                ps.setString(4, wasteRecord.getMealSession().name());
                ps.setString(5, wasteRecord.getWeatherCondition().name());
                ps.setDate(6, Date.valueOf(wasteRecord.getRecordedDate()));
                ps.setInt(7, wasteRecord.getPreparedPortions());
                ps.setInt(8, wasteRecord.getSoldPortions());
                ps.setLong(9, wasteRecord.getUnitCostRp());
                ps.setInt(10, wasteRecord.getRecommendedNextPortions());
                ps.setString(11, wasteRecord.getNotes());
                ps.setString(12, wasteRecord.getProofImagePath());
                ps.setTimestamp(13, Timestamp.valueOf(wasteRecord.getCreatedAt()));
                return ps;
            }, keyHolder);
            int id = Objects.requireNonNull(keyHolder.getKey()).intValue();
            return wasteRecord.withId(id);
        }

        jdbcTemplate.update("""
                UPDATE waste_records SET
                    menu_name = ?, category = ?, meal_session = ?, weather_condition = ?,
                    recorded_date = ?, prepared_portions = ?, sold_portions = ?, unit_cost_rp = ?,
                    recommended_next_portions = ?, notes = ?, proof_image_path = ?
                WHERE id = ?
                """,
                wasteRecord.getMenuName(),
                wasteRecord.getCategory().name(),
                wasteRecord.getMealSession().name(),
                wasteRecord.getWeatherCondition().name(),
                Date.valueOf(wasteRecord.getRecordedDate()),
                wasteRecord.getPreparedPortions(),
                wasteRecord.getSoldPortions(),
                wasteRecord.getUnitCostRp(),
                wasteRecord.getRecommendedNextPortions(),
                wasteRecord.getNotes(),
                wasteRecord.getProofImagePath(),
                wasteRecord.getId()
        );
        return wasteRecord;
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
