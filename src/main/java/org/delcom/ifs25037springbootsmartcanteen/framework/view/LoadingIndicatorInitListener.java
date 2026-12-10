package org.delcom.ifs25037springbootsmartcanteen.framework.view;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.page.LoadingIndicatorConfiguration;
import com.vaadin.flow.server.ServiceInitEvent;
import com.vaadin.flow.server.VaadinServiceInitListener;
import org.springframework.stereotype.Component;

@Component
public class LoadingIndicatorInitListener implements VaadinServiceInitListener {

    // Layar pembuka di HTML awal; disembunyikan CSS begitu tampilan Vaadin muncul (cadangan: 8 detik)
    private static final String SPLASH = """
            <style>
              #sc-splash { position: fixed; inset: 0; z-index: 10; display: flex; align-items: center;
                justify-content: center; background: #F8FAFC; color: #0F172A; pointer-events: none;
                font: 700 2.5rem system-ui, sans-serif; animation: sc-splash-out 0s 8s forwards; }
              body:has(vaadin-app-layout, vaadin-text-field) #sc-splash { display: none; }
              @keyframes sc-splash-out { to { visibility: hidden; } }
            </style>
            <div id="sc-splash" aria-hidden="true">SmartCanteen</div>
            """;

    @Override
    public void serviceInit(ServiceInitEvent event) {
        event.addIndexHtmlRequestListener(response ->
                response.getDocument().body().prepend(SPLASH));
        event.getSource().addUIInitListener(uiInitEvent -> {
            UI ui = uiInitEvent.getUI();
            LoadingIndicatorConfiguration config = ui.getLoadingIndicatorConfiguration();
            config.setApplyDefaultTheme(false);
            config.setFirstDelay(150);
            config.setSecondDelay(600);
            config.setThirdDelay(1500);
            // Indikator koneksi bawaan Vaadin berada di luar landmark (aturan axe "region")
            ui.getPage().executeJs(
                    "const el = document.querySelector('vaadin-connection-indicator');"
                    + "if (el) { el.setAttribute('role', 'region');"
                    + "el.setAttribute('aria-label', 'Status koneksi'); }");
        });
    }
}
