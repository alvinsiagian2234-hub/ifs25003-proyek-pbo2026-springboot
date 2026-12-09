package org.delcom.ifs25003springbootdefectwise.framework.view.components;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.server.streams.DownloadHandler;
import com.vaadin.flow.server.streams.DownloadResponse;

import java.io.ByteArrayInputStream;
import java.util.concurrent.atomic.AtomicBoolean;

public final class EvidencePreviewDialog {

    private EvidencePreviewDialog() {
    }

    public static void open(String title, byte[] imageBytes) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle(title);
        dialog.setMaxWidth("90vw");
        dialog.setMaxHeight("90vh");

        DownloadHandler handler = DownloadHandler.fromInputStream(event ->
                new DownloadResponse(new ByteArrayInputStream(imageBytes), "evidence.png", "image/png", imageBytes.length));
        Image img = new Image(handler, title);
        img.getStyle()
                .set("max-width", "100%")
                .set("max-height", "72vh")
                .set("object-fit", "contain")
                .set("border-radius", "6px")
                .set("transition", "transform 0.2s ease")
                .set("transform-origin", "center center")
                .set("transform", "scale(1.0)")
                .set("cursor", "zoom-in");

        Div viewport = new Div(img);
        viewport.getStyle()
                .set("overflow", "auto")
                .set("max-height", "74vh")
                .set("display", "flex")
                .set("justify-content", "center")
                .set("align-items", "center");

        AtomicBoolean zoomed = new AtomicBoolean(false);
        Button zoomBtn = new Button("Zoom 1.8x", VaadinIcon.SEARCH_PLUS.create());
        Runnable toggleZoom = () -> {
            boolean next = !zoomed.get();
            zoomed.set(next);
            img.getStyle()
                    .set("transform", next ? "scale(1.8)" : "scale(1.0)")
                    .set("cursor", next ? "zoom-out" : "zoom-in");
            zoomBtn.setText(next ? "Zoom 1.0x" : "Zoom 1.8x");
            zoomBtn.setIcon(next ? VaadinIcon.SEARCH_MINUS.create() : VaadinIcon.SEARCH_PLUS.create());
        };
        zoomBtn.addClickListener(e -> toggleZoom.run());
        img.addClickListener(e -> toggleZoom.run());

        dialog.add(viewport);

        Button close = new Button("Tutup", e -> dialog.close());
        dialog.getFooter().add(zoomBtn, close);
        dialog.open();
    }
}
