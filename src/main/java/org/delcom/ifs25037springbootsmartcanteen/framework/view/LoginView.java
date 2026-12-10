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

@Route("login")
@PageTitle("Masuk | SmartCanteen")
public class LoginView extends VerticalLayout implements BeforeEnterObserver {
    private static final String CSS_COLOR = "color";
    private static final String CSS_MARGIN_TOP = "margin-top";

    private final AuthUseCase authUseCase;
    private final IUserRepository userRepository;

    public LoginView(AuthUseCase authUseCase, IUserRepository userRepository) {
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
        card.getStyle().set("gap", "0.72rem");

        Div logoIcon = BrandLogo.createIcon(34);
        Span brandText = new Span("SmartCanteen");
        brandText.addClassName("sc-auth-brand-text");

        Div logoRow = new Div(logoIcon, brandText);
        logoRow.addClassName("sc-auth-logo-row");

        Span subtitle = new Span("Gunakan kredensial akun untuk melanjutkan");
        subtitle.getStyle()
                .set("font-size", "0.78rem")
                .set(CSS_COLOR, "#475569")
                .set("text-align", "center")
                .set(CSS_MARGIN_TOP, "0.3rem")
                .set("margin-bottom", "0.45rem");

        VerticalLayout header = new VerticalLayout(logoRow, subtitle);
        header.setPadding(false);
        header.setSpacing(false);
        header.setWidthFull();
        header.setAlignItems(FlexComponent.Alignment.CENTER);

        TextField usernameField = new TextField("Username");
        usernameField.setWidthFull();
        usernameField.setPlaceholder("ifs25037");
        usernameField.getElement().executeJs("this.inputElement.id = 'login-username'");

        PasswordField passwordField = new PasswordField("Password");
        passwordField.setWidthFull();
        passwordField.setPlaceholder("••••••••••");
        passwordField.getElement().executeJs("this.inputElement.id = 'login-password'");

        ProgressBar progressBar = new ProgressBar();
        progressBar.setIndeterminate(true);
        progressBar.setVisible(false);

        Button loginButton = new Button("Masuk");
        loginButton.setId("login-submit");
        loginButton.setWidthFull();
        loginButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        loginButton.addClassName("sc-auth-signin-btn");
        loginButton.addClickShortcut(Key.ENTER);
        loginButton.getStyle().set(CSS_MARGIN_TOP, "0.55rem");

        loginButton.addClickListener(event -> {
            progressBar.setVisible(true);
            loginButton.setEnabled(false);
            try {
                User user = authUseCase.login(usernameField.getValue(), passwordField.getValue());
                AuthSession.login(user, true);
                Notification.show("Selamat datang, " + user.getName(), 2500, Notification.Position.TOP_END)
                        .addThemeVariants(NotificationVariant.LUMO_SUCCESS);
                UI.getCurrent().navigate("");
            } catch (ValidationException ex) {
                Notification.show(ex.getMessage(), 3500, Notification.Position.TOP_END)
                        .addThemeVariants(NotificationVariant.LUMO_ERROR);
                progressBar.setVisible(false);
                loginButton.setEnabled(true);
            }
        });

        Div registerFooter = new Div();
        registerFooter.getStyle()
                .set("text-align", "center")
                .set("width", "100%")
                .set("font-size", "0.76rem")
                .set(CSS_COLOR, "#64748B")
                .set(CSS_MARGIN_TOP, "0.45rem");
        registerFooter.add("Belum punya akun? ");
        RouterLink regLink = new RouterLink("Daftar Akun Kantin", RegisterView.class);
        regLink.getStyle().set(CSS_COLOR, "#4F7DF3").set("text-decoration", "none").set("font-weight", "500");
        registerFooter.add(regLink);

        card.add(header, usernameField, passwordField, progressBar, loginButton, registerFooter);
        add(card);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (AuthSession.currentUser(userRepository).isPresent()) {
            event.forwardTo("");
        }
    }
}
