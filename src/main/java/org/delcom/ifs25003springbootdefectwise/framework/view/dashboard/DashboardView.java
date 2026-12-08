package org.delcom.ifs25003springbootdefectwise.framework.view.dashboard;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25003springbootdefectwise.domain.entity.Product;
import org.delcom.ifs25003springbootdefectwise.domain.entity.ProductionBatch;
import org.delcom.ifs25003springbootdefectwise.domain.entity.User;
import org.delcom.ifs25003springbootdefectwise.domain.enums.UserRole;
import org.delcom.ifs25003springbootdefectwise.domain.valueobject.AnomalyInsight;
import org.delcom.ifs25003springbootdefectwise.domain.valueobject.DashboardSummary;
import org.delcom.ifs25003springbootdefectwise.domain.valueobject.DefectCategoryStat;
import org.delcom.ifs25003springbootdefectwise.domain.valueobject.InspectionTrendPoint;
import org.delcom.ifs25003springbootdefectwise.domain.valueobject.QualityMetrics;
import org.delcom.ifs25003springbootdefectwise.framework.auth.AuthSession;
import org.delcom.ifs25003springbootdefectwise.framework.auth.RouteAccessGuard;
import org.delcom.ifs25003springbootdefectwise.framework.view.MainLayout;
import org.delcom.ifs25003springbootdefectwise.framework.view.components.UiHelper;
import org.delcom.ifs25003springbootdefectwise.framework.view.inspections.InspectionFormView;
import org.delcom.ifs25003springbootdefectwise.usecase.analytics.DashboardAnalyticsUseCase;
import org.delcom.ifs25003springbootdefectwise.usecase.product.ProductUseCase;
import org.delcom.ifs25003springbootdefectwise.usecase.production.ProductionBatchUseCase;

import java.time.LocalDate;
import java.util.List;

@Route(value = "", layout = MainLayout.class)
@PageTitle("Dashboard — DefectWise")
public class DashboardView extends VerticalLayout implements BeforeEnterObserver {

    private final AuthSession authSession;
    private final DashboardAnalyticsUseCase analyticsUseCase;
    private final ProductUseCase productUseCase;
    private final ProductionBatchUseCase batchUseCase;

    private final DatePicker fromDate = new DatePicker("Dari Tanggal");
    private final DatePicker toDate = new DatePicker("Sampai Tanggal");
    private final ComboBox<Product> productFilter = new ComboBox<>("Produk");
    private final ComboBox<ProductionBatch> batchFilter = new ComboBox<>("Batch");

    private final Div kpiContainer = new Div();
    private final Div anomalyContainer = new Div();
    private final Div defectBarsContainer = new Div();
    private final Grid<InspectionTrendPoint> trendGrid = new Grid<>(InspectionTrendPoint.class, false);
    private final Span periodInfo = new Span();

    public DashboardView(
            AuthSession authSession,
            DashboardAnalyticsUseCase analyticsUseCase,
            ProductUseCase productUseCase,
            ProductionBatchUseCase batchUseCase
    ) {
        this.authSession = authSession;
        this.analyticsUseCase = analyticsUseCase;
        this.productUseCase = productUseCase;
        this.batchUseCase = batchUseCase;

        addClassName("dw-page");
        setPadding(false);
        setSpacing(true);

        fromDate.setValue(LocalDate.now().minusDays(30));
        toDate.setValue(LocalDate.now());
        fromDate.setClearButtonVisible(true);
        toDate.setClearButtonVisible(true);

        productFilter.setItemLabelGenerator(p -> p.sku() + " — " + p.name());
        productFilter.setClearButtonVisible(true);
        productFilter.setWidth("240px");

        batchFilter.setItemLabelGenerator(ProductionBatch::batchCode);
        batchFilter.setClearButtonVisible(true);
        batchFilter.setWidth("200px");

        configureTrendGrid();
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (!RouteAccessGuard.enforceAuthenticated(authSession, event)) {
            return;
        }
        buildLayoutOnce();
        refreshData();
    }

