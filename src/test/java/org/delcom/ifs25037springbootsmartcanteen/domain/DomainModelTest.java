package org.delcom.ifs25037springbootsmartcanteen.domain;

import org.delcom.ifs25037springbootsmartcanteen.domain.entity.AiWasteRecommendation;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.FoodCategory;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.MealSession;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.PortionForecast;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.Role;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.SortOption;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.User;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.WasteRecord;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.WasteRiskFilter;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.WasteRiskLevel;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.WasteSummary;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.WeatherCondition;
import org.delcom.ifs25037springbootsmartcanteen.domain.exception.DomainException;
import org.delcom.ifs25037springbootsmartcanteen.domain.exception.EntityNotFoundException;
import org.delcom.ifs25037springbootsmartcanteen.domain.exception.ValidationException;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DomainModelTest {

    @Test
    void testExceptions() {
        DomainException d1 = new DomainException("error");
        DomainException d2 = new DomainException("wrapped", new RuntimeException("cause"));
        EntityNotFoundException enf = new EntityNotFoundException("not found");
        ValidationException ve = new ValidationException("invalid");

        assertEquals("error", d1.getMessage());
        assertEquals("wrapped", d2.getMessage());
        assertNotNull(d2.getCause());
        assertEquals("not found", enf.getMessage());
        assertEquals("invalid", ve.getMessage());
    }

    @Test
    void testPasswordHasher() {
        String hash1 = PasswordHasher.hash("secret123");
        String hash2 = PasswordHasher.hash("secret123");
        assertTrue(hash1.startsWith("pbkdf2_sha256$210000$"));
        assertEquals(4, hash1.split("\\$").length);
        assertNotEquals(hash1, hash2);

        assertTrue(PasswordHasher.verify("secret123", hash1));
        assertFalse(PasswordHasher.verify("wrong", hash1));
        assertFalse(PasswordHasher.verify(null, hash1));
        assertFalse(PasswordHasher.verify("secret123", null));
        assertFalse(PasswordHasher.verify("secret123", "malformed"));
        assertFalse(PasswordHasher.verify("secret123", "sha256$1000$aa==$bb=="));
        assertFalse(PasswordHasher.verify("secret123", "pbkdf2_sha256$0$aa==$bb=="));
        assertFalse(PasswordHasher.verify("secret123", "pbkdf2_sha256$abc$aa==$bb=="));
        assertThrows(IllegalArgumentException.class, () -> PasswordHasher.hash(null));
        assertThrows(IllegalStateException.class,
                () -> PasswordHasher.deriveKey("abc", new byte[]{1, 2}, 1000, "NO_SUCH_ALGO"));
    }

    @Test
    void testEnumsAndRiskLogic() {
        assertEquals("Koordinator Kantin", Role.ADMIN.label());
        assertEquals("Pengelola Stan", Role.USER.label());
        assertEquals("Makanan Berat", FoodCategory.MAKANAN_BERAT.label());
        assertEquals("Sarapan (06:30-10:00)", MealSession.SARAPAN.label());
        assertEquals(0.78, WeatherCondition.HUJAN_DERAS.demandMultiplier());
        assertEquals("Hujan Deras", WeatherCondition.HUJAN_DERAS.label());

        assertEquals(WasteRiskLevel.AMAN, WasteRiskLevel.fromPercentage(0.0));
        assertEquals(WasteRiskLevel.AMAN, WasteRiskLevel.fromPercentage(9.9));
        assertEquals(WasteRiskLevel.WASPADA, WasteRiskLevel.fromPercentage(10.0));
        assertEquals(WasteRiskLevel.WASPADA, WasteRiskLevel.fromPercentage(25.0));
        assertEquals(WasteRiskLevel.TINGGI, WasteRiskLevel.fromPercentage(25.1));
        assertEquals("Risiko Tinggi (> 25%)", WasteRiskLevel.TINGGI.label());

        assertTrue(WasteRiskFilter.ALL.matches(WasteRiskLevel.AMAN));
        assertTrue(WasteRiskFilter.AMAN.matches(WasteRiskLevel.AMAN));
        assertFalse(WasteRiskFilter.AMAN.matches(WasteRiskLevel.TINGGI));
        assertEquals("Semua Risiko", WasteRiskFilter.ALL.label());

        for (SortOption option : SortOption.values()) {
            assertNotNull(option.label());
            assertNotNull(option.comparator());
        }
    }

    @Test
    void testUserEntityAndModifiers() {
        LocalDateTime now = LocalDateTime.now();
        User user = new User(null, "ifs25037", "Stan Del", "hash1", Role.USER, null, now);
        assertFalse(user.isAdmin());

        User saved = user.withId(10);
        assertEquals(10, saved.getId());
        assertEquals("ifs25037", saved.getUsername());
        assertEquals("Stan Del", saved.getName());
        assertEquals("hash1", saved.getPasswordHash());
        assertEquals(Role.USER, saved.getRole());
        assertEquals(now, saved.getCreatedAt());

        User updated = saved.withProfile("Stan Del Baru", "hash2").withRole(Role.ADMIN).withPhotoPath("/uploads/a.png");
        assertTrue(updated.isAdmin());
        assertEquals("Stan Del Baru", updated.getName());
        assertEquals("hash2", updated.getPasswordHash());
        assertEquals("/uploads/a.png", updated.getPhotoPath());
    }

    @Test
    void testWasteRecordMetricsQueryAndRecords() {
        LocalDate today = LocalDate.of(2026, 12, 1);
        LocalDateTime now = LocalDateTime.now();
        WasteRecord r1 = new WasteRecord(
                null, 1, "Nasi Goreng Kampung", FoodCategory.MAKANAN_BERAT,
                MealSession.MAKAN_SIANG, WeatherCondition.HUJAN_DERAS,
                today, 50, 35, 10000L, 38, "Hujan lebat", null, now
        ).withId(7).withProofImagePath("/uploads/proof.png");

        assertEquals(7, r1.getId());
        assertEquals(1, r1.getUserId());
        assertEquals("Nasi Goreng Kampung", r1.getMenuName());
        assertEquals(FoodCategory.MAKANAN_BERAT, r1.getCategory());
        assertEquals(MealSession.MAKAN_SIANG, r1.getMealSession());
        assertEquals(WeatherCondition.HUJAN_DERAS, r1.getWeatherCondition());
        assertEquals(today, r1.getRecordedDate());
        assertEquals(50, r1.getPreparedPortions());
        assertEquals(35, r1.getSoldPortions());
        assertEquals(10000L, r1.getUnitCostRp());
        assertEquals(38, r1.getRecommendedNextPortions());
        assertEquals("Hujan lebat", r1.getNotes());
        assertEquals("/uploads/proof.png", r1.getProofImagePath());
        assertEquals(now, r1.getCreatedAt());

        assertEquals(15, r1.leftoverPortions());
        assertEquals(30.0, r1.wastePercentage(), 0.001);
        assertEquals(150000L, r1.estimatedLossRp());
        assertEquals(WasteRiskLevel.TINGGI, r1.riskLevel());

        assertTrue(r1.matchesQuery(null));
        assertTrue(r1.matchesQuery("  "));
        assertTrue(r1.matchesQuery("goreng"));
        assertTrue(r1.matchesQuery("makanan berat"));
        assertTrue(r1.matchesQuery("makan siang"));
        assertTrue(r1.matchesQuery("hujan deras"));
        assertTrue(r1.matchesQuery("lebat"));
        assertFalse(r1.matchesQuery("minuman dingin"));

        WasteRecord noNotes = new WasteRecord(
                8, 1, "Teh Manis", FoodCategory.MINUMAN,
                MealSession.SARAPAN, WeatherCondition.NORMAL,
                today, 20, 19, 3000L, 20, null, null, now
        );
        assertFalse(noNotes.matchesQuery("kopi"));

        List<WasteRecord> sorted = List.of(r1, noNotes).stream()
                .sorted(SortOption.HIGHEST_LOSS.comparator())
                .toList();
        assertEquals(7, sorted.get(0).getId());
        assertEquals(8, List.of(r1, noNotes).stream().sorted(SortOption.HIGHEST_WASTE_PERCENT.comparator()).toList().get(1).getId());
        assertEquals(7, List.of(r1, noNotes).stream().sorted(SortOption.MENU_NAME.comparator()).toList().get(0).getId());

        WasteSummary summary = new WasteSummary(2, 70, 54, 16, 22.8, 153000L, 1, "Nasi Goreng Kampung");
        PortionForecast forecast = new PortionForecast("Teh Manis", MealSession.SARAPAN, WeatherCondition.NORMAL, 1, 19.0, 5.0, 20, 1, 0L, "OK");
        AiWasteRecommendation aiRec = new AiWasteRecommendation("Teh Manis", FoodCategory.MINUMAN, MealSession.SARAPAN, WeatherCondition.NORMAL, 20, 5.0, 3000L, "Masak bertahap");
        assertEquals(2, summary.totalRecords());
        assertEquals(20, forecast.recommendedPortions());
        assertEquals("Teh Manis", aiRec.menuName());
    }
}
