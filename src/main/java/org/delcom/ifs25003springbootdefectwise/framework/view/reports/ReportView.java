package org.delcom.ifs25003springbootdefectwise.framework.view.reports;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.streams.DownloadHandler;
import com.vaadin.flow.server.streams.DownloadResponse;
import org.delcom.ifs25003springbootdefectwise.domain.entity.Product;
import org.delcom.ifs25003springbootdefectwise.domain.entity.User;
import org.delcom.ifs25003springbootdefectwise.domain.valueobject.DashboardSummary;
import org.delcom.ifs25003springbootdefectwise.domain.valueobject.DefectCategoryStat;
import org.delcom.ifs25003springbootdefectwise.domain.valueobject.InspectionFilter;
import org.delcom.ifs25003springbootdefectwise.domain.valueobject.QualityMetrics;
import org.delcom.ifs25003springbootdefectwise.framework.auth.AuthSession;
import org.delcom.ifs25003springbootdefectwise.framework.auth.RouteAccessGuard;
import org.delcom.ifs25003springbootdefectwise.framework.view.MainLayout;
import org.delcom.ifs25003springbootdefectwise.framework.view.components.UiHelper;
import org.delcom.ifs25003springbootdefectwise.usecase.analytics.DashboardAnalyticsUseCase;
import org.delcom.ifs25003springbootdefectwise.usecase.product.ProductUseCase;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

@Route(value = "reports", layout = MainLayout.class)
@PageTitle("Laporan Mutu — DefectWise")
public class ReportView extends VerticalLayout implements BeforeEnterObserver {

    private final AuthSession authSession;
    private final DashboardAnalyticsUseCase analyticsUseCase;
    private final ProductUseCase productUseCase;

    private final DatePicker fromDate = new DatePicker("Dari Tanggal");
    private final DatePicker toDate = new DatePicker("Sampai Tanggal");
    private final ComboBox<Product> productFilter = new ComboBox<>("Produk");
    private final Div summaryGrid = new Div();
    private final Grid<DefectCategoryStat> categoryGrid = new Grid<>(DefectCategoryStat.class, false);
    private final Anchor csvDownloadAnchor = new Anchor();

    public ReportView(AuthSession authSession, DashboardAnalyticsUseCase analyticsUseCase, ProductUseCase productUseCase) {
        this.authSession = authSession;
        this.analyticsUseCase = analyticsUseCase;
        this.productUseCase = productUseCase;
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
        add(UiHelper.pageHeader("Laporan Kualitas Produksi",
                "Rekapitulasi deterministik tingkat penerimaan, rework, penolakan, dan distribusi kecacatan."));

        fromDate.setValue(LocalDate.now().minusDays(30));
        toDate.setValue(LocalDate.now());
        productFilter.setItemLabelGenerator(p -> p.sku() + " — " + p.name());
        productFilter.setClearButtonVisible(true);
        productFilter.setItems(productUseCase.search(authSession.requireCurrentUser(), null, null, "name", true));

        Button generateBtn = new Button("Tampilkan Laporan", VaadinIcon.REFRESH.create(), e -> refresh());
        generateBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        Button downloadBtn = new Button("Ekspor CSV", VaadinIcon.DOWNLOAD.create());
        csvDownloadAnchor.add(downloadBtn);
        csvDownloadAnchor.getElement().setAttribute("download", true);

        Div filterPanel = new Div();
        filterPanel.addClassName("dw-panel");
        Div filterBar = new Div(fromDate, toDate, productFilter, generateBtn, csvDownloadAnchor);
        filterBar.addClassName("dw-filter-bar");
        filterPanel.add(filterBar);

        summaryGrid.addClassName("dw-kpi-grid");

        categoryGrid.addColumn(DefectCategoryStat::categoryCode).setHeader("Kode").setAutoWidth(true);
        categoryGrid.addColumn(DefectCategoryStat::categoryName).setHeader("Kategori Kecacatan").setFlexGrow(1);
        categoryGrid.addColumn(DefectCategoryStat::findingCount).setHeader("Jumlah Temuan").setAutoWidth(true);
        categoryGrid.addColumn(DefectCategoryStat::affectedUnits).setHeader("Total Unit Terdampak").setAutoWidth(true);
        categoryGrid.setWidthFull();
        categoryGrid.setAllRowsVisible(true);

        Div tablePanel = new Div();
        tablePanel.addClassName("dw-panel");
        H3 heading = new H3("Distribusi Kategori Kecacatan pada Periode");
        heading.getStyle().set("margin", "0 0 0.75rem").set("font-size", "1.02rem");
        tablePanel.add(heading, categoryGrid);

        add(filterPanel, summaryGrid, tablePanel);
    }

    private void refresh() {
        User actor = authSession.requireCurrentUser();
        Integer productId = productFilter.getValue() != null ? productFilter.getValue().id() : null;
        InspectionFilter filter = new InspectionFilter(fromDate.getValue(), toDate.getValue(), productId, null);
        DashboardSummary s = analyticsUseCase.getSummary(actor, filter.fromDate(), filter.toDate(), productId, null);
        QualityMetrics qm = s.qualityMetrics();

        summaryGrid.removeAll();
        summaryGrid.add(
                UiHelper.metricCard("Jumlah Inspeksi", String.valueOf(s.inspectionsCount()), qm.totalInspected() + " unit diperiksa"),
                UiHelper.metricCard("Acceptance Rate", QualityMetrics.formatRate(qm.acceptanceRate()), qm.totalAccepted() + " unit diterima"),
                UiHelper.metricCard("Rework Rate", QualityMetrics.formatRate(qm.reworkRate()), qm.totalRework() + " unit rework"),
                UiHelper.metricCard("Rejection Rate", QualityMetrics.formatRate(qm.rejectionRate()), qm.totalRejected() + " unit ditolak"),
                UiHelper.metricCard("Temuan Kecacatan", String.valueOf(s.totalFindingsCount()), s.totalAffectedUnits() + " unit terdampak"),
                UiHelper.metricCard("CA Terbuka / Terlambat", s.openCorrectiveActionsCount() + " / " + s.overdueCorrectiveActionsCount(), "Tindak lanjut aktif")
        );

        categoryGrid.setItems(s.topDefectCategories());

        DownloadHandler csvHandler = DownloadHandler.fromInputStream(ev -> {
            byte[] bytes = analyticsUseCase.exportInspectionsCsv(actor, filter).getBytes(StandardCharsets.UTF_8);
            return new DownloadResponse(new ByteArrayInputStream(bytes), "defectwise-report.csv", "text/csv", bytes.length);
        });
        csvDownloadAnchor.setHref(csvHandler);
    }
}
