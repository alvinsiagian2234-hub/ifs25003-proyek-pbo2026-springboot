package org.delcom.ifs25003springbootdefectwise.framework.view.analytics;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Pre;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25003springbootdefectwise.domain.entity.AiAnalysis;
import org.delcom.ifs25003springbootdefectwise.domain.entity.User;
import org.delcom.ifs25003springbootdefectwise.domain.enums.AiAnalysisStatus;
import org.delcom.ifs25003springbootdefectwise.domain.enums.UserRole;
import org.delcom.ifs25003springbootdefectwise.domain.exception.DomainException;
import org.delcom.ifs25003springbootdefectwise.framework.auth.AuthSession;
import org.delcom.ifs25003springbootdefectwise.framework.auth.RouteAccessGuard;
import org.delcom.ifs25003springbootdefectwise.framework.view.MainLayout;
import org.delcom.ifs25003springbootdefectwise.framework.view.components.UiHelper;
import org.delcom.ifs25003springbootdefectwise.usecase.ai.AiAnalysisUseCase;

import java.util.List;

@Route(value = "ai-analyses", layout = MainLayout.class)
@PageTitle("Riwayat Analisis AI — DefectWise")
public class AiAnalysisHistoryView extends VerticalLayout implements BeforeEnterObserver {

    private final AuthSession authSession;
    private final AiAnalysisUseCase aiAnalysisUseCase;
    private final Grid<AiAnalysis> grid = new Grid<>(AiAnalysis.class, false);
    private final Div emptyBox = UiHelper.emptyState(VaadinIcon.LIGHTBULB,
            "Belum ada riwayat analisis AI",
            "Buka halaman Detail Inspeksi untuk meminta analisis AI terhadap temuan kecacatan.");

    public AiAnalysisHistoryView(AuthSession authSession, AiAnalysisUseCase aiAnalysisUseCase) {
        this.authSession = authSession;
        this.aiAnalysisUseCase = aiAnalysisUseCase;
        addClassName("dw-page");
        setPadding(false);
        setSpacing(true);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (!RouteAccessGuard.enforceRole(authSession, event, UserRole.ADMIN, UserRole.QC_INSPECTOR)) {
            return;
        }
        buildOnce();
        refresh();
    }

    private void buildOnce() {
        if (getComponentCount() > 0) {
            return;
        }
        add(UiHelper.pageHeader("Riwayat & Review Analisis AI",
                "Audit metadata panggilan AI (provider, model, versi prompt) dan status tinjauan QC."));

        grid.addColumn(a -> "#" + a.id()).setHeader("ID").setAutoWidth(true);
        grid.addColumn(a -> "Inspeksi #" + a.inspectionId()).setHeader("Inspeksi").setAutoWidth(true);
        grid.addColumn(AiAnalysis::model).setHeader("Model").setAutoWidth(true);
        grid.addColumn(AiAnalysis::promptVersion).setHeader("Prompt").setAutoWidth(true);
        grid.addComponentColumn(a -> UiHelper.badgeForStatus(a.status().name())).setHeader("Status").setAutoWidth(true);
        grid.addColumn(a -> UiHelper.formatDateTime(a.createdAt())).setHeader("Waktu").setAutoWidth(true);
        grid.addComponentColumn(a -> {
            HorizontalLayout row = new HorizontalLayout();
            Button openInsp = new Button("Inspeksi", e -> UI.getCurrent().navigate("inspections/" + a.inspectionId()));
            openInsp.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_SMALL);
            row.add(openInsp);
            if (a.resultJson() != null) {
                Button preview = new Button("Preview", e -> openPreview(a));
                preview.addThemeVariants(ButtonVariant.LUMO_SMALL);
                row.add(preview);
            }
            return row;
        }).setHeader("Aksi").setAutoWidth(true);
        grid.setWidthFull();

        Div panel = new Div(grid, emptyBox);
        panel.addClassName("dw-panel");
        add(panel);
    }

    private void openPreview(AiAnalysis a) {
        User actor = authSession.requireCurrentUser();
        Dialog d = new Dialog();
        d.setHeaderTitle("Preview Analisis AI #" + a.id() + " (" + a.status() + ")");
        d.setWidth("640px");
        Pre pre = new Pre(a.resultJson());
        pre.addClassName("dw-mono");
        pre.getStyle().set("white-space", "pre-wrap").set("font-size", "0.82rem");
        d.add(pre);

        if (a.status() == AiAnalysisStatus.GENERATED) {
            Button approve = new Button("Setujui", e -> {
                try {
                    aiAnalysisUseCase.reviewAnalysis(actor, a.id(), true);
                    UiHelper.notifySuccess("Analisis disetujui.");
                    d.close();
                    refresh();
                } catch (DomainException ex) {
                    UiHelper.notifyError(ex.getMessage());
                }
            });
            approve.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SUCCESS);
            Button reject = new Button("Tolak", e -> {
                try {
                    aiAnalysisUseCase.reviewAnalysis(actor, a.id(), false);
                    UiHelper.notifyInfo("Analisis ditolak.");
                    d.close();
                    refresh();
                } catch (DomainException ex) {
                    UiHelper.notifyError(ex.getMessage());
                }
            });
            reject.addThemeVariants(ButtonVariant.LUMO_ERROR);
            d.getFooter().add(reject, approve);
        }
        d.getFooter().add(new Button("Tutup", e -> d.close()));
        d.open();
    }

    private void refresh() {
        List<AiAnalysis> items = aiAnalysisUseCase.listAll(authSession.requireCurrentUser());
        grid.setItems(items);
        grid.setVisible(!items.isEmpty());
        emptyBox.setVisible(items.isEmpty());
    }
}
