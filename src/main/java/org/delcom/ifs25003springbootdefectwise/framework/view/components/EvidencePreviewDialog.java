package org.delcom.ifs25003springbootdefectwise.framework.view.components;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.server.streams.DownloadHandler;
import com.vaadin.flow.server.streams.DownloadResponse;

import java.io.ByteArrayInputStream;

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
                .set("border-radius", "6px");
        dialog.add(img);

        Button close = new Button("Tutup", e -> dialog.close());
        dialog.getFooter().add(close);
        dialog.open();
    }
}
