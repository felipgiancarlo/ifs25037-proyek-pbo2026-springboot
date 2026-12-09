package org.delcom.ifs25037springbootsmartcanteen.framework.view;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.grid.ColumnTextAlign;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25037springbootsmartcanteen.adapter.presenter.WastePresenter;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.SortOption;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.User;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.WasteRecord;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.WasteRiskFilter;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.WasteSummary;
import org.delcom.ifs25037springbootsmartcanteen.domain.exception.EntityNotFoundException;
import org.delcom.ifs25037springbootsmartcanteen.domain.repository.IUserRepository;
import org.delcom.ifs25037springbootsmartcanteen.framework.auth.AuthSession;
import org.delcom.ifs25037springbootsmartcanteen.usecase.UserUseCase;
import org.delcom.ifs25037springbootsmartcanteen.usecase.WasteUseCase;

import java.util.List;
import java.util.Optional;

@Route(value = "user-records", layout = MainLayout.class)
@PageTitle("Detail Catatan Pengguna | SmartCanteen")
public class UserRecordsView extends VerticalLayout implements BeforeEnterObserver {
    private final IUserRepository userRepository;
    private final UserUseCase userUseCase;
    private final WasteUseCase wasteUseCase;
    private final WastePresenter presenter;

    private final Span headerInfo = new Span();
    private final Div kpiContainer = new Div();
    private final Grid<WasteRecord> grid = new Grid<>(WasteRecord.class, false);

    public UserRecordsView(
            IUserRepository userRepository,
            UserUseCase userUseCase,
            WasteUseCase wasteUseCase,
            WastePresenter presenter
    ) {
        this.userRepository = userRepository;
        this.userUseCase = userUseCase;
        this.wasteUseCase = wasteUseCase;
        this.presenter = presenter;

        setSizeFull();
        setPadding(true);
        setSpacing(true);
        getStyle().set("max-width", "1440px").set("margin", "0 auto");

        kpiContainer.addClassName("sc-kpi-grid");

        Button backBtn = new Button("Kembali ke Daftar Pengelola", VaadinIcon.ARROW_LEFT.create(),
                e -> UI.getCurrent().navigate(UsersView.class));

        GridStyles.applyStandard(grid);
        grid.addColumn(r -> presenter.formatDate(r.getRecordedDate())).setHeader("Tanggal").setWidth("125px").setFlexGrow(0);
        grid.addColumn(WasteRecord::getMenuName).setHeader("Menu").setFlexGrow(1);
        grid.addColumn(r -> r.getCategory().label()).setHeader("Kategori").setWidth("145px").setFlexGrow(0);
        grid.addColumn(r -> r.getMealSession().label()).setHeader("Sesi").setWidth("155px").setFlexGrow(0);
        grid.addColumn(r -> r.getSoldPortions() + " / " + r.getPreparedPortions() + " (Sisa " + r.leftoverPortions() + ")")
                .setHeader("Laku / Masak").setWidth("165px").setFlexGrow(0);
        grid.addComponentColumn(r -> {
            Span badge = new Span(presenter.formatPercent(r.wastePercentage()));
            badge.addClassName("sc-badge");
            badge.addClassName(presenter.riskBadgeClass(r.riskLevel()));
            return badge;
        }).setHeader("% Waste").setWidth("110px").setFlexGrow(0);
        grid.addColumn(r -> presenter.formatRupiah(r.estimatedLossRp()))
                .setHeader("Kerugian Rp")
                .setTextAlign(ColumnTextAlign.END)
                .setWidth("145px")
                .setFlexGrow(0);
        grid.addComponentColumn(r -> {
            if (r.getProofImagePath() == null || r.getProofImagePath().isBlank()) {
                Span empty = new Span("—");
                empty.getStyle().set("color", "#CBD5E1");
                return empty;
            }
            Image thumb = new Image(r.getProofImagePath(), "Bukti");
            thumb.addClassName("sc-thumb");
            thumb.addClickListener(e -> new ImagePreviewDialog("Bukti Sisa: " + r.getMenuName(), r.getProofImagePath()).open());
            return thumb;
        }).setHeader("Bukti").setTextAlign(ColumnTextAlign.CENTER).setWidth("76px").setFlexGrow(0);

        VerticalLayout card = PageCard.create(
                "Tinjauan Catatan Sisa Makanan (Read-Only)",
                "Koordinator dapat memantau performa food waste per stan tanpa mengubah data.",
                backBtn,
                headerInfo,
                grid
        );
        card.setSizeFull();
        card.setFlexGrow(1, grid);

        add(kpiContainer, card);
        setFlexGrow(1, card);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        Optional<User> currentOpt = AuthSession.currentUser(userRepository);
        if (currentOpt.isEmpty()) {
            event.forwardTo("login");
            return;
        }
        if (!currentOpt.get().isAdmin()) {
            event.forwardTo("");
            return;
        }

        List<String> param = event.getLocation().getQueryParameters().getParameters().get("userId");
        if (param == null || param.isEmpty()) {
            event.forwardTo("users");
            return;
        }

        try {
            int targetUserId = Integer.parseInt(param.get(0));
            User targetUser = userUseCase.findById(targetUserId);
            headerInfo.setText("Stan / Pengelola: " + targetUser.getName() + " (@" + targetUser.getUsername() + ")");
            headerInfo.getStyle().set("font-weight", "600").set("color", "#1D4ED8");

            List<WasteRecord> records = wasteUseCase.listRecords(
                    targetUserId, "", null, null, WasteRiskFilter.ALL, SortOption.NEWEST_FIRST
            );
            grid.setItems(records);
            renderSummary(records);
        } catch (NumberFormatException | EntityNotFoundException ex) {
            Notification.show("Pengguna tidak ditemukan", 3000, Notification.Position.TOP_END)
                    .addThemeVariants(NotificationVariant.LUMO_ERROR);
            event.forwardTo("users");
        }
    }

    private void renderSummary(List<WasteRecord> records) {
        WasteSummary summary = wasteUseCase.summarize(records);
        kpiContainer.removeAll();
        kpiContainer.add(
                PageCard.kpiCard("Total Porsi Dimasak", presenter.formatPortions(summary.totalPreparedPortions()),
                        summary.totalRecords() + " catatan"),
                PageCard.kpiCard("Total Sisa Makanan", presenter.formatPortions(summary.totalLeftoverPortions()),
                        "Terjual: " + presenter.formatPortions(summary.totalSoldPortions())),
                PageCard.kpiCard("Rata-rata Waste", presenter.formatPercent(summary.averageWastePercentage()),
                        "Menu sisa terbanyak: " + summary.topWastefulMenu()),
                PageCard.kpiCard("Total Kerugian", presenter.formatRupiah(summary.totalEstimatedLossRp()),
                        summary.highRiskCount() + " catatan risiko tinggi")
        );
    }
}
