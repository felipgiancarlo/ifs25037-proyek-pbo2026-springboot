package org.delcom.ifs25037springbootsmartcanteen.usecase;

import org.delcom.ifs25037springbootsmartcanteen.domain.entity.FoodCategory;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.MealSession;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.PortionForecast;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.SortOption;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.WasteRecord;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.WasteRiskFilter;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.WasteRiskLevel;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.WasteSummary;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.WeatherCondition;
import org.delcom.ifs25037springbootsmartcanteen.domain.exception.EntityNotFoundException;
import org.delcom.ifs25037springbootsmartcanteen.domain.exception.ValidationException;
import org.delcom.ifs25037springbootsmartcanteen.domain.repository.IWasteRecordRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.IntStream;

public class WasteUseCase {
    private final IWasteRecordRepository wasteRecordRepository;

    public WasteUseCase(IWasteRecordRepository wasteRecordRepository) {
        this.wasteRecordRepository = wasteRecordRepository;
    }

    @SuppressWarnings("java:S107") // parameter memetakan 1:1 ke field formulir; API use case dipertahankan stabil
    public WasteRecord createRecord(
            Integer userId,
            String menuName,
            FoodCategory category,
            MealSession mealSession,
            WeatherCondition weatherCondition,
            LocalDate recordedDate,
            int preparedPortions,
            int soldPortions,
            long unitCostRp,
            String notes,
            String proofImagePath
    ) throws ValidationException {
        validateIdentity(userId, menuName);
        validateSelections(category, mealSession, weatherCondition, recordedDate);
        validatePortions(preparedPortions, soldPortions, unitCostRp);

        String trimmedMenu = menuName.trim();
        int recommendedNext = calculateNextRecommendation(userId, trimmedMenu, mealSession, weatherCondition, soldPortions, null);

        WasteRecord newRecord = new WasteRecord(
                null,
                userId,
                trimmedMenu,
                category,
                mealSession,
                weatherCondition,
                recordedDate,
                preparedPortions,
                soldPortions,
                unitCostRp,
                recommendedNext,
                normalizeNotes(notes),
                normalizeImagePath(proofImagePath),
                LocalDateTime.now()
        );
        return wasteRecordRepository.save(newRecord);
    }

    @SuppressWarnings("java:S107") // parameter memetakan 1:1 ke field formulir; API use case dipertahankan stabil
    public WasteRecord updateRecord(
            Integer userId,
            Integer recordId,
            String menuName,
            FoodCategory category,
            MealSession mealSession,
            WeatherCondition weatherCondition,
            LocalDate recordedDate,
            int preparedPortions,
            int soldPortions,
            long unitCostRp,
            String notes,
            String proofImagePath
    ) throws ValidationException, EntityNotFoundException {
        WasteRecord existing = getOwnedRecord(userId, recordId);
        validateIdentity(userId, menuName);
        validateSelections(category, mealSession, weatherCondition, recordedDate);
        validatePortions(preparedPortions, soldPortions, unitCostRp);

        String trimmedMenu = menuName.trim();
        int recommendedNext = calculateNextRecommendation(userId, trimmedMenu, mealSession, weatherCondition, soldPortions, recordId);
        String resolvedProof = proofImagePath != null ? normalizeImagePath(proofImagePath) : existing.getProofImagePath();

        WasteRecord updated = new WasteRecord(
                existing.getId(),
                existing.getUserId(),
                trimmedMenu,
                category,
                mealSession,
                weatherCondition,
                recordedDate,
                preparedPortions,
                soldPortions,
                unitCostRp,
                recommendedNext,
                normalizeNotes(notes),
                resolvedProof,
                existing.getCreatedAt()
        );
        return wasteRecordRepository.save(updated);
    }

    public void deleteRecord(Integer userId, Integer recordId) throws EntityNotFoundException {
        getOwnedRecord(userId, recordId);
        wasteRecordRepository.deleteById(recordId);
    }

    public WasteRecord getOwnedRecord(Integer userId, Integer recordId) throws EntityNotFoundException {
        WasteRecord found = wasteRecordRepository.findById(recordId)
                .orElseThrow(() -> new EntityNotFoundException("Catatan sisa makanan tidak ditemukan"));
        if (!found.getUserId().equals(userId)) {
            throw new EntityNotFoundException("Catatan sisa makanan tidak ditemukan");
        }
        return found;
    }

    public List<WasteRecord> listRecords(
            Integer userId,
            String searchQuery,
            FoodCategory categoryFilter,
            MealSession sessionFilter,
            WasteRiskFilter riskFilter,
            SortOption sortOption
    ) {
        SortOption resolvedSort = sortOption == null ? SortOption.NEWEST_FIRST : sortOption;
        WasteRiskFilter resolvedRisk = riskFilter == null ? WasteRiskFilter.ALL : riskFilter;

        return wasteRecordRepository.findByUserId(userId).stream()
                .filter(r -> r.matchesQuery(searchQuery))
                .filter(r -> categoryFilter == null || r.getCategory() == categoryFilter)
                .filter(r -> sessionFilter == null || r.getMealSession() == sessionFilter)
                .filter(r -> resolvedRisk.matches(r.riskLevel()))
                .sorted(resolvedSort.comparator())
                .toList();
    }

