package org.delcom.ifs25037springbootsmartcanteen.framework.view;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.router.RouterLink;
import org.delcom.ifs25037springbootsmartcanteen.domain.exception.ValidationException;

/** Komponen UI bersama untuk halaman autentikasi (login dan registrasi). */
final class AuthViewSupport {

    private static final String CSS_COLOR = "color";
    private static final String CSS_MARGIN_TOP = "margin-top";

    private AuthViewSupport() {
    }

    @FunctionalInterface
    interface SubmitAction {
        void run() throws ValidationException;
    }

    static void stylePage(VerticalLayout page) {
        page.setSizeFull();
        page.getElement().setAttribute("role", "main");
        page.setPadding(true);
        page.setAlignItems(FlexComponent.Alignment.CENTER);
        page.setJustifyContentMode(FlexComponent.JustifyContentMode.CENTER);
        page.addClassName("sc-auth-bg");
    }

    static VerticalLayout createCard(String gap) {
        VerticalLayout card = new VerticalLayout();
        card.addClassName("sc-auth-card");
        card.setWidth("340px");
        card.setMaxWidth("92vw");
        card.setPadding(false);
        card.setSpacing(false);
        card.getStyle().set("gap", gap);
        return card;
    }

    static VerticalLayout createHeader(String subtitleText, String marginTop, String marginBottom) {
        Div logoIcon = BrandLogo.createIcon(34);
        H1 brandText = new H1("SmartCanteen");
        brandText.addClassName("sc-auth-brand-text");

        Div logoRow = new Div(logoIcon, brandText);
        logoRow.addClassName("sc-auth-logo-row");

        Span subtitle = new Span(subtitleText);
        subtitle.getStyle()
                .set("font-size", "0.78rem")
                .set(CSS_COLOR, "#475569")
                .set("text-align", "center")
                .set(CSS_MARGIN_TOP, marginTop)
                .set("margin-bottom", marginBottom);

        VerticalLayout header = new VerticalLayout(logoRow, subtitle);
        header.setPadding(false);
        header.setSpacing(false);
        header.setWidthFull();
        header.setAlignItems(FlexComponent.Alignment.CENTER);
        return header;
    }

    static ProgressBar createProgressBar() {
        ProgressBar progressBar = new ProgressBar();
        progressBar.setIndeterminate(true);
        progressBar.setVisible(false);
        return progressBar;
    }

    static Button createSubmitButton(String text, String marginTop) {
        Button button = new Button(text);
        button.setWidthFull();
        button.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        button.addClassName("sc-auth-signin-btn");
        button.addClickShortcut(Key.ENTER);
        button.getStyle().set(CSS_MARGIN_TOP, marginTop);
        return button;
    }

    static Div createFooter(String prompt, String linkText, Class<? extends Component> target) {
        Div footer = new Div();
        footer.getStyle()
                .set("text-align", "center")
                .set("width", "100%")
                .set("font-size", "0.76rem")
                .set(CSS_COLOR, "#64748B")
                .set(CSS_MARGIN_TOP, "0.45rem");
        footer.add(prompt);
        RouterLink link = new RouterLink(linkText, target);
        link.getStyle().set(CSS_COLOR, "#2563EB").set("text-decoration", "none").set("font-weight", "500");
        footer.add(link);
        return footer;
    }

    static void submit(ProgressBar progressBar, Button button, SubmitAction action) {
        progressBar.setVisible(true);
        button.setEnabled(false);
        try {
            action.run();
        } catch (ValidationException ex) {
            Notification.show(ex.getMessage(), 3500, Notification.Position.TOP_END)
                    .addThemeVariants(NotificationVariant.LUMO_ERROR);
            progressBar.setVisible(false);
            button.setEnabled(true);
        }
    }

    static void notifySuccess(String message) {
        Notification.show(message, 2500, Notification.Position.TOP_END)
                .addThemeVariants(NotificationVariant.LUMO_SUCCESS);
    }
}
