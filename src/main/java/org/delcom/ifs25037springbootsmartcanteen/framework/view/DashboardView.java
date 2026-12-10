package org.delcom.ifs25037springbootsmartcanteen.framework.view;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.ColumnTextAlign;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.NumberField;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.streams.UploadHandler;
import org.delcom.ifs25037springbootsmartcanteen.adapter.presenter.WastePresenter;
import org.delcom.ifs25037springbootsmartcanteen.adapter.storage.FileStorage;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.AiWasteRecommendation;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.FoodCategory;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.MealSession;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.PortionForecast;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.SortOption;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.User;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.WasteRecord;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.WasteRiskFilter;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.WasteRiskLevel;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.WasteSummary;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.WeatherCondition;
import org.delcom.ifs25037springbootsmartcanteen.domain.exception.DomainException;
import org.delcom.ifs25037springbootsmartcanteen.domain.repository.IUserRepository;
import org.delcom.ifs25037springbootsmartcanteen.framework.auth.AuthSession;
import org.delcom.ifs25037springbootsmartcanteen.usecase.WasteAiUseCase;
import org.delcom.ifs25037springbootsmartcanteen.usecase.WasteUseCase;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;

@Route(value = "", layout = MainLayout.class)
@PageTitle("Dashboard & Catatan Sisa Makanan | SmartCanteen")
public class DashboardView extends VerticalLayout implements BeforeEnterObserver {
    private static final String CSS_FONT_SIZE = "font-size";
    private static final String CSS_FONT_WEIGHT = "font-weight";
    private static final String CSS_COLOR = "color";
    private static final String CSS_FLEX_WRAP = "flex-wrap";
    private static final String COLOR_SLATE_900 = "#0F172A";
    private static final String COLOR_SLATE_500 = "#64748B";
    private static final String CLASS_CHIP_ACTIVE = "sc-chip-active";
    private static final String PORSI_SUFFIX = " porsi";

    private final IUserRepository userRepository;
    private final WasteUseCase wasteUseCase;
    private final WasteAiUseCase wasteAiUseCase;
    private final WastePresenter presenter;
    private final FileStorage fileStorage;

    private User currentUser;
    private WasteRiskFilter selectedRiskFilter = WasteRiskFilter.ALL;

    private final Div kpiContainer = new Div();
    private final Span countPill = new Span("0 data");
    private final Grid<WasteRecord> grid = new Grid<>(WasteRecord.class, false);
    private final Div emptyState = new Div();

    private final TextField searchField = new TextField();
    private final ComboBox<FoodCategory> categoryFilter = new ComboBox<>();
    private final ComboBox<MealSession> sessionFilter = new ComboBox<>();
    private final ComboBox<SortOption> sortSelect = new ComboBox<>();
    private final Button resetFiltersBtn = new Button("Reset Filter", VaadinIcon.CLOSE_SMALL.create());
    private final Map<WasteRiskFilter, Span> riskChips = new EnumMap<>(WasteRiskFilter.class);

    public DashboardView(
            IUserRepository userRepository,
            WasteUseCase wasteUseCase,
            WasteAiUseCase wasteAiUseCase,
            WastePresenter presenter,
            FileStorage fileStorage
    ) {
        this.userRepository = userRepository;
        this.wasteUseCase = wasteUseCase;
        this.wasteAiUseCase = wasteAiUseCase;
        this.presenter = presenter;
        this.fileStorage = fileStorage;

        setSizeFull();
        setPadding(true);
        setSpacing(true);
        getStyle().set("max-width", "1440px").set("margin", "0 auto");

        kpiContainer.addClassName("sc-kpi-grid");

        configureFilters();
        HorizontalLayout headerBar = buildCardHeader();
        HorizontalLayout filterBar = buildFilterBar();
        Div riskChipBar = buildRiskChipBar();
        configureGrid();
        configureEmptyState();

        VerticalLayout tableCard = new VerticalLayout(headerBar, riskChipBar, filterBar, grid, emptyState);
        tableCard.addClassName("sc-page-card");
        tableCard.setSizeFull();
        tableCard.setSpacing(true);
        tableCard.setFlexGrow(1, grid);

        add(kpiContainer, tableCard);
        setFlexGrow(1, tableCard);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        Optional<User> userOpt = AuthSession.currentUser(userRepository);
        if (userOpt.isEmpty()) {
            event.forwardTo("login");
            return;
        }
        this.currentUser = userOpt.get();
        refreshData();
    }

