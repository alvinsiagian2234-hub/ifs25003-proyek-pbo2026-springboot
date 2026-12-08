package org.delcom.ifs25003springbootdefectwise.framework.view.inspections;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Pre;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.streams.DownloadHandler;
import com.vaadin.flow.server.streams.DownloadResponse;
import org.delcom.ifs25003springbootdefectwise.domain.entity.AiAnalysis;
import org.delcom.ifs25003springbootdefectwise.domain.entity.CorrectiveAction;
import org.delcom.ifs25003springbootdefectwise.domain.entity.DefectCategory;
import org.delcom.ifs25003springbootdefectwise.domain.entity.Inspection;
import org.delcom.ifs25003springbootdefectwise.domain.entity.InspectionFinding;
import org.delcom.ifs25003springbootdefectwise.domain.entity.ProductionBatch;
import org.delcom.ifs25003springbootdefectwise.domain.entity.User;
import org.delcom.ifs25003springbootdefectwise.domain.enums.AiAnalysisStatus;
import org.delcom.ifs25003springbootdefectwise.domain.enums.InspectionStatus;
import org.delcom.ifs25003springbootdefectwise.domain.enums.UserRole;
import org.delcom.ifs25003springbootdefectwise.domain.exception.DomainException;
import org.delcom.ifs25003springbootdefectwise.domain.valueobject.QualityMetrics;
import org.delcom.ifs25003springbootdefectwise.framework.auth.AuthSession;
import org.delcom.ifs25003springbootdefectwise.framework.view.MainLayout;
import org.delcom.ifs25003springbootdefectwise.framework.view.auth.LoginView;
import org.delcom.ifs25003springbootdefectwise.framework.view.components.EvidencePreviewDialog;
import org.delcom.ifs25003springbootdefectwise.framework.view.components.UiHelper;
import org.delcom.ifs25003springbootdefectwise.usecase.ai.AiAnalysisUseCase;
import org.delcom.ifs25003springbootdefectwise.usecase.auth.UserManagementUseCase;
import org.delcom.ifs25003springbootdefectwise.usecase.correctiveaction.CorrectiveActionUseCase;
import org.delcom.ifs25003springbootdefectwise.usecase.defect.DefectCategoryUseCase;
import org.delcom.ifs25003springbootdefectwise.usecase.inspection.InspectionUseCase;
import org.delcom.ifs25003springbootdefectwise.usecase.production.ProductionBatchUseCase;

import java.io.ByteArrayInputStream;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

@Route(value = "inspections", layout = MainLayout.class)
@PageTitle("Detail Inspeksi — DefectWise")
public class InspectionDetailView extends VerticalLayout implements HasUrlParameter<Integer> {

    private final AuthSession authSession;
    private final InspectionUseCase inspectionUseCase;
    private final ProductionBatchUseCase batchUseCase;
    private final DefectCategoryUseCase categoryUseCase;
    private final CorrectiveActionUseCase actionUseCase;
    private final AiAnalysisUseCase aiAnalysisUseCase;
    private final UserManagementUseCase userManagementUseCase;

    private Integer currentInspectionId;

    public InspectionDetailView(
            AuthSession authSession,
            InspectionUseCase inspectionUseCase,
            ProductionBatchUseCase batchUseCase,
            DefectCategoryUseCase categoryUseCase,
            CorrectiveActionUseCase actionUseCase,
            AiAnalysisUseCase aiAnalysisUseCase,
            UserManagementUseCase userManagementUseCase
    ) {
        this.authSession = authSession;
        this.inspectionUseCase = inspectionUseCase;
        this.batchUseCase = batchUseCase;
        this.categoryUseCase = categoryUseCase;
        this.actionUseCase = actionUseCase;
        this.aiAnalysisUseCase = aiAnalysisUseCase;
        this.userManagementUseCase = userManagementUseCase;
        addClassName("dw-page");
        setPadding(false);
        setSpacing(true);
    }

