package org.delcom.ifs25037springbootsmartcanteen.framework.view;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.User;
import org.delcom.ifs25037springbootsmartcanteen.domain.repository.IUserRepository;
import org.delcom.ifs25037springbootsmartcanteen.framework.auth.AuthSession;
import org.delcom.ifs25037springbootsmartcanteen.usecase.AuthUseCase;

@Route("login")
@PageTitle("Masuk | SmartCanteen")
public class LoginView extends VerticalLayout implements BeforeEnterObserver {

    private final IUserRepository userRepository;

    public LoginView(AuthUseCase authUseCase, IUserRepository userRepository) {
        this.userRepository = userRepository;

        AuthViewSupport.stylePage(this);
        VerticalLayout card = AuthViewSupport.createCard("0.72rem");
        VerticalLayout header = AuthViewSupport.createHeader(
                "Gunakan kredensial akun untuk melanjutkan", "0.3rem", "0.45rem");

        TextField usernameField = new TextField("Username");
        usernameField.setWidthFull();
        usernameField.setPlaceholder("ifs25037");
        usernameField.getElement().executeJs("this.inputElement.id = 'login-username'");

        PasswordField passwordField = new PasswordField("Password");
        passwordField.setWidthFull();
        passwordField.setPlaceholder("••••••••••");
        passwordField.getElement().executeJs("this.inputElement.id = 'login-password'");

        ProgressBar progressBar = AuthViewSupport.createProgressBar();

        Button loginButton = AuthViewSupport.createSubmitButton("Masuk", "0.55rem");
        loginButton.setId("login-submit");
        loginButton.addClickListener(event -> AuthViewSupport.submit(progressBar, loginButton, () -> {
            User user = authUseCase.login(usernameField.getValue(), passwordField.getValue());
            AuthSession.login(user, true);
            AuthViewSupport.notifySuccess("Selamat datang, " + user.getName());
            UI.getCurrent().navigate("");
        }));

        Div registerFooter = AuthViewSupport.createFooter(
                "Belum punya akun? ", "Daftar Akun Kantin", RegisterView.class);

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