    private void buildLayoutOnce() {
        if (getComponentCount() > 0) {
            return;
        }
        User actor = authSession.requireCurrentUser();
        Button newInspectionBtn = new Button("Inspeksi Baru", VaadinIcon.PLUS.create(),
                e -> UI.getCurrent().navigate(InspectionFormView.class));
        newInspectionBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        boolean canInspect = actor.role() == UserRole.ADMIN || actor.role() == UserRole.QC_INSPECTOR;

        add(canInspect
                ? UiHelper.pageHeader("Dashboard Pengendalian Mutu",
                "Ringkasan deterministik dari catatan inspeksi dan tindakan perbaikan.", newInspectionBtn)
                : UiHelper.pageHeader("Dashboard Produksi & Tindak Lanjut",
                "Ringkasan terbatas batch aktif dan tindakan perbaikan yang ditugaskan kepada Anda."));

        productFilter.setItems(productUseCase.search(actor, null, null, "name", true));
        batchFilter.setItems(batchUseCase.listAll(actor));

        Button applyBtn = new Button("Terapkan Filter", VaadinIcon.FILTER.create(), e -> refreshData());
        applyBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        Button resetBtn = new Button("Reset", e -> {
            fromDate.setValue(LocalDate.now().minusDays(30));
            toDate.setValue(LocalDate.now());
            productFilter.clear();
            batchFilter.clear();
            refreshData();
        });

        Div filterPanel = new Div();
        filterPanel.addClassName("dw-panel");
        Div filterBar = new Div(fromDate, toDate, productFilter, batchFilter, applyBtn, resetBtn);
        filterBar.addClassName("dw-filter-bar");
        periodInfo.getStyle().set("display", "block").set("margin-top", "0.65rem")
                .set("font-size", "0.8rem").set("color", "var(--dw-text-secondary)");
        filterPanel.add(filterBar, periodInfo);

        kpiContainer.addClassName("dw-kpi-grid");
        anomalyContainer.setWidthFull();

        Div defectPanel = new Div();
        defectPanel.addClassName("dw-panel");
        H3 defectHeading = new H3("Distribusi Kategori Kecacatan");
        defectHeading.getStyle().set("margin", "0 0 0.85rem").set("font-size", "1.02rem");
        defectPanel.add(defectHeading, defectBarsContainer);

        Div trendPanel = new Div();
        trendPanel.addClassName("dw-panel");
        H3 trendHeading = new H3("Tren Hasil Inspeksi Harian");
        trendHeading.getStyle().set("margin", "0 0 0.85rem").set("font-size", "1.02rem");
        trendPanel.add(trendHeading, trendGrid);

        Div twoCol = new Div(defectPanel, trendPanel);
        twoCol.addClassName("dw-two-col");

        add(filterPanel, kpiContainer, anomalyContainer, twoCol);
    }

    private void configureTrendGrid() {
        trendGrid.addColumn(p -> UiHelper.formatDate(p.date())).setHeader("Tanggal").setAutoWidth(true);
        trendGrid.addColumn(InspectionTrendPoint::inspectionCount).setHeader("Inspeksi").setAutoWidth(true);
        trendGrid.addColumn(p -> p.metrics().totalInspected()).setHeader("Diperiksa").setAutoWidth(true);
        trendGrid.addColumn(p -> QualityMetrics.formatRate(p.metrics().acceptanceRate())).setHeader("Accept").setAutoWidth(true);
        trendGrid.addColumn(p -> QualityMetrics.formatRate(p.metrics().reworkRate())).setHeader("Rework").setAutoWidth(true);
        trendGrid.addColumn(p -> QualityMetrics.formatRate(p.metrics().rejectionRate())).setHeader("Reject").setAutoWidth(true);
        trendGrid.setHeight("300px");
        trendGrid.setWidthFull();
    }

