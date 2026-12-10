package org.delcom.ifs25003springbootdefectwise.framework.view;

import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.sidenav.SideNav;
import com.vaadin.flow.component.sidenav.SideNavItem;
import org.delcom.ifs25003springbootdefectwise.domain.entity.User;
import org.delcom.ifs25003springbootdefectwise.domain.enums.UserRole;
import org.delcom.ifs25003springbootdefectwise.framework.auth.AuthSession;
import org.delcom.ifs25003springbootdefectwise.framework.view.analytics.AiAnalysisHistoryView;
import org.delcom.ifs25003springbootdefectwise.framework.view.components.UiHelper;
import org.delcom.ifs25003springbootdefectwise.framework.view.correctiveactions.CorrectiveActionView;
import org.delcom.ifs25003springbootdefectwise.framework.view.dashboard.DashboardView;
import org.delcom.ifs25003springbootdefectwise.framework.view.defect.DefectCategoryView;
import org.delcom.ifs25003springbootdefectwise.framework.view.inspections.InspectionFormView;
import org.delcom.ifs25003springbootdefectwise.framework.view.inspections.InspectionListView;
import org.delcom.ifs25003springbootdefectwise.framework.view.production.ProductionBatchView;
import org.delcom.ifs25003springbootdefectwise.framework.view.production.ProductionOrderView;
import org.delcom.ifs25003springbootdefectwise.framework.view.products.ProductListView;
import org.delcom.ifs25003springbootdefectwise.framework.view.reports.ReportView;
import org.delcom.ifs25003springbootdefectwise.framework.view.users.ProfileView;
import org.delcom.ifs25003springbootdefectwise.framework.view.users.UserManagementView;

public class MainLayout extends AppLayout {

    private final AuthSession authSession;

    public MainLayout(AuthSession authSession) {
        this.authSession = authSession;
        setPrimarySection(Section.DRAWER);
        buildHeader();
        buildDrawer();
    }

    private void buildHeader() {
        DrawerToggle toggle = new DrawerToggle();
        toggle.getElement().setAttribute("aria-label", "Toggle menu navigasi");

        Span brand = new Span(VaadinIcon.SHIELD.create(), new Span("DefectWise"));
        brand.addClassName("dw-brand");

        HorizontalLayout left = new HorizontalLayout(toggle, brand);
        left.setAlignItems(FlexComponent.Alignment.CENTER);
        left.setSpacing(true);

        HorizontalLayout right = new HorizontalLayout();
        right.setAlignItems(FlexComponent.Alignment.CENTER);
        right.setSpacing(true);

        authSession.getCurrentUser().ifPresent(user -> {
            Span userName = new Span(user.fullName());
            userName.getStyle().set("font-weight", "600").set("font-size", "0.88rem");
            Span roleBadge = UiHelper.statusBadge(user.role().name(), "info");
            Button logoutBtn = new Button("Keluar", VaadinIcon.SIGN_OUT.create(), e -> authSession.logout());
            logoutBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_SMALL);
            right.add(userName, roleBadge, logoutBtn);
        });

        HorizontalLayout header = new HorizontalLayout(left, right);
        header.setWidthFull();
        header.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);
        header.setAlignItems(FlexComponent.Alignment.CENTER);
        header.addClassName("dw-header");
        header.getElement().setAttribute("role", "banner");
        addToNavbar(header);
    }

    private void buildDrawer() {
        User current = authSession.getCurrentUser().orElse(null);
        UserRole role = current != null ? current.role() : null;

        VerticalLayout drawer = new VerticalLayout();
        drawer.addClassName("dw-drawer");
        drawer.getElement().setAttribute("role", "navigation");
        drawer.getElement().setAttribute("aria-label", "Navigasi utama");
        drawer.setPadding(false);
        drawer.setSpacing(false);

        SideNav mainNav = new SideNav();
        mainNav.setWidthFull();
        mainNav.addItem(new SideNavItem("Dashboard", DashboardView.class, VaadinIcon.DASHBOARD.create()));
        mainNav.addItem(new SideNavItem("Laporan Mutu", ReportView.class, VaadinIcon.CHART_LINE.create()));

        SideNav opsNav = new SideNav();
        opsNav.setWidthFull();
        opsNav.addItem(new SideNavItem("Produk", ProductListView.class, VaadinIcon.PACKAGE.create()));
        opsNav.addItem(new SideNavItem("Pesanan Produksi", ProductionOrderView.class, VaadinIcon.CLIPBOARD_TEXT.create()));
        opsNav.addItem(new SideNavItem("Batch Produksi", ProductionBatchView.class, VaadinIcon.CUBES.create()));
        opsNav.addItem(new SideNavItem("Kategori Cacat", DefectCategoryView.class, VaadinIcon.TAGS.create()));

        SideNav qcNav = new SideNav();
        qcNav.setWidthFull();
        qcNav.addItem(new SideNavItem("Daftar Inspeksi", InspectionListView.class, VaadinIcon.CHECK_SQUARE_O.create()));
        if (role == UserRole.ADMIN || role == UserRole.QC_INSPECTOR) {
            qcNav.addItem(new SideNavItem("Inspeksi Baru", InspectionFormView.class, VaadinIcon.PLUS_CIRCLE_O.create()));
            qcNav.addItem(new SideNavItem("Riwayat Analisis AI", AiAnalysisHistoryView.class, VaadinIcon.LIGHTBULB.create()));
        }
        qcNav.addItem(new SideNavItem("Corrective Action", CorrectiveActionView.class, VaadinIcon.TOOLS.create()));

        SideNav accountNav = new SideNav();
        accountNav.setWidthFull();
        accountNav.addItem(new SideNavItem("Profil Saya", ProfileView.class, VaadinIcon.USER.create()));
        if (role == UserRole.ADMIN) {
            accountNav.addItem(new SideNavItem("Kelola Pengguna", UserManagementView.class, VaadinIcon.USERS.create()));
        }

        drawer.add(
                sectionLabel("Ringkasan"), mainNav,
                sectionLabel("Produksi & Master"), opsNav,
                sectionLabel("Quality Control"), qcNav,
                sectionLabel("Akun"), accountNav
        );
        addToDrawer(drawer);
    }

    private Div sectionLabel(String text) {
        Div d = new Div(text);
        d.addClassName("dw-nav-section");
        return d;
    }
}
