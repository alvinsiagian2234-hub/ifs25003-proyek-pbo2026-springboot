package org.delcom.ifs25003springbootdefectwise.framework.view.inspections;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.streams.UploadHandler;
import org.delcom.ifs25003springbootdefectwise.domain.entity.DefectCategory;
import org.delcom.ifs25003springbootdefectwise.domain.entity.Inspection;
import org.delcom.ifs25003springbootdefectwise.domain.entity.ProductionBatch;
import org.delcom.ifs25003springbootdefectwise.domain.entity.User;
import org.delcom.ifs25003springbootdefectwise.domain.enums.DefectSeverity;
import org.delcom.ifs25003springbootdefectwise.domain.enums.InspectionType;
import org.delcom.ifs25003springbootdefectwise.domain.enums.UserRole;
import org.delcom.ifs25003springbootdefectwise.domain.exception.DomainException;
import org.delcom.ifs25003springbootdefectwise.framework.auth.AuthSession;
import org.delcom.ifs25003springbootdefectwise.framework.auth.RouteAccessGuard;
import org.delcom.ifs25003springbootdefectwise.framework.view.MainLayout;
import org.delcom.ifs25003springbootdefectwise.framework.view.components.UiHelper;
import org.delcom.ifs25003springbootdefectwise.usecase.defect.DefectCategoryUseCase;
import org.delcom.ifs25003springbootdefectwise.usecase.inspection.InspectionUseCase;
import org.delcom.ifs25003springbootdefectwise.usecase.inspection.InspectionUseCase.FindingCommand;
import org.delcom.ifs25003springbootdefectwise.usecase.production.ProductionBatchUseCase;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Route(value = "inspections/new", layout = MainLayout.class)
@PageTitle("Inspeksi Baru — DefectWise")
public class InspectionFormView extends VerticalLayout implements BeforeEnterObserver {

    private final AuthSession authSession;
    private final InspectionUseCase inspectionUseCase;
    private final ProductionBatchUseCase batchUseCase;
    private final DefectCategoryUseCase categoryUseCase;

    private final ComboBox<ProductionBatch> batchBox = new ComboBox<>("Batch Produksi");
    private final ComboBox<InspectionType> typeBox = new ComboBox<>("Tipe Inspeksi");
    private final IntegerField inspectedField = new IntegerField("Jumlah Diperiksa");
    private final IntegerField acceptedField = new IntegerField("Diterima (Accepted)");
    private final IntegerField reworkField = new IntegerField("Perlu Rework");
    private final IntegerField rejectedField = new IntegerField("Ditolak (Rejected)");
    private final TextArea notesField = new TextArea("Catatan Umum Inspeksi");
    private final Div balanceIndicator = new Div();

    private final List<FindingCommand> pendingFindings = new ArrayList<>();
    private final Grid<FindingCommand> findingsGrid = new Grid<>(FindingCommand.class, false);
    private Map<Integer, String> categoryLabelMap = Map.of();

    private byte[] uploadedBytes;
    private String uploadedFileName;
    private String uploadedContentType;

    public InspectionFormView(
            AuthSession authSession,
            InspectionUseCase inspectionUseCase,
            ProductionBatchUseCase batchUseCase,
            DefectCategoryUseCase categoryUseCase
    ) {
        this.authSession = authSession;
        this.inspectionUseCase = inspectionUseCase;
        this.batchUseCase = batchUseCase;
        this.categoryUseCase = categoryUseCase;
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
        loadSelectOptions();
    }

