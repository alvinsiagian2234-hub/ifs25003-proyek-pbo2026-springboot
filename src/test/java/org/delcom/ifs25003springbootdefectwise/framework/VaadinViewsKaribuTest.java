package org.delcom.ifs25003springbootdefectwise.framework;

import com.github.mvysny.kaributesting.v10.MockVaadin;
import com.github.mvysny.kaributesting.v10.Routes;
import com.github.mvysny.kaributesting.v10.spring.MockSpringServlet;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import org.delcom.ifs25003springbootdefectwise.domain.entity.Inspection;
import org.delcom.ifs25003springbootdefectwise.domain.entity.Product;
import org.delcom.ifs25003springbootdefectwise.domain.entity.ProductionBatch;
import org.delcom.ifs25003springbootdefectwise.domain.entity.ProductionOrder;
import org.delcom.ifs25003springbootdefectwise.domain.entity.User;
import org.delcom.ifs25003springbootdefectwise.domain.enums.InspectionType;
import org.delcom.ifs25003springbootdefectwise.domain.enums.ProductionBatchStatus;
import org.delcom.ifs25003springbootdefectwise.domain.enums.ProductionOrderStatus;
import org.delcom.ifs25003springbootdefectwise.framework.auth.AuthSession;
import org.delcom.ifs25003springbootdefectwise.framework.view.analytics.AiAnalysisHistoryView;
import org.delcom.ifs25003springbootdefectwise.framework.view.auth.LoginView;
import org.delcom.ifs25003springbootdefectwise.framework.view.correctiveactions.CorrectiveActionView;
import org.delcom.ifs25003springbootdefectwise.framework.view.dashboard.DashboardView;
import org.delcom.ifs25003springbootdefectwise.framework.view.defect.DefectCategoryView;
import org.delcom.ifs25003springbootdefectwise.framework.view.inspections.InspectionDetailView;
import org.delcom.ifs25003springbootdefectwise.framework.view.inspections.InspectionFormView;
import org.delcom.ifs25003springbootdefectwise.framework.view.inspections.InspectionListView;
import org.delcom.ifs25003springbootdefectwise.framework.view.production.ProductionBatchView;
import org.delcom.ifs25003springbootdefectwise.framework.view.production.ProductionOrderView;
import org.delcom.ifs25003springbootdefectwise.framework.view.products.ProductListView;
import org.delcom.ifs25003springbootdefectwise.framework.view.reports.ReportView;
import org.delcom.ifs25003springbootdefectwise.framework.view.users.ProfileView;
import org.delcom.ifs25003springbootdefectwise.framework.view.users.UserManagementView;
import org.delcom.ifs25003springbootdefectwise.usecase.auth.AuthUseCase;
import org.delcom.ifs25003springbootdefectwise.usecase.inspection.InspectionUseCase;
import org.delcom.ifs25003springbootdefectwise.usecase.product.ProductUseCase;
import org.delcom.ifs25003springbootdefectwise.usecase.production.ProductionBatchUseCase;
import org.delcom.ifs25003springbootdefectwise.usecase.production.ProductionOrderUseCase;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;

