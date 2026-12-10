package org.delcom.ifs25037springbootsmartcanteen.framework.view;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.page.LoadingIndicatorConfiguration;
import com.vaadin.flow.server.ServiceInitEvent;
import com.vaadin.flow.server.VaadinServiceInitListener;
import org.springframework.stereotype.Component;

@Component
public class LoadingIndicatorInitListener implements VaadinServiceInitListener {

    @Override
    public void serviceInit(ServiceInitEvent event) {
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
