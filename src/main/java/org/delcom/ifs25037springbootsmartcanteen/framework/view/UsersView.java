package org.delcom.ifs25037springbootsmartcanteen.framework.view;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.avatar.Avatar;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.QueryParameters;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.User;
import org.delcom.ifs25037springbootsmartcanteen.domain.repository.IUserRepository;
import org.delcom.ifs25037springbootsmartcanteen.framework.auth.AuthSession;
import org.delcom.ifs25037springbootsmartcanteen.usecase.UserUseCase;

import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.Optional;

@Route(value = "users", layout = MainLayout.class)
@PageTitle("Daftar Pengelola Kantin | SmartCanteen")
public class UsersView extends VerticalLayout implements BeforeEnterObserver {
    private static final DateTimeFormatter CREATED_FORMATTER = DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm");

    private final IUserRepository userRepository;
    private final UserUseCase userUseCase;
    private final Grid<User> grid = new Grid<>(User.class, false);

    public UsersView(IUserRepository userRepository, UserUseCase userUseCase) {
        this.userRepository = userRepository;
        this.userUseCase = userUseCase;

        setSizeFull();
        setPadding(true);
        setSpacing(true);
        getStyle().set("max-width", "1440px").set("margin", "0 auto");

        GridStyles.applyStandard(grid);
        grid.addComponentColumn(u -> {
            Avatar av = new Avatar(u.getName());
            if (u.getPhotoPath() != null && !u.getPhotoPath().isBlank()) {
                av.setImage(u.getPhotoPath());
            }
            return av;
        }).setHeader("Avatar").setWidth("76px").setFlexGrow(0);
        grid.addColumn(User::getUsername).setHeader("Username").setWidth("150px").setFlexGrow(0);
        grid.addColumn(User::getName).setHeader("Nama Stan / Pengelola").setFlexGrow(1);
        grid.addColumn(u -> u.getRole().label()).setHeader("Peran").setWidth("160px").setFlexGrow(0);
        grid.addColumn(u -> CREATED_FORMATTER.format(u.getCreatedAt())).setHeader("Terdaftar").setWidth("170px").setFlexGrow(0);
        grid.addComponentColumn(u -> {
            Button viewBtn = new Button("Lihat Catatan", VaadinIcon.EYE.create(), e ->
                    UI.getCurrent().navigate(
                            "user-records",
                            QueryParameters.simple(Map.of("userId", String.valueOf(u.getId())))
                    )
            );
            viewBtn.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_PRIMARY);
            return viewBtn;
        }).setHeader("Aksi").setWidth("155px").setFlexGrow(0);

        VerticalLayout card = PageCard.create(
                "Daftar Pengelola & Stan Kantin",
                "Khusus Koordinator (ADMIN): tinjau catatan sisa makanan seluruh stan secara read-only.",
                grid
        );
        card.setSizeFull();
        card.setFlexGrow(1, grid);

        add(card);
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
        grid.setItems(userUseCase.findAllUsers());
    }
}