    private HorizontalLayout buildCardHeader() {
        H2 title = new H2("Catatan Sisa Makanan");
        title.getStyle()
                .set("margin", "0")
                .set(CSS_FONT_SIZE, "1.12rem")
                .set(CSS_FONT_WEIGHT, "700")
                .set(CSS_COLOR, COLOR_SLATE_900);

        countPill.addClassName("sc-badge");
        countPill.getStyle()
                .set("background", "#F1F5F9")
                .set(CSS_COLOR, "#475569");

        HorizontalLayout titleRow = new HorizontalLayout(title, countPill);
        titleRow.setAlignItems(FlexComponent.Alignment.CENTER);
        titleRow.setSpacing(true);

        Button refreshBtn = new Button(VaadinIcon.REFRESH.create(), e -> refreshData());
        refreshBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        refreshBtn.setTooltipText("Muat ulang data");
        refreshBtn.setAriaLabel("Muat ulang data");

        Button aiPlanBtn = new Button("Prediksi AI", VaadinIcon.MAGIC.create(), e -> openAiPredictionDialog());
        aiPlanBtn.addThemeVariants(ButtonVariant.LUMO_CONTRAST);

        Button addBtn = new Button("Tambah Catatan", VaadinIcon.PLUS.create(), e -> openRecordDialog(null));
        addBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        HorizontalLayout actions = new HorizontalLayout(refreshBtn, aiPlanBtn, addBtn);
        actions.setAlignItems(FlexComponent.Alignment.CENTER);
        actions.getStyle().set(CSS_FLEX_WRAP, "wrap").set("gap", "0.45rem");

        HorizontalLayout headerBar = new HorizontalLayout(titleRow, actions);
        headerBar.setWidthFull();
        headerBar.setAlignItems(FlexComponent.Alignment.CENTER);
        headerBar.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);
        headerBar.getStyle().set(CSS_FLEX_WRAP, "wrap").set("gap", "0.5rem");
        return headerBar;
    }

    private void configureFilters() {
        searchField.setPlaceholder("Cari menu, cuaca, atau catatan...");
        searchField.setPrefixComponent(VaadinIcon.SEARCH.create());
        searchField.setClearButtonVisible(true);
        searchField.setValueChangeMode(ValueChangeMode.LAZY);
        searchField.addValueChangeListener(e -> refreshData());

        categoryFilter.setPlaceholder("Kategori");
        categoryFilter.setAriaLabel("Filter kategori");
        categoryFilter.setItems(FoodCategory.values());
        categoryFilter.setItemLabelGenerator(FoodCategory::label);
        categoryFilter.setClearButtonVisible(true);
        categoryFilter.setWidth("175px");
        categoryFilter.addValueChangeListener(e -> refreshData());

        sessionFilter.setPlaceholder("Sesi Makan");
        sessionFilter.setAriaLabel("Filter sesi makan");
        sessionFilter.setItems(MealSession.values());
        sessionFilter.setItemLabelGenerator(MealSession::label);
        sessionFilter.setClearButtonVisible(true);
        sessionFilter.setWidth("185px");
        sessionFilter.addValueChangeListener(e -> refreshData());

        sortSelect.setAriaLabel("Urutkan catatan");
        sortSelect.setItems(SortOption.values());
        sortSelect.setItemLabelGenerator(SortOption::label);
        sortSelect.setValue(SortOption.NEWEST_FIRST);
        sortSelect.setWidth("205px");
        sortSelect.addValueChangeListener(e -> refreshData());

        resetFiltersBtn.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_TERTIARY);
        resetFiltersBtn.setVisible(false);
        resetFiltersBtn.addClickListener(e -> resetAllFilters());
    }

    private Div buildRiskChipBar() {
        Div chipGroup = new Div();
        chipGroup.addClassName("sc-chip-group");
        chipGroup.setWidthFull();

        for (WasteRiskFilter filter : WasteRiskFilter.values()) {
            Span chip = new Span(filter.label());
            chip.addClassName("sc-chip");
            if (filter == selectedRiskFilter) {
                chip.addClassName(CLASS_CHIP_ACTIVE);
            }
            chip.addClickListener(e -> {
                selectedRiskFilter = filter;
                syncRiskChips();
                refreshData();
            });
            riskChips.put(filter, chip);
            chipGroup.add(chip);
        }
        return chipGroup;
    }

    private void syncRiskChips() {
        for (Map.Entry<WasteRiskFilter, Span> entry : riskChips.entrySet()) {
            if (entry.getKey() == selectedRiskFilter) {
                entry.getValue().addClassName(CLASS_CHIP_ACTIVE);
            } else {
                entry.getValue().removeClassName(CLASS_CHIP_ACTIVE);
            }
        }
    }

    private HorizontalLayout buildFilterBar() {
        HorizontalLayout filterBar = new HorizontalLayout(searchField, categoryFilter, sessionFilter, sortSelect, resetFiltersBtn);
        filterBar.setWidthFull();
        filterBar.setAlignItems(FlexComponent.Alignment.CENTER);
        filterBar.getStyle().set(CSS_FLEX_WRAP, "wrap").set("gap", "0.5rem");
        filterBar.setFlexGrow(1, searchField);
        return filterBar;
    }

    private void configureGrid() {
        GridStyles.applyStandard(grid);

        grid.addColumn(r -> presenter.formatDate(r.getRecordedDate()))
                .setHeader("Tanggal")
                .setComparator(WasteRecord::getRecordedDate)
                .setWidth("125px")
                .setFlexGrow(0)
                .setSortable(true);

        grid.addComponentColumn(r -> {
            VerticalLayout col = new VerticalLayout();
            col.setPadding(false);
            col.setSpacing(false);
            col.getStyle().set("gap", "0.15rem");

            Span name = new Span(r.getMenuName());
            name.getStyle().set(CSS_FONT_WEIGHT, "600").set(CSS_COLOR, COLOR_SLATE_900);

            Span meta = new Span(r.getCategory().label() + " • " + r.getMealSession().label() + " • " + r.getWeatherCondition().label());
            meta.getStyle().set(CSS_FONT_SIZE, "0.76rem").set(CSS_COLOR, COLOR_SLATE_500);
            col.add(name, meta);

            if (r.getNotes() != null && !r.getNotes().isBlank()) {
                Span note = new Span(r.getNotes());
                note.getStyle()
                        .set(CSS_FONT_SIZE, "0.75rem")
                        .set(CSS_COLOR, "#475569")
                        .set("font-style", "italic");
                col.add(note);
            }
            return col;
        }).setHeader("Menu & Konteks").setFlexGrow(2).setResizable(true);

        grid.addComponentColumn(r -> {
            Div wrap = new Div();
            wrap.addClassName("sc-portion-wrap");

            Span numbers = new Span(r.getSoldPortions() + " / " + r.getPreparedPortions() + PORSI_SUFFIX);
            numbers.getStyle().set(CSS_FONT_WEIGHT, "600").set(CSS_FONT_SIZE, "0.83rem").set(CSS_COLOR, COLOR_SLATE_900);

            double soldRatio = r.getPreparedPortions() <= 0
                    ? 0.0
                    : Math.min(100.0, (r.getSoldPortions() * 100.0) / r.getPreparedPortions());

            Div track = new Div();
            track.addClassName("sc-portion-track");
            Div fill = new Div();
            fill.addClassName("sc-portion-fill");
            fill.getStyle()
                    .set("width", String.format(Locale.ROOT, "%.0f%%", soldRatio))
                    .set("background-color", riskBarColor(r.riskLevel()));
            track.add(fill);

            Span sub = new Span("Sisa " + r.leftoverPortions() + PORSI_SUFFIX);
            sub.getStyle().set(CSS_FONT_SIZE, "0.74rem").set(CSS_COLOR, COLOR_SLATE_500);

            wrap.add(numbers, track, sub);
            return wrap;
        }).setHeader("Terjual / Masak").setWidth("165px").setFlexGrow(0);

        grid.addComponentColumn(r -> {
            WasteRiskLevel level = r.riskLevel();
            Span badge = new Span(presenter.formatPercent(r.wastePercentage()) + " • " + shortRiskLabel(level));
            badge.addClassName("sc-badge");
            badge.addClassName(presenter.riskBadgeClass(level));
            return badge;
        }).setHeader("Risiko Sisa").setWidth("158px").setFlexGrow(0);

        grid.addColumn(r -> presenter.formatRupiah(r.estimatedLossRp()))
                .setHeader("Kerugian")
                .setTextAlign(ColumnTextAlign.END)
                .setWidth("135px")
                .setFlexGrow(0);

        grid.addComponentColumn(r -> {
            Span targetPill = new Span(VaadinIcon.TRENDING_UP.create(), new Span(presenter.formatPortions(r.getRecommendedNextPortions())));
            targetPill.addClassName("sc-target-pill");
            targetPill.addClassName("sc-clickable");
            targetPill.getElement().setAttribute("title", "Klik untuk simulasi prediksi porsi besok");
            targetPill.addClickListener(e -> openQuickForecastDialog(r));
            return targetPill;
        }).setHeader("Target Besok").setWidth("125px").setFlexGrow(0);

        grid.addComponentColumn(r -> {
            if (r.getProofImagePath() == null || r.getProofImagePath().isBlank()) {
                Span empty = new Span("—");
                empty.getStyle().set(CSS_COLOR, "#CBD5E1");
                return empty;
            }
            Image thumb = new Image(r.getProofImagePath(), "Bukti " + r.getMenuName());
            thumb.addClassName("sc-thumb");
            thumb.addClickListener(e -> new ImagePreviewDialog("Bukti Sisa: " + r.getMenuName(), r.getProofImagePath()).open());
            return thumb;
        }).setHeader("Bukti").setTextAlign(ColumnTextAlign.CENTER).setWidth("76px").setFlexGrow(0);

        grid.addComponentColumn(r -> {
            Button editBtn = new Button(VaadinIcon.EDIT.create(), e -> openRecordDialog(r));
            editBtn.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_TERTIARY);
            editBtn.setTooltipText("Edit Catatan");
            editBtn.setAriaLabel("Edit catatan " + r.getMenuName());

            Button deleteBtn = new Button(VaadinIcon.TRASH.create(), e -> openDeleteConfirmDialog(r));
            deleteBtn.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_TERTIARY);
            deleteBtn.setTooltipText("Hapus Catatan");
            deleteBtn.setAriaLabel("Hapus catatan " + r.getMenuName());

            HorizontalLayout actions = new HorizontalLayout(editBtn, deleteBtn);
            actions.setSpacing(false);
            actions.getStyle().set("gap", "0.2rem");
            return actions;
        }).setHeader("Aksi").setTextAlign(ColumnTextAlign.END).setWidth("96px").setFlexGrow(0);
    }

    private void configureEmptyState() {
        emptyState.addClassName("sc-empty-state");
        emptyState.setWidthFull();
        emptyState.setVisible(false);
    }

    private void renderEmptyState(boolean hasActiveFilters) {
        emptyState.removeAll();
        Span title = new Span(hasActiveFilters
                ? "Tidak ada catatan yang cocok dengan filter"
                : "Belum ada catatan sisa makanan");
        title.getStyle().set(CSS_FONT_WEIGHT, "600").set(CSS_FONT_SIZE, "1rem").set(CSS_COLOR, COLOR_SLATE_900);

        Span desc = new Span(hasActiveFilters
                ? "Coba ubah kata kunci pencarian atau reset filter untuk melihat semua catatan."
                : "Mulai catat porsi harian atau gunakan AI Delcom untuk merencanakan porsi menu besok.");
        desc.getStyle().set(CSS_FONT_SIZE, "0.85rem").set(CSS_COLOR, COLOR_SLATE_500);

        HorizontalLayout btns = new HorizontalLayout();
        btns.setSpacing(true);
        if (hasActiveFilters) {
            Button reset = new Button("Reset Semua Filter", VaadinIcon.REFRESH.create(), e -> resetAllFilters());
            reset.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
            btns.add(reset);
        } else {
            Button addFirst = new Button("Tambah Catatan Pertama", VaadinIcon.PLUS.create(), e -> openRecordDialog(null));
            addFirst.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
            Button tryAi = new Button("Coba Prediksi AI", VaadinIcon.MAGIC.create(), e -> openAiPredictionDialog());
            tryAi.addThemeVariants(ButtonVariant.LUMO_CONTRAST);
            btns.add(addFirst, tryAi);
        }
        emptyState.add(title, desc, btns);
    }

    private void resetAllFilters() {
        searchField.clear();
        categoryFilter.clear();
        sessionFilter.clear();
        selectedRiskFilter = WasteRiskFilter.ALL;
        sortSelect.setValue(SortOption.NEWEST_FIRST);
        syncRiskChips();
        refreshData();
    }

    private boolean hasActiveFilters() {
        return (searchField.getValue() != null && !searchField.getValue().isBlank())
                || categoryFilter.getValue() != null
                || sessionFilter.getValue() != null
                || selectedRiskFilter != WasteRiskFilter.ALL;
    }

    private void refreshData() {
        if (currentUser == null) {
            return;
        }
        List<WasteRecord> displayed = wasteUseCase.listRecords(
                currentUser.getId(),
                searchField.getValue(),
                categoryFilter.getValue(),
                sessionFilter.getValue(),
                selectedRiskFilter,
                sortSelect.getValue()
        );
        boolean activeFilters = hasActiveFilters();
        resetFiltersBtn.setVisible(activeFilters);
        countPill.setText(displayed.size() + " catatan");

        boolean empty = displayed.isEmpty();
        grid.setVisible(!empty);
        emptyState.setVisible(empty);
        if (empty) {
            renderEmptyState(activeFilters);
        } else {
            grid.setItems(displayed);
        }

        refreshKpiCards(displayed);
    }

    private void refreshKpiCards(List<WasteRecord> records) {
        WasteSummary summary = wasteUseCase.summarize(records);
        kpiContainer.removeAll();

        Div highRiskCard = PageCard.kpiCard(
                "Risiko Tinggi (> 25%)",
                summary.highRiskCount() + " catatan",
                selectedRiskFilter == WasteRiskFilter.TINGGI
                        ? "Filter aktif (klik untuk tampilkan semua)"
                        : "Klik untuk filter menu boros"
        );
        highRiskCard.addClassName("sc-clickable");
        if (selectedRiskFilter == WasteRiskFilter.TINGGI) {
            highRiskCard.addClassName("sc-kpi-active");
        }
        highRiskCard.addClickListener(e -> {
            selectedRiskFilter = selectedRiskFilter == WasteRiskFilter.TINGGI
                    ? WasteRiskFilter.ALL
                    : WasteRiskFilter.TINGGI;
            syncRiskChips();
            refreshData();
        });

        kpiContainer.add(
                PageCard.kpiCard(
                        "Produksi & Penjualan",
                        presenter.formatPortions(summary.totalPreparedPortions()),
                        "Terjual " + summary.totalSoldPortions() + " • Sisa " + summary.totalLeftoverPortions() + PORSI_SUFFIX
                ),
                PageCard.kpiCard(
                        "Rata-rata Food Waste",
                        presenter.formatPercent(summary.averageWastePercentage()),
                        "Target ideal kantin < 10.0%"
                ),
                PageCard.kpiCard(
                        "Potensi Kerugian Sisa",
                        presenter.formatRupiah(summary.totalEstimatedLossRp()),
                        "Sisa terbanyak: " + summary.topWastefulMenu()
                ),
                highRiskCard
        );
    }

    private String riskBarColor(WasteRiskLevel level) {
        return switch (level) {
            case AMAN -> "#16A34A";
            case WASPADA -> "#D97706";
            case TINGGI -> "#DC2626";
        };
    }

    static String shortRiskLabel(WasteRiskLevel level) {
        return switch (level) {
            case AMAN -> "Aman";
            case WASPADA -> "Waspada";
            case TINGGI -> "Tinggi";
        };
    }

    private void openRecordDialog(WasteRecord existing) {
        boolean isEdit = existing != null;
        Dialog dialog = new Dialog();
        dialog.setWidth("min(580px, 95vw)");
        dialog.getHeader().add(PageCard.dialogHeader(
                isEdit ? "Edit Catatan Sisa Makanan" : "Tambah Catatan Sisa Makanan",
                isEdit ? "ID #" + existing.getId() : "Baru"
        ));

        RecordFields fields = new RecordFields();
        fields.fill(existing);

        AtomicReference<String> uploadedNameRef = new AtomicReference<>();
        AtomicReference<byte[]> uploadedBytesRef = new AtomicReference<>();
        Span uploadStatus = new Span(proofStatusText(existing));
        uploadStatus.getStyle().set(CSS_FONT_SIZE, "0.8rem").set(CSS_COLOR, COLOR_SLATE_500);
        Upload upload = buildProofUpload(dialog, uploadStatus, uploadedNameRef, uploadedBytesRef);

        ProgressBar progressBar = new ProgressBar();
        progressBar.setIndeterminate(true);
        progressBar.setVisible(false);

        VerticalLayout formLayout = fields.layout(upload, uploadStatus, progressBar);

        Button cancelBtn = new Button("Batal", e -> dialog.close());
        Button saveBtn = new Button(isEdit ? "Simpan Perubahan" : "Simpan Catatan");
        saveBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        saveBtn.addClickListener(e -> {
            progressBar.setVisible(true);
            saveBtn.setEnabled(false);
            try {
                String proofPath = uploadedBytesRef.get() == null
                        ? null
                        : fileStorage.save("waste-proof", uploadedNameRef.get(), uploadedBytesRef.get());
                persistRecord(fields, existing, proofPath);
                dialog.close();
                refreshData();
            } catch (DomainException ex) {
                Notification.show(ex.getMessage(), 3500, Notification.Position.TOP_END)
                        .addThemeVariants(NotificationVariant.LUMO_ERROR);
                progressBar.setVisible(false);
                saveBtn.setEnabled(true);
            }
        });

        dialog.add(formLayout);
        dialog.getFooter().add(cancelBtn, saveBtn);
        dialog.open();
    }

    private static String proofStatusText(WasteRecord existing) {
        return existing != null && existing.getProofImagePath() != null
                ? "Bukti tersimpan saat ini ada (unggah baru untuk mengganti)"
                : "Bukti foto sisa makanan opsional (.jpg / .png)";
    }

    private Upload buildProofUpload(
            Dialog dialog,
            Span uploadStatus,
            AtomicReference<String> nameRef,
            AtomicReference<byte[]> bytesRef
    ) {
        Upload upload = new Upload(UploadHandler.inMemory((metadata, data) -> {
            nameRef.set(metadata.fileName());
            bytesRef.set(data);
            UI ui = dialog.getUI().orElse(null);
            if (ui != null) {
                ui.access(() -> uploadStatus.setText("File siap diunggah: " + metadata.fileName()));
            }
        }));
        upload.setAcceptedFileTypes("image/png", "image/jpeg", "image/webp");
        upload.setMaxFiles(1);
        upload.setMaxFileSize(5 * 1024 * 1024);
        upload.setWidthFull();
        return upload;
    }

    private void persistRecord(RecordFields fields, WasteRecord existing, String proofPath) throws DomainException {
        int prepared = fields.preparedValue(0);
        int sold = fields.soldValue(-1);
        long unitCost = fields.unitCostValue(-1L);

        if (existing != null) {
            wasteUseCase.updateRecord(
                    currentUser.getId(), existing.getId(), fields.menu.getValue(),
                    fields.category.getValue(), fields.session.getValue(), fields.weather.getValue(),
                    fields.date.getValue(), prepared, sold, unitCost, fields.notes.getValue(), proofPath
            );
            if (proofPath != null) {
                fileStorage.deleteIfExists(existing.getProofImagePath());
            }
            Notification.show("Catatan berhasil diperbarui", 2500, Notification.Position.TOP_END)
                    .addThemeVariants(NotificationVariant.LUMO_SUCCESS);
        } else {
            wasteUseCase.createRecord(
                    currentUser.getId(), fields.menu.getValue(),
                    fields.category.getValue(), fields.session.getValue(), fields.weather.getValue(),
                    fields.date.getValue(), prepared, sold, unitCost, fields.notes.getValue(), proofPath
            );
            Notification.show("Catatan sisa makanan ditambahkan", 2500, Notification.Position.TOP_END)
                    .addThemeVariants(NotificationVariant.LUMO_SUCCESS);
        }
    }

    private void openQuickForecastDialog(WasteRecord wasteRecord) {
        Dialog dialog = new Dialog();
        dialog.setWidth("min(520px, 94vw)");
        dialog.getHeader().add(PageCard.dialogHeader("Prediksi Porsi Besok", wasteRecord.getMenuName()));

        ComboBox<MealSession> sessionField = new ComboBox<>("Sesi Target Besok", MealSession.values());
        sessionField.setItemLabelGenerator(MealSession::label);
        sessionField.setValue(wasteRecord.getMealSession());
        sessionField.setWidthFull();

        ComboBox<WeatherCondition> weatherField = new ComboBox<>("Perkiraan Cuaca Besok", WeatherCondition.values());
        weatherField.setItemLabelGenerator(WeatherCondition::label);
        weatherField.setValue(wasteRecord.getWeatherCondition());
        weatherField.setWidthFull();

        Div resultBox = new Div();
        resultBox.addClassName("sc-ai-insight-box");
        resultBox.setWidthFull();

        Runnable updateForecast = () -> {
            try {
                PortionForecast forecast = wasteUseCase.forecastNextPrep(
                        currentUser.getId(),
                        wasteRecord.getMenuName(),
                        sessionField.getValue(),
                        weatherField.getValue()
                );
                resultBox.setText(
                        "Rekomendasi Masak Besok: " + presenter.formatPortions(forecast.recommendedPortions()) + "\n"
                                + "Rata-rata Terjual Historis: " + String.format("%.1f porsi", forecast.historicalAvgSold())
                                + " (Sampel: " + forecast.sampleCount() + " catatan)\n"
                                + "Rata-rata Waste Historis: " + presenter.formatPercent(forecast.historicalAvgWastePct()) + "\n"
                                + "Perkiraan Sisa Besok: " + presenter.formatPortions(forecast.expectedLeftoverPortions()) + "\n"
                                + "Potensi Penghematan Biaya: " + presenter.formatRupiah(forecast.estimatedSavingsRp()) + "\n\n"
                                + forecast.rationale()
                );
            } catch (DomainException ex) {
                resultBox.setText(ex.getMessage());
            }
        };

        sessionField.addValueChangeListener(e -> updateForecast.run());
        weatherField.addValueChangeListener(e -> updateForecast.run());
        updateForecast.run();

        VerticalLayout body = new VerticalLayout(sessionField, weatherField, resultBox);
        body.setPadding(false);
        body.setSpacing(true);

        Button closeBtn = new Button("Tutup", e -> dialog.close());
        closeBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        dialog.add(body);
        dialog.getFooter().add(closeBtn);
        dialog.open();
    }

    private void openAiPredictionDialog() {
        Dialog dialog = new Dialog();
        dialog.setWidth("min(760px, 95vw)");
        dialog.getHeader().add(PageCard.dialogHeader("Prediksi & Rencana Menu AI Delcom", "OpenAI-Compatible"));

        TextArea promptField = new TextArea("Skenario Operasional Kantin Besok");
        promptField.setWidthFull();
        promptField.setMaxLength(500);
        promptField.setPlaceholder("Contoh: Besok ada seminar mahasiswa 180 peserta di aula dekat kantin, cuaca diperkirakan hujan ringan saat makan siang.");

        ComboBox<WeatherCondition> weatherField = new ComboBox<>("Perkiraan Kondisi / Cuaca", WeatherCondition.values());
        weatherField.setItemLabelGenerator(WeatherCondition::label);
        weatherField.setValue(WeatherCondition.NORMAL);
        weatherField.setWidthFull();

        DatePicker targetDateField = new DatePicker("Simpan untuk Tanggal");
        targetDateField.setValue(LocalDate.now().plusDays(1));
        targetDateField.setWidthFull();

        ProgressBar progressBar = new ProgressBar();
        progressBar.setIndeterminate(true);
        progressBar.setVisible(false);

        Grid<AiWasteRecommendation> previewGrid = new Grid<>(AiWasteRecommendation.class, false);
        GridStyles.applyStandard(previewGrid);
        previewGrid.setSelectionMode(Grid.SelectionMode.MULTI);
        previewGrid.setHeight("260px");
        previewGrid.addColumn(AiWasteRecommendation::menuName).setHeader("Menu").setAutoWidth(true);
        previewGrid.addColumn(a -> a.mealSession().label()).setHeader("Sesi").setAutoWidth(true);
        previewGrid.addColumn(a -> presenter.formatPortions(a.recommendedPortions())).setHeader("Rekomendasi").setAutoWidth(true);
        previewGrid.addColumn(a -> presenter.formatPercent(a.predictedWastePercent())).setHeader("Est. Sisa").setAutoWidth(true);
        previewGrid.addColumn(AiWasteRecommendation::actionPlan).setHeader("Strategi Pengurangan Sisa").setFlexGrow(1);

        List<AiWasteRecommendation> generatedBuffer = new ArrayList<>();

        Button generateBtn = new Button("Proses AI Delcom", VaadinIcon.MAGIC.create());
        generateBtn.addThemeVariants(ButtonVariant.LUMO_CONTRAST);

        Button saveSelectedBtn = new Button("Simpan Rencana Terpilih", VaadinIcon.CHECK.create());
        saveSelectedBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        saveSelectedBtn.setEnabled(false);

        Button cancelBtn = new Button("Tutup", e -> dialog.close());

        generateBtn.addClickListener(e -> {
            String prompt = promptField.getValue();
            WeatherCondition weather = weatherField.getValue();
            progressBar.setVisible(true);
            generateBtn.setEnabled(false);
            saveSelectedBtn.setEnabled(false);

            UI ui = UI.getCurrent();
            CompletableFuture.runAsync(() -> {
                try {
                    List<AiWasteRecommendation> items = wasteAiUseCase.generateAiPlan(currentUser.getId(), prompt, weather);
                    ui.access(() -> {
                        generatedBuffer.clear();
                        generatedBuffer.addAll(items);
                        previewGrid.setItems(generatedBuffer);
                        previewGrid.asMultiSelect().setValue(new LinkedHashSet<>(generatedBuffer));
                        saveSelectedBtn.setEnabled(!generatedBuffer.isEmpty());
                        progressBar.setVisible(false);
                        generateBtn.setEnabled(true);
                        Notification.show("AI menghasilkan " + items.size() + " rekomendasi porsi",
                                3000, Notification.Position.TOP_END).addThemeVariants(NotificationVariant.LUMO_SUCCESS);
                    });
                } catch (DomainException ex) {
                    ui.access(() -> {
                        progressBar.setVisible(false);
                        generateBtn.setEnabled(true);
                        Notification.show(ex.getMessage(), 4000, Notification.Position.TOP_END)
                                .addThemeVariants(NotificationVariant.LUMO_ERROR);
                    });
                }
            });
        });

        saveSelectedBtn.addClickListener(e -> {
            try {
                List<AiWasteRecommendation> selected = new ArrayList<>(previewGrid.getSelectedItems());
                wasteAiUseCase.saveGeneratedPlans(currentUser.getId(), selected, targetDateField.getValue());
                Notification.show(selected.size() + " rencana AI berhasil disimpan ke catatan",
                        3000, Notification.Position.TOP_END).addThemeVariants(NotificationVariant.LUMO_SUCCESS);
                dialog.close();
                refreshData();
            } catch (DomainException ex) {
                Notification.show(ex.getMessage(), 3500, Notification.Position.TOP_END)
                        .addThemeVariants(NotificationVariant.LUMO_ERROR);
            }
        });

        HorizontalLayout row = new HorizontalLayout(weatherField, targetDateField);
        row.setWidthFull();

        VerticalLayout body = new VerticalLayout(promptField, row, progressBar, previewGrid);
        body.setPadding(false);
        body.setSpacing(true);

        dialog.add(body);
        dialog.getFooter().add(cancelBtn, generateBtn, saveSelectedBtn);
        dialog.open();
    }

    private void openDeleteConfirmDialog(WasteRecord wasteRecord) {
        Dialog dialog = new Dialog();
        dialog.setWidth("min(420px, 92vw)");
        dialog.getHeader().add(PageCard.dialogHeader("Konfirmasi Hapus", "ID #" + wasteRecord.getId()));

        Span msg = new Span("Yakin ingin menghapus catatan sisa makanan \"" + wasteRecord.getMenuName()
                + "\" pada tanggal " + presenter.formatDate(wasteRecord.getRecordedDate()) + "?");
        dialog.add(msg);

        Button cancelBtn = new Button("Batal", e -> dialog.close());
        Button deleteBtn = new Button("Hapus", e -> {
            try {
                wasteUseCase.deleteRecord(currentUser.getId(), wasteRecord.getId());
                fileStorage.deleteIfExists(wasteRecord.getProofImagePath());
                Notification.show("Catatan berhasil dihapus", 2500, Notification.Position.TOP_END)
                        .addThemeVariants(NotificationVariant.LUMO_SUCCESS);
                dialog.close();
                refreshData();
            } catch (DomainException ex) {
                Notification.show(ex.getMessage(), 3500, Notification.Position.TOP_END)
                        .addThemeVariants(NotificationVariant.LUMO_ERROR);
            }
        });
        deleteBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);

        dialog.getFooter().add(cancelBtn, deleteBtn);
        dialog.open();
    }

    /** Kumpulan field formulir catatan sisa makanan beserta kalkulasi langsungnya. */
    private final class RecordFields {
        private final TextField menu = new TextField("Nama Menu");
        private final ComboBox<FoodCategory> category = new ComboBox<>("Kategori Menu", FoodCategory.values());
        private final ComboBox<MealSession> session = new ComboBox<>("Sesi Makan", MealSession.values());
        private final ComboBox<WeatherCondition> weather =
                new ComboBox<>("Cuaca / Kondisi Kampus", WeatherCondition.values());
        private final DatePicker date = new DatePicker("Tanggal Pencatatan");
        private final IntegerField prepared = new IntegerField("Porsi Dimasak");
        private final IntegerField sold = new IntegerField("Porsi Terjual");
        private final NumberField cost = new NumberField("HPP / Modal per Porsi (Rp)");
        private final TextArea notes = new TextArea("Catatan / Penyebab Sisa");
        private final Div liveCalc = new Div();

        RecordFields() {
            menu.setWidthFull();
            menu.setPlaceholder("Contoh: Nasi Ayam Geprek");

            category.setItemLabelGenerator(FoodCategory::label);
            category.setWidthFull();
            session.setItemLabelGenerator(MealSession::label);
            session.setWidthFull();
            weather.setItemLabelGenerator(WeatherCondition::label);
            weather.setWidthFull();
            date.setWidthFull();

            prepared.setMin(1);
            prepared.setWidthFull();
            prepared.setValueChangeMode(ValueChangeMode.EAGER);

            sold.setMin(0);
            sold.setWidthFull();
            sold.setValueChangeMode(ValueChangeMode.EAGER);

            cost.setMin(0);
            cost.setWidthFull();
            cost.setValueChangeMode(ValueChangeMode.EAGER);

            liveCalc.addClassName("sc-live-calc");

            prepared.addValueChangeListener(e -> updateLiveCalc());
            sold.addValueChangeListener(e -> updateLiveCalc());
            cost.addValueChangeListener(e -> updateLiveCalc());

            notes.setWidthFull();
            notes.setPlaceholder("Mis. hujan menjelang jam istirahat siang");
        }

        int preparedValue(int fallback) {
            return prepared.getValue() == null ? fallback : prepared.getValue();
        }

        int soldValue(int fallback) {
            return sold.getValue() == null ? fallback : sold.getValue();
        }

        long unitCostValue(long fallback) {
            return cost.getValue() == null ? fallback : Math.round(cost.getValue());
        }

        void fill(WasteRecord existing) {
            if (existing != null) {
                menu.setValue(existing.getMenuName());
                category.setValue(existing.getCategory());
                session.setValue(existing.getMealSession());
                weather.setValue(existing.getWeatherCondition());
                date.setValue(existing.getRecordedDate());
                prepared.setValue(existing.getPreparedPortions());
                sold.setValue(existing.getSoldPortions());
                cost.setValue((double) existing.getUnitCostRp());
                notes.setValue(existing.getNotes() == null ? "" : existing.getNotes());
            } else {
                category.setValue(FoodCategory.MAKANAN_BERAT);
                session.setValue(MealSession.MAKAN_SIANG);
                weather.setValue(WeatherCondition.NORMAL);
                date.setValue(LocalDate.now());
                prepared.setValue(40);
                sold.setValue(35);
                cost.setValue(10000.0);
            }
            updateLiveCalc();
        }

        void updateLiveCalc() {
            int p = preparedValue(0);
            int s = soldValue(0);
            long c = unitCostValue(0L);
            if (p <= 0 || s < 0 || s > p || c < 0) {
                liveCalc.setText("Isi jumlah porsi masak (>= 1), terjual (<= masak), dan HPP untuk melihat kalkulasi sisa otomatis.");
                return;
            }
            int sisa = p - s;
            double pct = (sisa * 100.0) / p;
            long rugi = sisa * c;
            WasteRiskLevel level = WasteRiskLevel.fromPercentage(pct);
            liveCalc.setText("Kalkulasi langsung: Sisa " + sisa + " porsi ("
                    + presenter.formatPercent(pct) + " • " + shortRiskLabel(level)
                    + ") • Estimasi rugi " + presenter.formatRupiah(rugi));
        }

        VerticalLayout layout(Upload upload, Span uploadStatus, ProgressBar progressBar) {
            HorizontalLayout row1 = new HorizontalLayout(category, session);
            row1.setWidthFull();
            HorizontalLayout row2 = new HorizontalLayout(weather, date);
            row2.setWidthFull();
            HorizontalLayout row3 = new HorizontalLayout(prepared, sold, cost);
            row3.setWidthFull();

            VerticalLayout formLayout = new VerticalLayout(menu, row1, row2, row3, liveCalc, notes, upload, uploadStatus, progressBar);
            formLayout.setPadding(false);
            formLayout.setSpacing(true);
            return formLayout;
        }
    }
}