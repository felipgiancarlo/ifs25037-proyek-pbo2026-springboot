package org.delcom.ifs25037springbootsmartcanteen.framework.view;

import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.User;
import org.delcom.ifs25037springbootsmartcanteen.domain.exception.ValidationException;
import org.delcom.ifs25037springbootsmartcanteen.domain.repository.IUserRepository;
import org.delcom.ifs25037springbootsmartcanteen.framework.auth.AuthSession;
import org.delcom.ifs25037springbootsmartcanteen.usecase.AuthUseCase;

@Route("register")
@PageTitle("Daftar | SmartCanteen")
public class RegisterView extends VerticalLayout implements BeforeEnterObserver {
    private static final String CSS_COLOR = "color";
    private static final String CSS_MARGIN_TOP = "margin-top";

    private final AuthUseCase authUseCase;
    private final IUserRepository userRepository;

    public RegisterView(AuthUseCase authUseCase, IUserRepository userRepository) {
        this.authUseCase = authUseCase;
        this.userRepository = userRepository;

        setSizeFull();
        setPadding(true);
        setAlignItems(FlexComponent.Alignment.CENTER);
        setJustifyContentMode(FlexComponent.JustifyContentMode.CENTER);
        addClassName("sc-auth-bg");

        VerticalLayout card = new VerticalLayout();
        card.addClassName("sc-auth-card");
        card.setWidth("340px");
        card.setMaxWidth("92vw");
        card.setPadding(false);
        card.setSpacing(false);
        card.getStyle().set("gap", "0.65rem");

        Div logoIcon = BrandLogo.createIcon(34);
        Span brandText = new Span("SmartCanteen");
        brandText.addClassName("sc-auth-brand-text");

        Div logoRow = new Div(logoIcon, brandText);
        logoRow.addClassName("sc-auth-logo-row");

        Span subtitle = new Span("Daftarkan akun stan kantin baru");
        subtitle.getStyle()
                .set("font-size", "0.78rem")
                .set(CSS_COLOR, "#475569")
                .set("text-align", "center")
                .set(CSS_MARGIN_TOP, "0.25rem")
                .set("margin-bottom", "0.35rem");

        VerticalLayout header = new VerticalLayout(logoRow, subtitle);
        header.setPadding(false);
        header.setSpacing(false);
        header.setWidthFull();
        header.setAlignItems(FlexComponent.Alignment.CENTER);

        TextField usernameField = new TextField("Username");
        usernameField.setWidthFull();
        usernameField.setPlaceholder("Minimal 3 karakter");

        TextField nameField = new TextField("Nama Lengkap / Stan");
        nameField.setWidthFull();
        nameField.setPlaceholder("Mis. Stan Melati");

        PasswordField passwordField = new PasswordField("Password");
        passwordField.setWidthFull();
        passwordField.setPlaceholder("Minimal 8 karakter");

        ProgressBar progressBar = new ProgressBar();
        progressBar.setIndeterminate(true);
        progressBar.setVisible(false);

        Button registerBtn = new Button("Daftar");
        registerBtn.setWidthFull();
        registerBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        registerBtn.addClassName("sc-auth-signin-btn");
        registerBtn.addClickShortcut(Key.ENTER);
        registerBtn.getStyle().set(CSS_MARGIN_TOP, "0.45rem");

        registerBtn.addClickListener(event -> {
            progressBar.setVisible(true);
            registerBtn.setEnabled(false);
            try {
                User created = authUseCase.register(
                        usernameField.getValue(),
                        nameField.getValue(),
                        passwordField.getValue()
                );
                AuthSession.login(created, true);
                Notification.show("Registrasi berhasil! Selamat datang, " + created.getName(),
                        2500, Notification.Position.TOP_END).addThemeVariants(NotificationVariant.LUMO_SUCCESS);
                UI.getCurrent().navigate("");
            } catch (ValidationException ex) {
                Notification.show(ex.getMessage(), 3500, Notification.Position.TOP_END)
                        .addThemeVariants(NotificationVariant.LUMO_ERROR);
                progressBar.setVisible(false);
                registerBtn.setEnabled(true);
            }
        });

        Div loginFooter = new Div();
        loginFooter.getStyle()
                .set("text-align", "center")
                .set("width", "100%")
                .set("font-size", "0.76rem")
                .set(CSS_COLOR, "#64748B")
                .set(CSS_MARGIN_TOP, "0.45rem");
        loginFooter.add("Sudah punya akun? ");
        RouterLink loginLink = new RouterLink("Masuk di sini", LoginView.class);
        loginLink.getStyle().set(CSS_COLOR, "#4F7DF3").set("text-decoration", "none").set("font-weight", "500");
        loginFooter.add(loginLink);

        card.add(header, usernameField, nameField, passwordField, progressBar, registerBtn, loginFooter);
        add(card);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (AuthSession.currentUser(userRepository).isPresent()) {
            event.forwardTo("");
        }
    }
}