    private void refreshData() {
        User actor = authSession.requireCurrentUser();
        Integer productId = productFilter.getValue() != null ? productFilter.getValue().id() : null;
        Integer batchId = batchFilter.getValue() != null ? batchFilter.getValue().id() : null;
        DashboardSummary summary = analyticsUseCase.getSummary(actor, fromDate.getValue(), toDate.getValue(), productId, batchId);

        periodInfo.setText("Sumber: database inspeksi PostgreSQL/JDBC • Periode: "
                + UiHelper.formatDate(summary.fromDate()) + " s/d " + UiHelper.formatDate(summary.toDate())
                + " • Agregasi rasio dihitung dari total kuantitas unit.");

        QualityMetrics qm = summary.qualityMetrics();
        kpiContainer.removeAll();
        kpiContainer.add(
                UiHelper.metricCard("Acceptance Rate", QualityMetrics.formatRate(qm.acceptanceRate()),
                        qm.totalAccepted() + " / " + qm.totalInspected() + " unit diperiksa"),
                UiHelper.metricCard("Rework Rate", QualityMetrics.formatRate(qm.reworkRate()),
                        qm.totalRework() + " unit perlu perbaikan"),
                UiHelper.metricCard("Rejection Rate", QualityMetrics.formatRate(qm.rejectionRate()),
                        qm.totalRejected() + " unit ditolak"),
                UiHelper.metricCard("Total Inspeksi", String.valueOf(summary.inspectionsCount()),
                        summary.totalFindingsCount() + " temuan (" + summary.totalAffectedUnits() + " unit terdampak)"),
                UiHelper.metricCard("Produk & Batch Aktif", summary.activeProductsCount() + " / " + summary.activeBatchesCount(),
                        summary.activeOrdersCount() + " pesanan dalam proses"),
                UiHelper.metricCard("Corrective Action Terbuka", String.valueOf(summary.openCorrectiveActionsCount()),
                        summary.overdueCorrectiveActionsCount() + " melewati tenggat")
        );

        renderAnomaly(summary.anomalyInsight());
        renderDefectBars(summary.topDefectCategories());
        trendGrid.setItems(summary.inspectionTrend());
    }

    private void renderAnomaly(AnomalyInsight insight) {
        anomalyContainer.removeAll();
        Div box = new Div();
        box.addClassName("dw-alert");
        if (!insight.sufficientData()) {
            box.addClassName("dw-alert-info");
        } else if (insight.anomalyDetected()) {
            box.addClassName("dw-alert-warning");
        } else {
            box.addClassName("dw-alert-success");
        }
        Span label = new Span("Analisis Pola Deterministik: ");
        label.getStyle().set("font-weight", "600");
        box.add(label, new Span(insight.message()));
        anomalyContainer.add(box);
    }

    private void renderDefectBars(List<DefectCategoryStat> stats) {
        defectBarsContainer.removeAll();
        if (stats.isEmpty()) {
            defectBarsContainer.add(UiHelper.emptyState(VaadinIcon.BAR_CHART,
                    "Belum ada temuan kecacatan pada filter ini",
                    "Catat inspeksi dengan temuan untuk melihat distribusi kategori cacat."));
            return;
        }
        long maxCount = stats.stream().mapToLong(DefectCategoryStat::findingCount).max().orElse(1);
        for (DefectCategoryStat stat : stats) {
            Div row = new Div();
            row.addClassName("dw-bar-row");
            HorizontalLayout top = new HorizontalLayout();
            top.setWidthFull();
            top.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);
            Span name = new Span(stat.categoryCode() + " — " + stat.categoryName());
            name.getStyle().set("font-size", "0.86rem").set("font-weight", "500");
            Span count = new Span(stat.findingCount() + " temuan • " + stat.affectedUnits() + " unit");
            count.addClassName("dw-mono");
            count.getStyle().set("font-size", "0.8rem").set("color", "var(--dw-text-secondary)");
            top.add(name, count);

            Div track = new Div();
            track.addClassName("dw-bar-track");
            Div fill = new Div();
            fill.addClassName("dw-bar-fill");
            long pct = Math.max(4, Math.round((stat.findingCount() * 100.0) / maxCount));
            fill.getStyle().set("width", pct + "%");
            track.add(fill);
            row.add(top, track);
            defectBarsContainer.add(row);
        }
    }
}
