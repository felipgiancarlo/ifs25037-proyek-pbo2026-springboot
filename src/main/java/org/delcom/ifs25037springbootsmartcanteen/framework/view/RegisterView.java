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

@Route("register")
@PageTitle("Daftar | SmartCanteen")
public class RegisterView extends VerticalLayout implements BeforeEnterObserver {

    private final IUserRepository userRepository;

    public RegisterView(AuthUseCase authUseCase, IUserRepository userRepository) {
        this.userRepository = userRepository;

        AuthViewSupport.stylePage(this);
        VerticalLayout card = AuthViewSupport.createCard("0.65rem");
        VerticalLayout header = AuthViewSupport.createHeader(
                "Daftarkan akun stan kantin baru", "0.25rem", "0.35rem");

        TextField usernameField = new TextField("Username");
        usernameField.setWidthFull();
        usernameField.setPlaceholder("Minimal 3 karakter");

        TextField nameField = new TextField("Nama Lengkap / Stan");
        nameField.setWidthFull();
        nameField.setPlaceholder("Mis. Stan Melati");

        PasswordField passwordField = new PasswordField("Password");
        passwordField.setWidthFull();
        passwordField.setPlaceholder("Minimal 8 karakter");

        ProgressBar progressBar = AuthViewSupport.createProgressBar();

        Button registerBtn = AuthViewSupport.createSubmitButton("Daftar", "0.45rem");
        registerBtn.addClickListener(event -> AuthViewSupport.submit(progressBar, registerBtn, () -> {
            User created = authUseCase.register(
                    usernameField.getValue(),
                    nameField.getValue(),
                    passwordField.getValue()
            );
            AuthSession.login(created, true);
            AuthViewSupport.notifySuccess("Registrasi berhasil! Selamat datang, " + created.getName());
            UI.getCurrent().navigate("");
        }));

        Div loginFooter = AuthViewSupport.createFooter(
                "Sudah punya akun? ", "Masuk di sini", LoginView.class);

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
