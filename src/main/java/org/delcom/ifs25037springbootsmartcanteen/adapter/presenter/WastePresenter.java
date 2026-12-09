package org.delcom.ifs25037springbootsmartcanteen.adapter.presenter;

import org.delcom.ifs25037springbootsmartcanteen.domain.entity.WasteRiskLevel;

import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class WastePresenter {
    private static final Locale ID_LOCALE = Locale.forLanguageTag("id-ID");
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd MMM yyyy", ID_LOCALE);

    public String formatRupiah(long amount) {
        return String.format(Locale.US, "Rp %,.2f", (double) amount);
    }

    public String formatPercent(double percentage) {
        return String.format(ID_LOCALE, "%.1f%%", percentage);
    }

    public String formatPortions(int portions) {
        return portions + " porsi";
    }

    public String formatDate(LocalDate date) {
        if (date == null) {
            return "-";
        }
        return DATE_FORMATTER.format(date);
    }

    public String riskBadgeClass(WasteRiskLevel level) {
        return switch (level) {
            case AMAN -> "badge-risk-aman";
            case WASPADA -> "badge-risk-waspada";
            case TINGGI -> "badge-risk-tinggi";
        };
    }

    public String csvFileName(LocalDate today) {
        return "smartcanteen-waste-report-" + today + ".csv";
    }
}
