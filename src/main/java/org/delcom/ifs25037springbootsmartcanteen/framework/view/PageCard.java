package org.delcom.ifs25037springbootsmartcanteen.framework.view;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;

public final class PageCard {
    private static final String CSS_FONT_SIZE = "font-size";
    private static final String CSS_COLOR = "color";

    private PageCard() {
    }

    public static VerticalLayout create(String title, String subtitle, Component... content) {
        VerticalLayout card = new VerticalLayout();
        card.addClassName("sc-page-card");
        card.setWidthFull();
        card.setSpacing(true);

        if (title != null && !title.isBlank()) {
            H2 heading = new H2(title);
            heading.getStyle()
                    .set("margin", "0")
                    .set(CSS_FONT_SIZE, "1.12rem")
                    .set("font-weight", "700")
                    .set(CSS_COLOR, "#0F172A");
            Div header = new Div(heading);
            if (subtitle != null && !subtitle.isBlank()) {
                Span sub = new Span(subtitle);
                sub.getStyle()
                        .set(CSS_COLOR, "#64748B")
                        .set(CSS_FONT_SIZE, "0.84rem")
                        .set("display", "block")
                        .set("margin-top", "0.15rem");
                header.add(sub);
            }
            card.add(header);
        }

        for (Component comp : content) {
            card.add(comp);
        }
        return card;
    }

    public static Div kpiCard(String label, String value, String subtext) {
        Div card = new Div();
        card.addClassName("sc-kpi-card");

        Span lbl = new Span(label);
        lbl.addClassName("sc-kpi-label");

        Div val = new Div(new Span(value));
        val.addClassName("sc-kpi-value");

        Span sub = new Span(subtext);
        sub.addClassName("sc-kpi-sub");

        card.add(lbl, val, sub);
        return card;
    }

    public static HorizontalLayout dialogHeader(String titleText, String badgeText) {
        HorizontalLayout header = new HorizontalLayout();
        header.setWidthFull();
        header.setAlignItems(FlexComponent.Alignment.CENTER);
        header.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);

        Span title = new Span(titleText);
        title.getStyle().set("font-weight", "600").set(CSS_FONT_SIZE, "1.02rem").set(CSS_COLOR, "#FFFFFF");
        header.add(title);

        if (badgeText != null && !badgeText.isBlank()) {
            Span badge = new Span(badgeText);
            badge.addClassName("sc-dialog-badge");
            header.add(badge);
        }
        return header;
    }
}
