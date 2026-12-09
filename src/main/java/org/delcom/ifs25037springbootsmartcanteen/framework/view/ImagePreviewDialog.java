package org.delcom.ifs25037springbootsmartcanteen.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.icon.VaadinIcon;

public class ImagePreviewDialog extends Dialog {
    private boolean zoomed = false;

    public ImagePreviewDialog(String title, String imageUrl) {
        setWidth("min(760px, 94vw)");
        setCloseOnEsc(true);
        setCloseOnOutsideClick(true);

        getHeader().add(PageCard.dialogHeader(title, "Klik gambar untuk zoom"));

        Image image = new Image(imageUrl, title);
        image.getStyle()
                .set("max-width", "100%")
                .set("max-height", "62vh")
                .set("object-fit", "contain")
                .set("transition", "transform 0.2s ease")
                .set("cursor", "zoom-in")
                .set("transform", "scale(1.0)");

        Div container = new Div(image);
        container.getStyle()
                .set("display", "flex")
                .set("justify-content", "center")
                .set("align-items", "center")
                .set("overflow", "auto")
                .set("padding", "0.75rem")
                .set("min-height", "280px")
                .set("background", "#F9FAFB")
                .set("border-radius", "8px");

        Button zoomOutBtn = new Button("Perkecil", VaadinIcon.SEARCH_MINUS.create());
        Button zoomInBtn = new Button("Perbesar", VaadinIcon.SEARCH_PLUS.create());
        Button closeBtn = new Button("Tutup", e -> close());
        closeBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        Runnable applyZoom = () -> {
            if (zoomed) {
                image.getStyle().set("transform", "scale(1.8)").set("cursor", "zoom-out");
            } else {
                image.getStyle().set("transform", "scale(1.0)").set("cursor", "zoom-in");
            }
            zoomOutBtn.setEnabled(zoomed);
            zoomInBtn.setEnabled(!zoomed);
        };

        image.addClickListener(e -> {
            zoomed = !zoomed;
            applyZoom.run();
        });
        zoomOutBtn.addClickListener(e -> {
            zoomed = false;
            applyZoom.run();
        });
        zoomInBtn.addClickListener(e -> {
            zoomed = true;
            applyZoom.run();
        });

        applyZoom.run();

        add(container);
        getFooter().add(zoomOutBtn, zoomInBtn, closeBtn);
    }
}