import static com.github.mvysny.kaributesting.v10.LocatorJ.*;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class VaadinViewsKaribuTest {

    private static Routes routes;

    @Autowired
    private ApplicationContext ctx;

    @Autowired
    private AuthSession authSession;

    @Autowired
    private AuthUseCase authUseCase;

    @Autowired
    private ProductUseCase productUseCase;

    @Autowired
    private ProductionOrderUseCase orderUseCase;

    @Autowired
    private ProductionBatchUseCase batchUseCase;

    @Autowired
    private InspectionUseCase inspectionUseCase;

    @BeforeAll
    static void discoverRoutes() {
        routes = new Routes().autoDiscoverViews("org.delcom.ifs25003springbootdefectwise.framework.view");
    }

    @BeforeEach
    void setupVaadin() {
        MockSpringServlet servlet = new MockSpringServlet(routes, ctx, UI::new);
        MockVaadin.setup(UI::new, servlet);
    }

    @AfterEach
    void tearDownVaadin() {
        MockVaadin.tearDown();
    }

    @Test
    void unauthenticatedRedirectsToLoginAndAdminCanNavigateAllViews() {
        UI.getCurrent().navigate(DashboardView.class);
        assertThat(_find(LoginView.class)).hasSize(1);

        // Login via UI form
        _setValue(_get(TextField.class, spec -> spec.withLabel("Username")), "admin");
        _setValue(_get(PasswordField.class, spec -> spec.withLabel("Password")), "TestAdminPassword123!");
        _click(_get(Button.class, spec -> spec.withText("Masuk")));

        assertThat(authSession.isAuthenticated()).isTrue();
        assertThat(_find(DashboardView.class)).hasSize(1);

        // Seed an inspection so InspectionDetailView can also be verified
        User admin = authSession.requireCurrentUser();
        Product p = productUseCase.create(admin, "UI-SKU-1", "Kaos UI Test", "Kaos", "Desc");
        ProductionOrder o = orderUseCase.create(admin, "UI-PO-1", p.id(), null, 100, LocalDate.now().plusDays(5),
                ProductionOrderStatus.IN_PROGRESS, null);
        ProductionBatch b = batchUseCase.create(admin, "UI-B-1", o.id(), 100, null);
        batchUseCase.updateProgress(admin, b.id(), 40, ProductionBatchStatus.IN_PROGRESS, "proses");
        batchUseCase.updateProgress(admin, b.id(), 80, ProductionBatchStatus.READY_FOR_INSPECTION, "siap");
        Inspection insp = inspectionUseCase.create(admin, b.id(), InspectionType.FINAL, 50, 45, 3, 2, "ok", null);

        // Navigate across all views
        UI.getCurrent().navigate(ProductListView.class);
        assertThat(_find(ProductListView.class)).hasSize(1);

        UI.getCurrent().navigate(DefectCategoryView.class);
        assertThat(_find(DefectCategoryView.class)).hasSize(1);

        UI.getCurrent().navigate(ProductionOrderView.class);
        assertThat(_find(ProductionOrderView.class)).hasSize(1);

        UI.getCurrent().navigate(ProductionBatchView.class);
        assertThat(_find(ProductionBatchView.class)).hasSize(1);

        UI.getCurrent().navigate(InspectionListView.class);
        assertThat(_find(InspectionListView.class)).hasSize(1);

        UI.getCurrent().navigate(InspectionFormView.class);
        assertThat(_find(InspectionFormView.class)).hasSize(1);

        UI.getCurrent().navigate("inspections/" + insp.id());
        assertThat(_find(InspectionDetailView.class)).hasSize(1);

        UI.getCurrent().navigate(CorrectiveActionView.class);
        assertThat(_find(CorrectiveActionView.class)).hasSize(1);

        UI.getCurrent().navigate(AiAnalysisHistoryView.class);
        assertThat(_find(AiAnalysisHistoryView.class)).hasSize(1);

        UI.getCurrent().navigate(ReportView.class);
        assertThat(_find(ReportView.class)).hasSize(1);

        UI.getCurrent().navigate(ProfileView.class);
        assertThat(_find(ProfileView.class)).hasSize(1);

        UI.getCurrent().navigate(UserManagementView.class);
        assertThat(_find(UserManagementView.class)).hasSize(1);
    }

    @Test
    void operatorIsBlockedFromAdminAndQcOnlyRoutes() {
        User op = authUseCase.register("karibu_op", "OperatorPass1!", "Operator Karibu");
        authSession.setCurrentUser(op);

        UI.getCurrent().navigate(UserManagementView.class);
        assertThat(_find(DashboardView.class)).hasSize(1);

        UI.getCurrent().navigate(InspectionFormView.class);
        assertThat(_find(DashboardView.class)).hasSize(1);

        UI.getCurrent().navigate(AiAnalysisHistoryView.class);
        assertThat(_find(DashboardView.class)).hasSize(1);

        UI.getCurrent().navigate(CorrectiveActionView.class);
        assertThat(_find(CorrectiveActionView.class)).hasSize(1);
    }
}
