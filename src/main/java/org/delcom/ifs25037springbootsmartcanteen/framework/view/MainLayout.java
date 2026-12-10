package org.delcom.ifs25037springbootsmartcanteen.framework.view;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.HasElement;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.avatar.Avatar;
import com.vaadin.flow.component.contextmenu.MenuItem;
import com.vaadin.flow.component.contextmenu.SubMenu;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.menubar.MenuBar;
import com.vaadin.flow.component.menubar.MenuBarVariant;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.RouterLink;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.User;
import org.delcom.ifs25037springbootsmartcanteen.domain.repository.IUserRepository;
import org.delcom.ifs25037springbootsmartcanteen.framework.auth.AuthSession;

import java.util.Optional;

public class MainLayout extends AppLayout implements BeforeEnterObserver {
    private static final String TITLE_DASHBOARD = "Dashboard & Catatan";
    private static final String TITLE_PROFILE = "Profil Saya";

    private final IUserRepository userRepository;
    private final VerticalLayout drawerContent = new VerticalLayout();
    private final HorizontalLayout userBar = new HorizontalLayout();
    private final H1 crumbLabel = new H1(TITLE_DASHBOARD);

    public MainLayout(IUserRepository userRepository) {
        this.userRepository = userRepository;

        setPrimarySection(Section.DRAWER);

        DrawerToggle toggle = new DrawerToggle();

        Div crumbPill = new Div(VaadinIcon.HOME.create(), new Span("/"), crumbLabel);
        crumbPill.addClassName("sc-topbar-crumb");

        HorizontalLayout leftBar = new HorizontalLayout(toggle, crumbPill);
        leftBar.setAlignItems(FlexComponent.Alignment.CENTER);
        leftBar.setSpacing(true);

        userBar.setAlignItems(FlexComponent.Alignment.CENTER);
        userBar.setSpacing(false);

        HorizontalLayout navbar = new HorizontalLayout(leftBar, userBar);
        navbar.addClassName("sc-navbar");
        navbar.getElement().setAttribute("role", "banner");
        navbar.setWidthFull();
        navbar.setAlignItems(FlexComponent.Alignment.CENTER);
        navbar.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);
        addToNavbar(navbar);

        drawerContent.addClassName("sc-drawer");
        drawerContent.getElement().setAttribute("role", "navigation");
        drawerContent.getElement().setAttribute("aria-label", "Menu utama");
        drawerContent.setPadding(false);
        drawerContent.setSpacing(false);
        addToDrawer(drawerContent);
    }

    @Override
    public void showRouterLayoutContent(HasElement content) {
        super.showRouterLayoutContent(content);
        if (content != null) {
            content.getElement().setAttribute("role", "main");
        }
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        Optional<User> current = AuthSession.currentUser(userRepository);
        if (current.isEmpty()) {
            event.forwardTo("login");
            return;
        }
        User user = current.get();
        updateBreadcrumb(event.getNavigationTarget());
        rebuildNavigation(user);
        rebuildUserMenu(user);
    }

    private void updateBreadcrumb(Class<?> target) {
        if (PredictionView.class.equals(target)) {
            crumbLabel.setText("Prediksi & Analisis AI");
        } else if (ProfileView.class.equals(target)) {
            crumbLabel.setText(TITLE_PROFILE);
        } else if (UsersView.class.equals(target)) {
            crumbLabel.setText("Daftar Pengelola Kantin");
        } else if (UserRecordsView.class.equals(target)) {
            crumbLabel.setText("Tinjauan Catatan Stan");
        } else {
            crumbLabel.setText(TITLE_DASHBOARD);
        }
    }

    private void rebuildNavigation(User user) {
        drawerContent.removeAll();

        Div brandBox = new Div();
        brandBox.addClassName("sc-drawer-brand");
        Div logoIcon = BrandLogo.createIcon(30);

        Div logoText = new Div();
        Span title = new Span("SmartCanteen");
        title.addClassName("sc-brand-title");
        Span sub = new Span("Waste Prediction • Delcom");
        sub.addClassName("sc-brand-sub");
        sub.getStyle().set("display", "block");
        logoText.add(title, sub);
        brandBox.add(logoIcon, logoText);

        Div menuList = new Div();
        menuList.addClassName("sc-drawer-menu");

        menuList.add(navSection("UMUM"));
        menuList.add(navLink(TITLE_DASHBOARD, VaadinIcon.HOME, DashboardView.class));
        menuList.add(navLink("Prediksi & Analisis AI", VaadinIcon.CHART_LINE, PredictionView.class));

        if (user.isAdmin()) {
            menuList.add(navSection("KOORDINATOR"));
            menuList.add(navLink("Daftar Pengelola", VaadinIcon.USERS, UsersView.class));
        }

        menuList.add(navSection("AKUN"));
        menuList.add(navLink(TITLE_PROFILE, VaadinIcon.USER, ProfileView.class));

        drawerContent.add(brandBox, menuList);
    }

    private Span navSection(String title) {
        Span label = new Span(title);
        label.addClassName("sc-nav-section");
        return label;
    }

    private RouterLink navLink(String text, VaadinIcon icon, Class<? extends Component> target) {
        RouterLink link = new RouterLink(target);
        link.addClassName("sc-nav-link");
        link.add(icon.create(), new Span(text));
        return link;
    }

    private void rebuildUserMenu(User user) {
        userBar.removeAll();

        Avatar avatar = new Avatar(user.getName());
        avatar.setWidth("32px");
        avatar.setHeight("32px");
        if (user.getPhotoPath() != null && !user.getPhotoPath().isBlank()) {
            avatar.setImage(user.getPhotoPath());
        }

        Span nameSpan = new Span(user.getName());
        nameSpan.addClassName("sc-user-name");

        Span roleSpan = new Span("@" + user.getUsername() + " • " + user.getRole().name());
        roleSpan.addClassName("sc-user-role");

        Div meta = new Div(nameSpan, roleSpan);
        meta.addClassName("sc-user-meta");

        com.vaadin.flow.component.icon.Icon chevron = VaadinIcon.ANGLE_DOWN.create();
        chevron.setSize("14px");
        chevron.getStyle().set("color", "#64748B");

        Div trigger = new Div(avatar, meta, chevron);
        trigger.addClassName("sc-user-trigger");

        MenuBar menuBar = new MenuBar();
        menuBar.addThemeVariants(MenuBarVariant.LUMO_TERTIARY_INLINE);
        MenuItem rootItem = menuBar.addItem(trigger);

        SubMenu subMenu = rootItem.getSubMenu();
        subMenu.addItem(TITLE_PROFILE, e -> UI.getCurrent().navigate(ProfileView.class));
        subMenu.addItem("Keluar", e -> {
            AuthSession.logout();
            UI.getCurrent().navigate(LoginView.class);
        });

        userBar.add(menuBar);
    }
}
