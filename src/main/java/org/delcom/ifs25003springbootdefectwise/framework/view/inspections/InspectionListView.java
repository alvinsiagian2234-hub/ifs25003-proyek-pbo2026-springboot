package org.delcom.ifs25003springbootdefectwise.framework.view.inspections;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25003springbootdefectwise.domain.entity.Inspection;
import org.delcom.ifs25003springbootdefectwise.domain.entity.ProductionBatch;
import org.delcom.ifs25003springbootdefectwise.domain.entity.User;
import org.delcom.ifs25003springbootdefectwise.domain.enums.UserRole;
import org.delcom.ifs25003springbootdefectwise.domain.valueobject.InspectionFilter;
import org.delcom.ifs25003springbootdefectwise.domain.valueobject.QualityMetrics;
import org.delcom.ifs25003springbootdefectwise.framework.auth.AuthSession;
import org.delcom.ifs25003springbootdefectwise.framework.auth.RouteAccessGuard;
import org.delcom.ifs25003springbootdefectwise.framework.view.MainLayout;
import org.delcom.ifs25003springbootdefectwise.framework.view.components.UiHelper;
import org.delcom.ifs25003springbootdefectwise.usecase.inspection.InspectionUseCase;
import org.delcom.ifs25003springbootdefectwise.usecase.production.ProductionBatchUseCase;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Route(value = "inspections", layout = MainLayout.class)
@PageTitle("Daftar Inspeksi — DefectWise")
public class InspectionListView extends VerticalLayout implements BeforeEnterObserver {

    private final AuthSession authSession;
    private final InspectionUseCase inspectionUseCase;
    private final ProductionBatchUseCase batchUseCase;

    private final DatePicker fromDate = new DatePicker("Dari");
    private final DatePicker toDate = new DatePicker("Sampai");
    private final ComboBox<ProductionBatch> batchFilter = new ComboBox<>("Batch");
    private final Grid<Inspection> grid = new Grid<>(Inspection.class, false);
    private final Div emptyBox = UiHelper.emptyState(VaadinIcon.CHECK_SQUARE_O,
            "Belum ada catatan inspeksi", "Petugas QC dapat membuat inspeksi baru pada batch produksi yang berjalan atau siap inspeksi.");
    private Map<Integer, ProductionBatch> batchMap = Map.of();

    public InspectionListView(AuthSession authSession, InspectionUseCase inspectionUseCase, ProductionBatchUseCase batchUseCase) {
        this.authSession = authSession;
        this.inspectionUseCase = inspectionUseCase;
        this.batchUseCase = batchUseCase;
        addClassName("dw-page");
        setPadding(false);
        setSpacing(true);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (!RouteAccessGuard.enforceAuthenticated(authSession, event)) {
            return;
        }
        buildOnce();
        refresh();
    }

    private void buildOnce() {
        if (getComponentCount() > 0) {
            return;
        }
        boolean canCreate = authSession.hasRole(UserRole.ADMIN, UserRole.QC_INSPECTOR);
        Button createBtn = new Button("Inspeksi Baru", VaadinIcon.PLUS.create(),
                e -> UI.getCurrent().navigate(InspectionFormView.class));
        createBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        add(canCreate
                ? UiHelper.pageHeader("Daftar Inspeksi Mutu", "Riwayat pemeriksaan kualitas beserta hasil kuantitas dan status.", createBtn)
                : UiHelper.pageHeader("Daftar Inspeksi Mutu", "Riwayat pemeriksaan kualitas per batch produksi."));

        fromDate.setClearButtonVisible(true);
        toDate.setClearButtonVisible(true);
        batchFilter.setItemLabelGenerator(ProductionBatch::batchCode);
        batchFilter.setClearButtonVisible(true);
        Button applyBtn = new Button("Filter", VaadinIcon.FILTER.create(), e -> refresh());
        applyBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        Div filterPanel = new Div();
        filterPanel.addClassName("dw-panel");
        Div filterBar = new Div(fromDate, toDate, batchFilter, applyBtn);
        filterBar.addClassName("dw-filter-bar");
        filterPanel.add(filterBar);

        grid.addColumn(i -> "#" + i.id()).setHeader("ID").setAutoWidth(true);
        grid.addColumn(i -> {
            ProductionBatch b = batchMap.get(i.batchId());
            return b != null ? b.batchCode() : "#" + i.batchId();
        }).setHeader("Batch").setAutoWidth(true);
        grid.addColumn(i -> i.inspectionType().name()).setHeader("Tipe").setAutoWidth(true);
        grid.addColumn(Inspection::inspectedQuantity).setHeader("Diperiksa").setAutoWidth(true);
        grid.addColumn(i -> {
            QualityMetrics qm = new QualityMetrics(i.inspectedQuantity(), i.acceptedQuantity(), i.reworkQuantity(), i.rejectedQuantity());
            return QualityMetrics.formatRate(qm.acceptanceRate());
        }).setHeader("Accept %").setAutoWidth(true);
        grid.addColumn(i -> {
            QualityMetrics qm = new QualityMetrics(i.inspectedQuantity(), i.acceptedQuantity(), i.reworkQuantity(), i.rejectedQuantity());
            return QualityMetrics.formatRate(qm.rejectionRate());
        }).setHeader("Reject %").setAutoWidth(true);
        grid.addComponentColumn(i -> UiHelper.badgeForStatus(i.inspectionStatus().name())).setHeader("Status").setAutoWidth(true);
        grid.addColumn(i -> UiHelper.formatDateTime(i.inspectedAt())).setHeader("Tanggal").setAutoWidth(true);
        grid.addComponentColumn(i -> {
            Button detail = new Button("Detail", VaadinIcon.EYE.create(),
                    e -> UI.getCurrent().navigate("inspections/" + i.id()));
            detail.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_SMALL);
            return detail;
        }).setHeader("Aksi").setAutoWidth(true);
        grid.setWidthFull();

        Div panel = new Div(grid, emptyBox);
        panel.addClassName("dw-panel");
        add(filterPanel, panel);
    }

    private void refresh() {
        User actor = authSession.requireCurrentUser();
        List<ProductionBatch> batches = batchUseCase.listAll(actor);
        batchMap = batches.stream().collect(Collectors.toMap(ProductionBatch::id, b -> b));
        batchFilter.setItems(batches);
        Integer batchId = batchFilter.getValue() != null ? batchFilter.getValue().id() : null;
        List<Inspection> items = inspectionUseCase.listFiltered(actor,
                new InspectionFilter(fromDate.getValue(), toDate.getValue(), null, batchId));
        grid.setItems(items);
        grid.setVisible(!items.isEmpty());
        emptyBox.setVisible(items.isEmpty());
    }
}