    private void buildOnce() {
        if (getComponentCount() > 0) {
            return;
        }
        Button backBtn = new Button("Kembali", VaadinIcon.ARROW_LEFT.create(),
                e -> UI.getCurrent().navigate(InspectionListView.class));
        add(UiHelper.pageHeader("Form Pencatatan Inspeksi Mutu",
                "Pastikan total Diterima + Rework + Ditolak sama dengan Jumlah Diperiksa.", backBtn));

        Div mainPanel = new Div();
        mainPanel.addClassName("dw-panel");

        batchBox.setItemLabelGenerator(b -> b.batchCode() + " (Aktual: " + b.producedQuantity() + ", Status: " + b.status() + ")");
        batchBox.setWidthFull();
        batchBox.setRequiredIndicatorVisible(true);

        typeBox.setItems(InspectionType.values());
        typeBox.setValue(InspectionType.IN_PROCESS);
        typeBox.setWidthFull();
        typeBox.setRequiredIndicatorVisible(true);

        inspectedField.setMin(1);
        inspectedField.setValue(10);
        acceptedField.setMin(0);
        acceptedField.setValue(10);
        reworkField.setMin(0);
        reworkField.setValue(0);
        rejectedField.setMin(0);
        rejectedField.setValue(0);

        inspectedField.addValueChangeListener(e -> updateBalanceIndicator());
        acceptedField.addValueChangeListener(e -> updateBalanceIndicator());
        reworkField.addValueChangeListener(e -> updateBalanceIndicator());
        rejectedField.addValueChangeListener(e -> updateBalanceIndicator());
        updateBalanceIndicator();

        Div row1 = new Div(batchBox, typeBox);
        row1.addClassName("dw-form-grid");
        Div row2 = new Div(inspectedField, acceptedField, reworkField, rejectedField);
        row2.addClassName("dw-form-grid");
        notesField.setWidthFull();

        mainPanel.add(row1, row2, balanceIndicator, notesField);

        // Findings Section
        Div findingPanel = new Div();
        findingPanel.addClassName("dw-panel");
        H3 fTitle = new H3("Temuan Kecacatan & Bukti Foto");
        fTitle.getStyle().set("margin", "0 0 0.75rem").set("font-size", "1.02rem");

        ComboBox<DefectCategory> catBox = new ComboBox<>("Kategori Kecacatan");
        catBox.setItemLabelGenerator(c -> c.code() + " — " + c.name());
        catBox.setWidth("240px");
        catBox.setId("finding-category");

        IntegerField affectedField = new IntegerField("Unit Terdampak");
        affectedField.setMin(1);
        affectedField.setValue(1);
        affectedField.setWidth("140px");

        ComboBox<DefectSeverity> sevBox = new ComboBox<>("Severity");
        sevBox.setItems(DefectSeverity.values());
        sevBox.setValue(DefectSeverity.MEDIUM);
        sevBox.setWidth("150px");

        TextArea descField = new TextArea("Deskripsi Faktual Temuan");
        descField.setWidthFull();

        Span uploadStatus = new Span("Belum ada foto bukti dipilih (opsional, JPEG/PNG/WebP).");
        uploadStatus.getStyle().set("font-size", "0.82rem").set("color", "var(--dw-text-secondary)");

        Upload upload = new Upload();
        upload.setAcceptedFileTypes("image/jpeg", "image/png", "image/webp");
        upload.setMaxFiles(1);
        upload.setMaxFileSize(5 * 1024 * 1024);
        upload.setUploadHandler(UploadHandler.inMemory((metadata, data) -> {
            uploadedBytes = data;
            uploadedFileName = metadata.fileName();
            uploadedContentType = metadata.contentType();
            uploadStatus.setText("Foto siap dilampirkan: " + uploadedFileName + " (" + data.length + " byte)");
        }));

        Button addFindingBtn = new Button("Tambah Temuan", VaadinIcon.PLUS.create(), e -> {
            if (catBox.getValue() == null || affectedField.getValue() == null || sevBox.getValue() == null
                    || descField.getValue() == null || descField.getValue().isBlank()) {
                UiHelper.notifyError("Lengkapi kategori, jumlah terdampak, severity, dan deskripsi temuan.");
                return;
            }
            pendingFindings.add(new FindingCommand(
                    catBox.getValue().id(),
                    affectedField.getValue(),
                    sevBox.getValue(),
                    descField.getValue().trim(),
                    uploadedBytes,
                    uploadedFileName,
                    uploadedContentType,
                    null
            ));
            findingsGrid.setItems(pendingFindings);
            descField.clear();
            uploadedBytes = null;
            uploadedFileName = null;
            uploadedContentType = null;
            upload.clearFileList();
            uploadStatus.setText("Belum ada foto bukti dipilih (opsional, JPEG/PNG/WebP).");
        });

        Div findingBar = new Div(catBox, affectedField, sevBox);
        findingBar.addClassName("dw-filter-bar");

        findingsGrid.addColumn(f -> categoryLabelMap.getOrDefault(f.defectCategoryId(), "#" + f.defectCategoryId()))
                .setHeader("Kategori").setAutoWidth(true);
        findingsGrid.addColumn(FindingCommand::affectedQuantity).setHeader("Unit Terdampak").setAutoWidth(true);
        findingsGrid.addComponentColumn(f -> UiHelper.badgeForStatus(f.severity().name())).setHeader("Severity").setAutoWidth(true);
        findingsGrid.addColumn(FindingCommand::description).setHeader("Deskripsi").setFlexGrow(1);
        findingsGrid.addColumn(f -> f.evidenceFileName() != null ? f.evidenceFileName() : "—").setHeader("Bukti Foto").setAutoWidth(true);
        findingsGrid.addComponentColumn(f -> {
            Button rm = new Button(VaadinIcon.TRASH.create(), e -> {
                pendingFindings.remove(f);
                findingsGrid.setItems(pendingFindings);
            });
            rm.addThemeVariants(ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_SMALL);
            return rm;
        }).setHeader("Hapus").setAutoWidth(true);
        findingsGrid.setHeight("220px");
        findingsGrid.setWidthFull();

        VerticalLayout findingLayout = new VerticalLayout(fTitle, findingBar, descField, upload, uploadStatus, addFindingBtn, findingsGrid);
        findingLayout.setPadding(false);
        findingPanel.add(findingLayout);

        // Save Action
        Button saveDraftBtn = new Button("Simpan Inspeksi (Draft)", VaadinIcon.CHECK.create(), e -> saveInspection(false));
        Button saveAndSubmitBtn = new Button("Simpan & Submit Inspeksi", VaadinIcon.PAPERPLANE.create(), e -> saveInspection(true));
        saveAndSubmitBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        HorizontalLayout footer = new HorizontalLayout(saveDraftBtn, saveAndSubmitBtn);
        add(mainPanel, findingPanel, footer);

        // Populate category box reference cleanly on load
        catBox.getElement().setProperty("dwCategorySelect", true);
        this.catBoxRef = catBox;
    }

