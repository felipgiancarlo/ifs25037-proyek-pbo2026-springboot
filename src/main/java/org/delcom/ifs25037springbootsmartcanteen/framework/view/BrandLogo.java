package org.delcom.ifs25037springbootsmartcanteen.framework.view;

import com.vaadin.flow.component.html.Div;

public final class BrandLogo {
    private static final String SMART_CANTEEN_SVG_TEMPLATE = """
            <svg width="%d" height="%d" viewBox="0 0 48 48" fill="none" xmlns="http://www.w3.org/2000/svg" aria-hidden="true">
              <defs>
                <linearGradient id="scLogoGrad" x1="4" y1="4" x2="44" y2="44" gradientUnits="userSpaceOnUse">
                  <stop offset="0%%" stop-color="#2563EB"/>
                  <stop offset="100%%" stop-color="#0EA5E9"/>
                </linearGradient>
              </defs>
              <rect x="2" y="2" width="44" height="44" rx="12" fill="url(#scLogoGrad)"/>
              <!-- Eco leaf (zero food waste) -->
              <path d="M31.5 11.5C26.5 11.5 23.2 14.5 22.8 18.8C27.2 18.8 30.8 16.2 31.5 11.5Z" fill="#34D399"/>
              <!-- Canteen bowl / plate -->
              <path d="M12 24H36C36 30.6 30.6 35.5 24 35.5C17.4 35.5 12 30.6 12 24Z" fill="#FFFFFF"/>
              <rect x="10" y="21.5" width="28" height="2.6" rx="1.3" fill="#E0F2FE"/>
              <!-- Smart prediction sparkline inside bowl -->
              <path d="M16.5 29.5L21 26.2L24.5 28.5L31 24.5" stroke="#2563EB" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"/>
              <circle cx="31" cy="24.5" r="1.8" fill="#10B981"/>
            </svg>
            """;

    private BrandLogo() {
    }

    public static Div createIcon(int sizePx) {
        Div icon = new Div();
        icon.getElement().setProperty("innerHTML", String.format(SMART_CANTEEN_SVG_TEMPLATE, sizePx, sizePx));
        icon.getStyle()
                .set("display", "inline-flex")
                .set("align-items", "center")
                .set("justify-content", "center")
                .set("flex-shrink", "0");
        return icon;
    }
}