    public WasteSummary summarize(List<WasteRecord> records) {
        if (records == null || records.isEmpty()) {
            return new WasteSummary(0, 0, 0, 0, 0.0, 0L, 0, "-");
        }

        int totalPrepared = records.stream().mapToInt(WasteRecord::getPreparedPortions).sum();
        int totalSold = 0;
        int totalLeftover = 0;
        long totalLoss = 0L;
        int highRiskCount = 0;
        Map<String, Integer> leftoverByMenu = new HashMap<>();

        for (WasteRecord wasteRecord : records) {
            totalSold += wasteRecord.getSoldPortions();
            int leftover = wasteRecord.leftoverPortions();
            totalLeftover += leftover;
            totalLoss += wasteRecord.estimatedLossRp();
            if (wasteRecord.riskLevel() == WasteRiskLevel.TINGGI) {
                highRiskCount++;
            }
            leftoverByMenu.merge(wasteRecord.getMenuName(), leftover, Integer::sum);
        }

        double avgWastePct = (totalLeftover * 100.0) / totalPrepared;
        String topWastefulMenu = leftoverByMenu.entrySet().stream()
                .max(Map.Entry.<String, Integer>comparingByValue()
                        .thenComparing(Map.Entry.comparingByKey(Comparator.reverseOrder())))
                .map(Map.Entry::getKey)
                .orElse("-");

        return new WasteSummary(
                records.size(),
                totalPrepared,
                totalSold,
                totalLeftover,
                avgWastePct,
                totalLoss,
                highRiskCount,
                topWastefulMenu
        );
    }

    public PortionForecast forecastNextPrep(
            Integer userId,
            String menuName,
            MealSession targetSession,
            WeatherCondition targetWeather
    ) throws ValidationException {
        if (menuName == null || menuName.isBlank()) {
            throw new ValidationException("Nama menu wajib diisi untuk prediksi");
        }
        if (targetSession == null || targetWeather == null) {
            throw new ValidationException("Sesi makan dan kondisi cuaca wajib dipilih");
        }

        String normalizedMenu = menuName.trim();
        List<WasteRecord> matching = wasteRecordRepository.findByUserId(userId).stream()
                .filter(r -> r.getMenuName().equalsIgnoreCase(normalizedMenu))
                .sorted(SortOption.NEWEST_FIRST.comparator())
                .toList();

        if (matching.isEmpty()) {
            int baseline = Math.max(1, (int) Math.round(30 * targetWeather.demandMultiplier()));
            return new PortionForecast(
                    normalizedMenu,
                    targetSession,
                    targetWeather,
                    0,
                    0.0,
                    0.0,
                    baseline,
                    0,
                    0L,
                    "Belum ada data historis untuk menu ini. Menggunakan estimasi awal 30 porsi disesuaikan faktor "
                            + targetWeather.label() + "."
            );
        }

        int n = matching.size();
        double totalWeight = IntStream.range(0, n)
                .mapToDouble(i -> forecastWeight(matching, i, targetSession))
                .reduce(0.0, Double::sum);
        double weightedDemandSum = IntStream.range(0, n)
                .mapToDouble(i -> forecastWeight(matching, i, targetSession) * normalizedSold(matching.get(i)))
                .reduce(0.0, Double::sum);
        int sumPrepared = matching.stream().mapToInt(WasteRecord::getPreparedPortions).sum();
        int sumSold = matching.stream().mapToInt(WasteRecord::getSoldPortions).sum();

        double baselineDemand = weightedDemandSum / totalWeight;
        double adjustedDemand = baselineDemand * targetWeather.demandMultiplier();
        int recommendedPortions = Math.max(1, (int) Math.round(adjustedDemand * 1.05));
        int expectedLeftover = Math.max(0, recommendedPortions - (int) Math.round(adjustedDemand));

        double avgSold = (double) sumSold / n;
        double avgWastePct = ((sumPrepared - sumSold) * 100.0) / sumPrepared;

        WasteRecord latest = matching.get(0);
        int portionReduction = Math.max(0, latest.getPreparedPortions() - recommendedPortions);
        long estimatedSavingsRp = portionReduction * latest.getUnitCostRp();

        String rationale = String.format(
                Locale.ROOT,
                "Dihitung dari %d catatan historis (rata-rata terjual %.1f porsi, sisa %.1f%%) dengan penyesuaian faktor %s (x%.2f) dan buffer layanan 5%%.",
                n, avgSold, avgWastePct, targetWeather.label(), targetWeather.demandMultiplier()
        );

        return new PortionForecast(
                normalizedMenu,
                targetSession,
                targetWeather,
                n,
                avgSold,
                avgWastePct,
                recommendedPortions,
                expectedLeftover,
                estimatedSavingsRp,
                rationale
        );
    }