    private ComboBox<DefectCategory> catBoxRef;

    private void loadSelectOptions() {
        User actor = authSession.requireCurrentUser();
        List<ProductionBatch> inspectable = batchUseCase.listAll(actor).stream()
                .filter(b -> b.status().isInspectable())
                .toList();
        batchBox.setItems(inspectable);
        List<DefectCategory> activeCats = categoryUseCase.listActive(actor);
        categoryLabelMap = activeCats.stream().collect(Collectors.toMap(DefectCategory::id, c -> c.code() + " — " + c.name()));
        if (catBoxRef != null) {
            catBoxRef.setItems(activeCats);
        }
    }

    private void updateBalanceIndicator() {
        int insp = inspectedField.getValue() == null ? 0 : inspectedField.getValue();
        int acc = acceptedField.getValue() == null ? 0 : acceptedField.getValue();
        int rew = reworkField.getValue() == null ? 0 : reworkField.getValue();
        int rej = rejectedField.getValue() == null ? 0 : rejectedField.getValue();
        int sum = acc + rew + rej;
        balanceIndicator.removeClassNames("dw-alert-success", "dw-alert-danger");
        balanceIndicator.addClassName("dw-alert");
        balanceIndicator.getStyle().set("margin", "0.75rem 0");
        if (insp > 0 && sum == insp) {
            balanceIndicator.addClassName("dw-alert-success");
            balanceIndicator.setText("Keseimbangan kuantitas valid: " + acc + " + " + rew + " + " + rej + " = " + insp + " unit.");
        } else {
            balanceIndicator.addClassName("dw-alert-danger");
            balanceIndicator.setText("Total diterima + rework + ditolak (" + sum + ") harus sama dengan jumlah diperiksa (" + insp + ").");
        }
    }

    private void saveInspection(boolean submitImmediately) {
        try {
            if (batchBox.getValue() == null || typeBox.getValue() == null
                    || inspectedField.getValue() == null || acceptedField.getValue() == null
                    || reworkField.getValue() == null || rejectedField.getValue() == null) {
                UiHelper.notifyError("Lengkapi seluruh field wajib inspeksi.");
                return;
            }
            User actor = authSession.requireCurrentUser();
            Inspection created = inspectionUseCase.create(
                    actor,
                    batchBox.getValue().id(),
                    typeBox.getValue(),
                    inspectedField.getValue(),
                    acceptedField.getValue(),
                    reworkField.getValue(),
                    rejectedField.getValue(),
                    notesField.getValue(),
                    pendingFindings
            );
            if (submitImmediately) {
                inspectionUseCase.submit(actor, created.id());
                UiHelper.notifySuccess("Inspeksi #" + created.id() + " berhasil disimpan dan disubmit.");
            } else {
                UiHelper.notifySuccess("Draft inspeksi #" + created.id() + " berhasil disimpan.");
            }
            UI.getCurrent().navigate("inspections/" + created.id());
        } catch (DomainException ex) {
            UiHelper.notifyError(ex.getMessage());
        }
    }
}
