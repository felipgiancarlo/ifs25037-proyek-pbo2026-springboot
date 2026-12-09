package org.delcom.ifs25037springbootsmartcanteen.framework.view;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25037springbootsmartcanteen.adapter.presenter.WastePresenter;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.MealSession;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.PortionForecast;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.User;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.WeatherCondition;
import org.delcom.ifs25037springbootsmartcanteen.domain.exception.DomainException;
import org.delcom.ifs25037springbootsmartcanteen.domain.repository.IUserRepository;
import org.delcom.ifs25037springbootsmartcanteen.framework.auth.AuthSession;
import org.delcom.ifs25037springbootsmartcanteen.usecase.WasteAiUseCase;
import org.delcom.ifs25037springbootsmartcanteen.usecase.WasteUseCase;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;

@Route(value = "prediction", layout = MainLayout.class)
@PageTitle("Prediksi & Analisis AI | SmartCanteen")
public class PredictionView extends VerticalLayout implements BeforeEnterObserver {
    private final IUserRepository userRepository;
    private final WasteUseCase wasteUseCase;
    private final WasteAiUseCase wasteAiUseCase;
    private final WastePresenter presenter;

    private User currentUser;
    private final TextField menuField = new TextField("Nama Menu");
    private final ComboBox<MealSession> sessionField = new ComboBox<>("Sesi Target Besok", MealSession.values());
    private final ComboBox<WeatherCondition> weatherField = new ComboBox<>("Kondisi / Cuaca Besok", WeatherCondition.values());
    private final Div forecastOutput = new Div();
    private final Div aiInsightsOutput = new Div();

    public PredictionView(
            IUserRepository userRepository,
            WasteUseCase wasteUseCase,
            WasteAiUseCase wasteAiUseCase,
            WastePresenter presenter
    ) {
        this.userRepository = userRepository;
        this.wasteUseCase = wasteUseCase;
        this.wasteAiUseCase = wasteAiUseCase;
        this.presenter = presenter;

        setSizeFull();
        setPadding(true);
        setSpacing(true);
        getStyle().set("max-width", "1440px").set("margin", "0 auto");

        menuField.setWidthFull();
        menuField.setPlaceholder("Contoh: Nasi Ayam Geprek");
        sessionField.setItemLabelGenerator(MealSession::label);
        sessionField.setValue(MealSession.MAKAN_SIANG);
        sessionField.setWidthFull();
        weatherField.setItemLabelGenerator(WeatherCondition::label);
        weatherField.setValue(WeatherCondition.NORMAL);
        weatherField.setWidthFull();

        forecastOutput.addClassName("sc-ai-insight-box");
        forecastOutput.setWidthFull();
        forecastOutput.setText("Masukkan nama menu lalu tekan 'Hitung Prediksi Porsi' untuk melihat rekomendasi kuantitas masak.");

        Button calcBtn = new Button("Hitung Prediksi Porsi", VaadinIcon.CALC.create(), e -> runForecast());
        calcBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        HorizontalLayout inputs = new HorizontalLayout(menuField, sessionField, weatherField);
        inputs.setWidthFull();

        VerticalLayout forecastCard = PageCard.create(
                "Kalkulator Prediksi Kuantitas Masak Besok",
                "Menghitung rekomendasi porsi optimal berbasis Weighted Moving Average histori penjualan & cuaca.",
                inputs,
                calcBtn,
                forecastOutput
        );

        ProgressBar aiProgress = new ProgressBar();
        aiProgress.setIndeterminate(true);
        aiProgress.setVisible(false);

        aiInsightsOutput.addClassName("sc-ai-insight-box");
        aiInsightsOutput.setWidthFull();
        aiInsightsOutput.setText("Tekan tombol di bawah untuk meminta Delcom AI menganalisis pola sisa makanan historis Anda.");

        Button analyzeBtn = new Button("Analisis Pola Waste dengan AI Delcom", VaadinIcon.MAGIC.create());
        analyzeBtn.addThemeVariants(ButtonVariant.LUMO_CONTRAST);
        analyzeBtn.addClickListener(e -> {
            aiProgress.setVisible(true);
            analyzeBtn.setEnabled(false);
            UI ui = UI.getCurrent();
            CompletableFuture.runAsync(() -> {
                try {
                    String insight = wasteAiUseCase.analyzeHistoricalWaste(currentUser.getId());
                    ui.access(() -> {
                        aiInsightsOutput.setText(insight);
                        aiProgress.setVisible(false);
                        analyzeBtn.setEnabled(true);
                    });
                } catch (DomainException ex) {
                    ui.access(() -> {
                        aiProgress.setVisible(false);
                        analyzeBtn.setEnabled(true);
                        Notification.show(ex.getMessage(), 3500, Notification.Position.TOP_END)
                                .addThemeVariants(NotificationVariant.LUMO_ERROR);
                    });
                }
            });
        });

        VerticalLayout aiCard = PageCard.create(
                "AI Waste Reduction Advisor (Delcom API)",
                "Rekomendasi strategi operasional untuk menekan kerugian sisa makanan.",
                analyzeBtn,
                aiProgress,
                aiInsightsOutput
        );

        add(forecastCard, aiCard);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        Optional<User> userOpt = AuthSession.currentUser(userRepository);
        if (userOpt.isEmpty()) {
            event.forwardTo("login");
            return;
        }
        this.currentUser = userOpt.get();
    }

    private void runForecast() {
        try {
            PortionForecast forecast = wasteUseCase.forecastNextPrep(
                    currentUser.getId(),
                    menuField.getValue(),
                    sessionField.getValue(),
                    weatherField.getValue()
            );
            forecastOutput.setText(
                    "Target Masak Optimal: " + presenter.formatPortions(forecast.recommendedPortions()) + "\n"
                            + "Rata-rata Terjual: " + String.format("%.1f porsi", forecast.historicalAvgSold())
                            + " | Rata-rata Waste: " + presenter.formatPercent(forecast.historicalAvgWastePct()) + "\n"
                            + "Estimasi Sisa Besok: " + presenter.formatPortions(forecast.expectedLeftoverPortions())
                            + " | Potensi Penghematan: " + presenter.formatRupiah(forecast.estimatedSavingsRp()) + "\n\n"
                            + forecast.rationale()
            );
        } catch (DomainException ex) {
            Notification.show(ex.getMessage(), 3500, Notification.Position.TOP_END)
                    .addThemeVariants(NotificationVariant.LUMO_ERROR);
        }
    }
}
