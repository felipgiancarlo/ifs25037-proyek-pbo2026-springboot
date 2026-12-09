package org.delcom.ifs25037springbootsmartcanteen;

import com.github.mvysny.kaributesting.v10.MockVaadin;
import com.github.mvysny.kaributesting.v10.Routes;
import com.github.mvysny.kaributesting.v10.spring.MockSpringServlet;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.spring.SpringServlet;
import kotlin.jvm.functions.Function0;
import org.delcom.ifs25037springbootsmartcanteen.framework.view.DashboardView;
import org.delcom.ifs25037springbootsmartcanteen.framework.view.LoginView;
import org.delcom.ifs25037springbootsmartcanteen.framework.view.PredictionView;
import org.delcom.ifs25037springbootsmartcanteen.framework.view.ProfileView;
import org.delcom.ifs25037springbootsmartcanteen.framework.view.RegisterView;
import org.delcom.ifs25037springbootsmartcanteen.framework.view.UsersView;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;

import static com.github.mvysny.kaributesting.v10.LocatorJ._assertOne;
import static com.github.mvysny.kaributesting.v10.LocatorJ._click;
import static com.github.mvysny.kaributesting.v10.LocatorJ._get;
import static com.github.mvysny.kaributesting.v10.LocatorJ._setValue;

@SpringBootTest
@ActiveProfiles("test")
class AppTest {

    private static Routes routes;

    @Autowired
    private ApplicationContext ctx;

    @BeforeAll
    static void discoverRoutes() {
        routes = new Routes().autoDiscoverViews("org.delcom.ifs25037springbootsmartcanteen.framework.view");
    }

    @BeforeEach
    void setupVaadin() {
        Function0<UI> uiFactory = UI::new;
        SpringServlet servlet = new MockSpringServlet(routes, ctx, uiFactory);
        MockVaadin.setup(uiFactory, servlet);
    }

    @AfterEach
    void tearDownVaadin() {
        MockVaadin.tearDown();
    }

    @Test
    void testUnauthenticatedRedirectsToLoginAndRegisterLoads() {
        UI.getCurrent().navigate("");
        _assertOne(LoginView.class);
        _assertOne(Button.class, spec -> spec.withId("login-submit"));

        UI.getCurrent().navigate("register");
        _assertOne(RegisterView.class);
    }

    @Test
    void testAdminLoginAndProtectedViewsNavigation() {
        UI.getCurrent().navigate("login");
        _assertOne(LoginView.class);

        TextField usernameField = _get(TextField.class, spec -> spec.withLabel("Username"));
        PasswordField passwordField = _get(PasswordField.class, spec -> spec.withLabel("Password"));
        Button submitButton = _get(Button.class, spec -> spec.withId("login-submit"));

        _setValue(usernameField, "admin");
        _setValue(passwordField, "admin1234");
        _click(submitButton);

        _assertOne(DashboardView.class);

        UI.getCurrent().navigate("prediction");
        _assertOne(PredictionView.class);

        UI.getCurrent().navigate("profile");
        _assertOne(ProfileView.class);

        UI.getCurrent().navigate("users");
        _assertOne(UsersView.class);
    }
}
