package org.delcom.ifs25003springbootdefectwise.framework.view;

import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Main;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.ErrorParameter;
import com.vaadin.flow.router.HasErrorParameter;
import com.vaadin.flow.router.NotFoundException;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.RouterLink;
import org.delcom.ifs25003springbootdefectwise.framework.view.dashboard.DashboardView;

/**
 * Halaman 404 kustom. Halaman error bawaan Vaadin tidak punya landmark main dan heading h1,
 * sehingga terdeteksi sebagai pelanggaran Axe.
 */
@PageTitle("Halaman Tidak Ditemukan — DefectWise")
public class NotFoundView extends Main implements HasErrorParameter<NotFoundException> {

    @Override
    public int setErrorParameter(BeforeEnterEvent event, ErrorParameter<NotFoundException> parameter) {
        addClassName("dw-auth-shell");

        VerticalLayout card = new VerticalLayout();
        card.addClassName("dw-auth-card");
        card.setPadding(false);
        card.setSpacing(true);

        H1 title = new H1("Halaman tidak ditemukan");
        title.getStyle().set("font-size", "1.35rem").set("margin", "0.25rem 0 0");
        Paragraph info = new Paragraph("Alamat yang Anda buka tidak tersedia di DefectWise.");
        info.addClassName("dw-page-subtitle");
        RouterLink home = new RouterLink("Kembali ke Dashboard", DashboardView.class);

        card.add(title, info, home);
        add(card);
        return 404;
    }
}