    @Override
    public void setParameter(BeforeEvent event, Integer parameter) {
        if (!authSession.isAuthenticated()) {
            event.rerouteTo(LoginView.class);
            return;
        }
        this.currentInspectionId = parameter;
        renderView();
    }

    private void renderView() {
        removeAll();
        User actor = authSession.requireCurrentUser();
        Inspection inspection;
        try {
            inspection = inspectionUseCase.getById(actor, currentInspectionId);
        } catch (DomainException ex) {
            UiHelper.notifyError(ex.getMessage());
            UI.getCurrent().navigate(InspectionListView.class);
            return;
        }

        ProductionBatch batch = batchUseCase.getById(actor, inspection.batchId());
        Map<Integer, String> catMap = categoryUseCase.listAll(actor).stream()
                .collect(Collectors.toMap(DefectCategory::id, c -> c.code() + " — " + c.name()));
        boolean isQcOrAdmin = actor.role() == UserRole.ADMIN || actor.role() == UserRole.QC_INSPECTOR;

        Button backBtn = new Button("Daftar Inspeksi", VaadinIcon.ARROW_LEFT.create(),
                e -> UI.getCurrent().navigate(InspectionListView.class));
        add(UiHelper.pageHeader("Detail Inspeksi #" + inspection.id() + " — " + batch.batchCode(),
                "Tipe: " + inspection.inspectionType() + " • Tanggal: " + UiHelper.formatDateTime(inspection.inspectedAt()), backBtn));

        // Workflow bar
        HorizontalLayout statusBar = new HorizontalLayout();
        statusBar.add(new Span("Status Inspeksi: "), UiHelper.badgeForStatus(inspection.inspectionStatus().name()));
        if (isQcOrAdmin && inspection.inspectionStatus() == InspectionStatus.DRAFT) {
            Button submitBtn = new Button("Submit Inspeksi", VaadinIcon.PAPERPLANE.create(), e ->
                    UiHelper.confirm("Submit Inspeksi?", "Setelah disubmit, inspeksi tidak dapat diedit bebas.", "Submit", false, () -> {
                        try {
                            inspectionUseCase.submit(actor, inspection.id());
                            UiHelper.notifySuccess("Inspeksi berhasil disubmit.");
                            renderView();
                        } catch (DomainException ex) {
                            UiHelper.notifyError(ex.getMessage());
                        }
                    }));
            submitBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SMALL);
            statusBar.add(submitBtn);
        }
        if (isQcOrAdmin && inspection.inspectionStatus() == InspectionStatus.SUBMITTED) {
            Button reviewBtn = new Button("Tandai Reviewed (Final)", VaadinIcon.CHECK_CIRCLE.create(), e -> {
                try {
                    inspectionUseCase.review(actor, inspection.id());
                    UiHelper.notifySuccess("Inspeksi ditandai REVIEWED.");
                    renderView();
                } catch (DomainException ex) {
                    UiHelper.notifyError(ex.getMessage());
                }
            });
            reviewBtn.addThemeVariants(ButtonVariant.LUMO_SUCCESS, ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SMALL);
            statusBar.add(reviewBtn);
        }
        if (isQcOrAdmin) {
            Button createCaBtn = new Button("Buat Corrective Action", VaadinIcon.TOOLS.create(),
                    e -> openCreateActionDialog(inspection.id(), null, "", ""));
            createCaBtn.addThemeVariants(ButtonVariant.LUMO_SMALL);
            statusBar.add(createCaBtn);
        }
        add(statusBar);

        // Metrics
        QualityMetrics qm = new QualityMetrics(inspection.inspectedQuantity(), inspection.acceptedQuantity(),
                inspection.reworkQuantity(), inspection.rejectedQuantity());
        Div kpiGrid = new Div(
                UiHelper.metricCard("Unit Diperiksa", String.valueOf(inspection.inspectedQuantity()),
                        "Produksi aktual batch: " + batch.producedQuantity()),
                UiHelper.metricCard("Diterima (Accepted)", String.valueOf(inspection.acceptedQuantity()),
                        QualityMetrics.formatRate(qm.acceptanceRate())),
                UiHelper.metricCard("Perlu Rework", String.valueOf(inspection.reworkQuantity()),
                        QualityMetrics.formatRate(qm.reworkRate())),
                UiHelper.metricCard("Ditolak (Rejected)", String.valueOf(inspection.rejectedQuantity()),
                        QualityMetrics.formatRate(qm.rejectionRate()))
        );
        kpiGrid.addClassName("dw-kpi-grid");
        add(kpiGrid);