    public String exportCsv(List<WasteRecord> records) {
        StringBuilder sb = new StringBuilder();
        sb.append("Tanggal,Menu,Kategori,Sesi,Cuaca,Dimasak,Terjual,Sisa,Persen_Sisa,Risiko,HPP_Rp,Kerugian_Rp,Target_Besok,Catatan\n");
        if (records != null) {
            for (WasteRecord r : records) {
                sb.append(r.getRecordedDate()).append(',')
                        .append(escapeCsv(r.getMenuName())).append(',')
                        .append(escapeCsv(r.getCategory().label())).append(',')
                        .append(escapeCsv(r.getMealSession().label())).append(',')
                        .append(escapeCsv(r.getWeatherCondition().label())).append(',')
                        .append(r.getPreparedPortions()).append(',')
                        .append(r.getSoldPortions()).append(',')
                        .append(r.leftoverPortions()).append(',')
                        .append(String.format(Locale.ROOT, "%.1f", r.wastePercentage())).append(',')
                        .append(escapeCsv(r.riskLevel().label())).append(',')
                        .append(r.getUnitCostRp()).append(',')
                        .append(r.estimatedLossRp()).append(',')
                        .append(r.getRecommendedNextPortions()).append(',')
                        .append(escapeCsv(r.getNotes() == null ? "" : r.getNotes()))
                        .append('\n');
            }
        }
        return sb.toString();
    }

    private int calculateNextRecommendation(
            Integer userId,
            String menuName,
            MealSession mealSession,
            WeatherCondition weatherCondition,
            int currentSoldPortions,
            Integer excludeRecordId
    ) {
        List<WasteRecord> history = wasteRecordRepository.findByUserId(userId).stream()
                .filter(r -> r.getMenuName().equalsIgnoreCase(menuName))
                .filter(r -> excludeRecordId == null || !r.getId().equals(excludeRecordId))
                .sorted(SortOption.NEWEST_FIRST.comparator())
                .toList();

        double currentNormalized = currentSoldPortions / weatherCondition.demandMultiplier();
        double weightedSum = currentNormalized * 2.0;
        double totalWeight = 2.0;

        for (int i = 0; i < history.size(); i++) {
            WasteRecord past = history.get(i);
            double weight = (history.size() - i) * (past.getMealSession() == mealSession ? 1.25 : 1.0);
            weightedSum += weight * (past.getSoldPortions() / past.getWeatherCondition().demandMultiplier());
            totalWeight += weight;
        }

        double adjusted = (weightedSum / totalWeight) * weatherCondition.demandMultiplier();
        return Math.max(1, (int) Math.round(adjusted * 1.05));
    }

    private static double forecastWeight(List<WasteRecord> matching, int index, MealSession targetSession) {
        double recencyWeight = (double) matching.size() - index;
        double sessionMultiplier = matching.get(index).getMealSession() == targetSession ? 1.5 : 1.0;
        return recencyWeight * sessionMultiplier;
    }

    private static double normalizedSold(WasteRecord wasteRecord) {
        return wasteRecord.getSoldPortions() / wasteRecord.getWeatherCondition().demandMultiplier();
    }

    private void validateIdentity(Integer userId, String menuName) throws ValidationException {
        if (userId == null) {
            throw new ValidationException("User ID wajib diisi");
        }
        if (menuName == null || menuName.isBlank()) {
            throw new ValidationException("Nama menu wajib diisi");
        }
    }

    private void validateSelections(
            FoodCategory category,
            MealSession mealSession,
            WeatherCondition weatherCondition,
            LocalDate recordedDate
    ) throws ValidationException {
        if (category == null || mealSession == null || weatherCondition == null) {
            throw new ValidationException("Kategori, sesi makan, dan kondisi cuaca wajib dipilih");
        }
        if (recordedDate == null) {
            throw new ValidationException("Tanggal pencatatan wajib diisi");
        }
    }

    private void validatePortions(int preparedPortions, int soldPortions, long unitCostRp) throws ValidationException {
        if (preparedPortions <= 0) {
            throw new ValidationException("Jumlah porsi dimasak harus lebih dari 0");
        }
        if (soldPortions < 0) {
            throw new ValidationException("Jumlah porsi terjual tidak boleh negatif");
        }
        if (soldPortions > preparedPortions) {
            throw new ValidationException("Porsi terjual tidak boleh melebihi porsi dimasak");
        }
        if (unitCostRp < 0) {
            throw new ValidationException("HPP per porsi tidak boleh negatif");
        }
    }

    private String normalizeNotes(String notes) {
        if (notes == null || notes.isBlank()) {
            return "";
        }
        return notes.trim();
    }

    private String normalizeImagePath(String imagePath) {
        if (imagePath == null || imagePath.isBlank()) {
            return null;
        }
        return imagePath.trim();
    }

    private String escapeCsv(String value) {
        String sanitized = value;
        if (!sanitized.isEmpty() && "=+-@\t\r".indexOf(sanitized.charAt(0)) >= 0) {
            sanitized = "'" + sanitized;
        }
        String escaped = sanitized.replace("\"", "\"\"");
        return "\"" + escaped + "\"";
    }
}
