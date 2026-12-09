package org.delcom.ifs25037springbootsmartcanteen.adapter;

import org.delcom.ifs25037springbootsmartcanteen.adapter.repository.JdbcUserRepository;
import org.delcom.ifs25037springbootsmartcanteen.adapter.repository.JdbcWasteRecordRepository;
import org.delcom.ifs25037springbootsmartcanteen.adapter.repository.SchemaInitializer;
import org.delcom.ifs25037springbootsmartcanteen.adapter.repository.UserRepository;
import org.delcom.ifs25037springbootsmartcanteen.adapter.repository.WasteRecordRepository;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.FoodCategory;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.MealSession;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.Role;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.User;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.WasteRecord;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.WeatherCondition;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JdbcRepositoryTest {
    private JdbcUserRepository jdbcUserRepo;
    private JdbcWasteRecordRepository jdbcWasteRepo;

    @BeforeEach
    void setUp() {
        DriverManagerDataSource ds = new DriverManagerDataSource(
                "jdbc:h2:mem:smartcanteen_repo_" + System.nanoTime() + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
                "sa",
                ""
        );
        ds.setDriverClassName("org.h2.Driver");
        SchemaInitializer.initialize(ds);
        jdbcUserRepo = new JdbcUserRepository(ds);
        jdbcWasteRepo = new JdbcWasteRecordRepository(ds);
    }

    @Test
    void testJdbcUserRepositoryCrud() {
        assertFalse(jdbcUserRepo.existsByUsername("ifs25037"));
        assertTrue(jdbcUserRepo.findByUsername("ifs25037").isEmpty());
        assertTrue(jdbcUserRepo.findById(999).isEmpty());

        User saved = jdbcUserRepo.save(new User(
                null, "ifs25037", "Stan Del", "hash", Role.USER, null, LocalDateTime.now()
        ));
        assertNotNull(saved.getId());
        assertTrue(jdbcUserRepo.existsByUsername("ifs25037"));
        assertTrue(jdbcUserRepo.findById(saved.getId()).isPresent());
        assertTrue(jdbcUserRepo.findByUsername("ifs25037").isPresent());

        User updated = jdbcUserRepo.save(saved.withProfile("Stan Updated", "hash2").withPhotoPath("/uploads/p.png"));
        assertEquals("Stan Updated", jdbcUserRepo.findById(updated.getId()).orElseThrow().getName());
        assertEquals(1, jdbcUserRepo.findAll().size());

        jdbcUserRepo.deleteById(updated.getId());
        assertTrue(jdbcUserRepo.findAll().isEmpty());
    }

    @Test
    void testJdbcWasteRecordRepositoryCrud() {
        User owner = jdbcUserRepo.save(new User(
                null, "ifs25037", "Stan Del", "hash", Role.USER, null, LocalDateTime.now()
        ));
        assertTrue(jdbcWasteRepo.findById(100).isEmpty());

        WasteRecord created = jdbcWasteRepo.save(new WasteRecord(
                null, owner.getId(), "Nasi Kuning", FoodCategory.MAKANAN_BERAT,
                MealSession.SARAPAN, WeatherCondition.NORMAL, LocalDate.of(2026, 12, 1),
                40, 34, 8000L, 36, "Catatan awal", "/uploads/proof1.png", LocalDateTime.now()
        ));
        assertNotNull(created.getId());
        assertEquals(1, jdbcWasteRepo.findByUserId(owner.getId()).size());
        assertEquals(1, jdbcWasteRepo.findAll().size());

        WasteRecord updated = new WasteRecord(
                created.getId(), owner.getId(), "Nasi Kuning Spesial", FoodCategory.MAKANAN_BERAT,
                MealSession.SARAPAN, WeatherCondition.CERAH_RAMAI, LocalDate.of(2026, 12, 1),
                45, 42, 8500L, 44, "Laris manis", "/uploads/proof2.png", created.getCreatedAt()
        );
        jdbcWasteRepo.save(updated);

        WasteRecord fetched = jdbcWasteRepo.findById(created.getId()).orElseThrow();
        assertEquals("Nasi Kuning Spesial", fetched.getMenuName());
        assertEquals(42, fetched.getSoldPortions());

        jdbcWasteRepo.deleteById(created.getId());
        assertTrue(jdbcWasteRepo.findByUserId(owner.getId()).isEmpty());
    }

    @Test
    void testInMemoryRepositoryUpdateAndDelete() {
        UserRepository memUsers = new UserRepository();
        User u = memUsers.save(new User(null, "u1", "User 1", "h", Role.USER, null, LocalDateTime.now()));
        User u2 = memUsers.save(u.withProfile("User 1 Edit", "h2"));
        assertEquals("User 1 Edit", memUsers.findById(u2.getId()).orElseThrow().getName());
        assertEquals(1, memUsers.findAll().size());
        assertFalse(memUsers.existsByUsername("other"));
        assertTrue(memUsers.findByUsername("other").isEmpty());
        memUsers.deleteById(u2.getId());
        assertTrue(memUsers.findAll().isEmpty());

        WasteRecordRepository memWaste = new WasteRecordRepository();
        WasteRecord r = memWaste.save(new WasteRecord(
                null, 1, "Bakwan", FoodCategory.SNACK, MealSession.SARAPAN, WeatherCondition.NORMAL,
                LocalDate.of(2026, 12, 1), 20, 18, 2000L, 19, "", null, LocalDateTime.now()
        ));
        memWaste.save(new WasteRecord(
                null, 2, "Teh", FoodCategory.MINUMAN, MealSession.SARAPAN, WeatherCondition.NORMAL,
                LocalDate.of(2026, 12, 1), 20, 18, 2000L, 19, "", null, LocalDateTime.now()
        ));
        memWaste.save(r.withProofImagePath("/uploads/bakwan.png"));
        List<WasteRecord> user1Records = memWaste.findByUserId(1);
        assertEquals(1, user1Records.size());
        memWaste.deleteById(r.getId());
        assertEquals(0, memWaste.findByUserId(1).size());
    }
}