        if (inspection.notes() != null && !inspection.notes().isBlank()) {
            Div noteBox = new Div(new Span("Catatan Inspeksi: " + inspection.notes()));
            noteBox.addClassNames("dw-alert", "dw-alert-info");
            add(noteBox);
        }

        // Findings Table
        List<InspectionFinding> findings = inspectionUseCase.getFindings(actor, inspection.id());
        Div findingsPanel = new Div();
        findingsPanel.addClassName("dw-panel");
        H3 fHead = new H3("Daftar Temuan Kecacatan (" + findings.size() + ")");
        fHead.getStyle().set("margin", "0 0 0.75rem").set("font-size", "1.02rem");
        findingsPanel.add(fHead);

        if (findings.isEmpty()) {
            findingsPanel.add(UiHelper.emptyState(VaadinIcon.CHECK, "Tidak ada temuan kecacatan",
                    "Inspeksi ini tidak memiliki catatan temuan kecacatan."));
        } else {
            Grid<InspectionFinding> fGrid = new Grid<>(InspectionFinding.class, false);
            fGrid.addColumn(f -> catMap.getOrDefault(f.defectCategoryId(), "#" + f.defectCategoryId())).setHeader("Kategori").setAutoWidth(true);
            fGrid.addColumn(InspectionFinding::affectedQuantity).setHeader("Unit Terdampak").setAutoWidth(true);
            fGrid.addComponentColumn(f -> UiHelper.badgeForStatus(f.severity().name())).setHeader("Severity").setAutoWidth(true);
            fGrid.addColumn(InspectionFinding::description).setHeader("Deskripsi").setFlexGrow(1);
            fGrid.addComponentColumn(f -> {
                if (f.evidencePath() == null || f.evidencePath().isBlank()) {
                    return new Span("—");
                }
                try {
                    byte[] bytes = inspectionUseCase.loadEvidence(actor, inspection.id(), f.id());
                    DownloadHandler dh = DownloadHandler.fromInputStream(ev ->
                            new DownloadResponse(new ByteArrayInputStream(bytes), "thumb.png", "image/png", bytes.length));
                    Image thumb = new Image(dh, "Bukti foto temuan");
                    thumb.addClassName("dw-thumb");
                    thumb.addClickListener(e -> EvidencePreviewDialog.open("Bukti Temuan #" + f.id(), bytes));
                    return thumb;
                } catch (DomainException ex) {
                    return new Span("Bukti tidak tersedia");
                }
            }).setHeader("Bukti Foto").setAutoWidth(true);
            if (isQcOrAdmin) {
                fGrid.addComponentColumn(f -> {
                    Button caBtn = new Button("Tindak Lanjut", VaadinIcon.TOOLS.create(),
                            e -> openCreateActionDialog(inspection.id(), f.id(),
                                    "Perbaikan: " + catMap.getOrDefault(f.defectCategoryId(), "Temuan"), f.description()));
                    caBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_SMALL);
                    return caBtn;
                }).setHeader("Aksi").setAutoWidth(true);
            }
            fGrid.setItems(findings);
            fGrid.setAllRowsVisible(true);
            fGrid.setWidthFull();
            findingsPanel.add(fGrid);
        }
        add(findingsPanel);

        // AI Analysis Section (QC/Admin only)
        if (isQcOrAdmin) {
            buildAiSection(actor, inspection);
        }

        // Linked Corrective Actions
        List<CorrectiveAction> actions = actionUseCase.listByInspection(actor, inspection.id());
        Div caPanel = new Div();
        caPanel.addClassName("dw-panel");
        H3 caHead = new H3("Tindakan Perbaikan Terkait (" + actions.size() + ")");
        caHead.getStyle().set("margin", "0 0 0.75rem").set("font-size", "1.02rem");
        caPanel.add(caHead);
        if (actions.isEmpty()) {
            caPanel.add(UiHelper.emptyState(VaadinIcon.TOOLS, "Belum ada tindakan perbaikan",
                    "Buat corrective action dari temuan atau rekomendasi AI yang telah ditinjau."));
        } else {
            Grid<CorrectiveAction> caGrid = new Grid<>(CorrectiveAction.class, false);
            caGrid.addColumn(CorrectiveAction::title).setHeader("Judul").setFlexGrow(1);
            caGrid.addComponentColumn(a -> UiHelper.badgeForStatus(a.status().name())).setHeader("Status").setAutoWidth(true);
            caGrid.addColumn(a -> UiHelper.formatDate(a.dueDate())).setHeader("Tenggat").setAutoWidth(true);
            caGrid.setItems(actions);
            caGrid.setAllRowsVisible(true);
            caGrid.setWidthFull();
            caPanel.add(caGrid);
        }
        add(caPanel);
    }

    private void buildAiSection(User actor, Inspection inspection) {
        Div aiPanel = new Div();
        aiPanel.addClassName("dw-panel");

        H3 aiHead = new H3("Analisis & Rekomendasi Artificial Intelligence");
        aiHead.getStyle().set("margin", "0 0 0.5rem").set("font-size", "1.02rem");

        Div disclaimer = new Div(new Span("Catatan Human-in-the-Loop: Hasil AI bersifat rekomendasi pendukung dan belum berlaku operasional sampai ditinjau dan disetujui oleh petugas QC."));
        disclaimer.addClassNames("dw-alert", "dw-alert-warning");

        ProgressBar progress = new ProgressBar();
        progress.setIndeterminate(true);
        progress.setVisible(false);

        Button runAiBtn = new Button("Minta Analisis AI", VaadinIcon.LIGHTBULB.create());
        runAiBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        runAiBtn.setEnabled(aiAnalysisUseCase.isAiEnabled());
        if (!aiAnalysisUseCase.isAiEnabled()) {
            runAiBtn.setText("Analisis AI Nonaktif (OPENAI_ENABLED=false)");
        }
        runAiBtn.addClickListener(e -> {
            runAiBtn.setEnabled(false);
            progress.setVisible(true);
            UI ui = UI.getCurrent();
            CompletableFuture.runAsync(() -> {
                try {
                    aiAnalysisUseCase.analyzeInspection(actor, inspection.id());
                    ui.access(() -> {
                        progress.setVisible(false);
                        UiHelper.notifySuccess("Analisis AI selesai. Silakan tinjau rekomendasi sebelum digunakan.");
                        renderView();
                    });
                } catch (DomainException ex) {
                    ui.access(() -> {
                        progress.setVisible(false);
                        runAiBtn.setEnabled(aiAnalysisUseCase.isAiEnabled());
                        UiHelper.notifyError(ex.getMessage());
                        renderView();
                    });
                }
            });
        });

        VerticalLayout content = new VerticalLayout(aiHead, disclaimer, runAiBtn, progress);
        content.setPadding(false);

        List<AiAnalysis> analyses = aiAnalysisUseCase.listByInspection(actor, inspection.id());
        for (AiAnalysis a : analyses) {
            Div item = new Div();
            item.getStyle().set("border", "1px solid var(--dw-border-subtle)")
                    .set("border-radius", "8px").set("padding", "0.85rem").set("width", "100%").set("box-sizing", "border-box");

            HorizontalLayout top = new HorizontalLayout(
                    UiHelper.badgeForStatus(a.status().name()),
                    new Span("Model: " + a.model() + " • Prompt: " + a.promptVersion() + " • " + UiHelper.formatDateTime(a.createdAt()))
            );
            item.add(top);

            if (a.status() == AiAnalysisStatus.FAILED) {
                Paragraph err = new Paragraph("Analisis gagal (" + a.errorCode() + "). Data inspeksi tetap aman.");
                err.getStyle().set("color", "var(--dw-danger)").set("margin", "0.5rem 0 0");
                item.add(err);
            } else if (a.resultJson() != null) {
                Pre pre = new Pre(a.resultJson());
                pre.addClassName("dw-mono");
                pre.getStyle().set("white-space", "pre-wrap").set("font-size", "0.8rem")
                        .set("background", "var(--dw-bg)").set("padding", "0.65rem").set("border-radius", "6px");
                item.add(pre);
            }

            if (a.status() == AiAnalysisStatus.GENERATED) {
                Button approve = new Button("Setujui Rekomendasi", VaadinIcon.CHECK.create(), ev -> {
                    try {
                        aiAnalysisUseCase.reviewAnalysis(actor, a.id(), true);
                        UiHelper.notifySuccess("Rekomendasi AI disetujui.");
                        renderView();
                    } catch (DomainException ex) {
                        UiHelper.notifyError(ex.getMessage());
                    }
                });
                approve.addThemeVariants(ButtonVariant.LUMO_SUCCESS, ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SMALL);

                Button reject = new Button("Tolak Rekomendasi", VaadinIcon.CLOSE.create(), ev -> {
                    try {
                        aiAnalysisUseCase.reviewAnalysis(actor, a.id(), false);
                        UiHelper.notifyInfo("Rekomendasi AI ditolak.");
                        renderView();
                    } catch (DomainException ex) {
                        UiHelper.notifyError(ex.getMessage());
                    }
                });
                reject.addThemeVariants(ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_SMALL);
                item.add(new HorizontalLayout(approve, reject));
            }
            content.add(item);
        }

        aiPanel.add(content);
        add(aiPanel);
    }

    private void openCreateActionDialog(Integer inspectionId, Integer findingId, String defaultTitle, String defaultDesc) {
        User actor = authSession.requireCurrentUser();
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Buat Corrective Action");
        dialog.setWidth("480px");

        TextField title = new TextField("Judul Tindakan");
        title.setValue(defaultTitle);
        title.setWidthFull();
        title.setRequiredIndicatorVisible(true);

        TextArea desc = new TextArea("Deskripsi Masalah");
        desc.setValue(defaultDesc);
        desc.setWidthFull();
        desc.setRequiredIndicatorVisible(true);

        TextArea plan = new TextArea("Rencana Tindakan Perbaikan");
        plan.setWidthFull();

        ComboBox<User> assignee = new ComboBox<>("Penanggung Jawab");
        assignee.setItems(userManagementUseCase.listActiveOperatorsAndStaff(actor));
        assignee.setItemLabelGenerator(u -> u.fullName() + " (" + u.role() + ")");
        assignee.setWidthFull();
        assignee.setRequiredIndicatorVisible(true);

        DatePicker dueDate = new DatePicker("Tenggat Waktu");
        dueDate.setWidthFull();

        VerticalLayout body = new VerticalLayout(title, desc, plan, assignee, dueDate);
        body.setPadding(false);
        dialog.add(body);

        Button save = new Button("Buat & Tugaskan", e -> {
            try {
                if (assignee.getValue() == null) {
                    UiHelper.notifyError("Pilih penanggung jawab tindakan.");
                    return;
                }
                actionUseCase.create(actor, inspectionId, findingId, title.getValue(), desc.getValue(),
                        plan.getValue(), assignee.getValue().id(), dueDate.getValue());
                UiHelper.notifySuccess("Corrective action berhasil ditugaskan.");
                dialog.close();
                renderView();
            } catch (DomainException ex) {
                UiHelper.notifyError(ex.getMessage());
            }
        });
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        dialog.getFooter().add(new Button("Batal", e -> dialog.close()), save);
        dialog.open();
    }
}
