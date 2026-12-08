package org.delcom.ifs25003springbootdefectwise.framework.view.production;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25003springbootdefectwise.domain.entity.Product;
import org.delcom.ifs25003springbootdefectwise.domain.entity.ProductionOrder;
import org.delcom.ifs25003springbootdefectwise.domain.entity.User;
import org.delcom.ifs25003springbootdefectwise.domain.enums.ProductionOrderStatus;
import org.delcom.ifs25003springbootdefectwise.domain.enums.UserRole;
import org.delcom.ifs25003springbootdefectwise.domain.exception.DomainException;
import org.delcom.ifs25003springbootdefectwise.framework.auth.AuthSession;
import org.delcom.ifs25003springbootdefectwise.framework.auth.RouteAccessGuard;
import org.delcom.ifs25003springbootdefectwise.framework.view.MainLayout;
import org.delcom.ifs25003springbootdefectwise.framework.view.components.UiHelper;
import org.delcom.ifs25003springbootdefectwise.usecase.product.ProductUseCase;
import org.delcom.ifs25003springbootdefectwise.usecase.production.ProductionOrderUseCase;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Route(value = "production-orders", layout = MainLayout.class)
@PageTitle("Pesanan Produksi — DefectWise")
public class ProductionOrderView extends VerticalLayout implements BeforeEnterObserver {

    private final AuthSession authSession;
    private final ProductionOrderUseCase orderUseCase;
    private final ProductUseCase productUseCase;

    private final Grid<ProductionOrder> grid = new Grid<>(ProductionOrder.class, false);
    private final Div emptyBox = UiHelper.emptyState(VaadinIcon.CLIPBOARD_TEXT,
            "Belum ada pesanan produksi", "Buat pesanan produksi untuk memecahnya menjadi batch dan menjalankan inspeksi.");
    private Map<Integer, Product> productMap = Map.of();

    public ProductionOrderView(AuthSession authSession, ProductionOrderUseCase orderUseCase, ProductUseCase productUseCase) {
        this.authSession = authSession;
        this.orderUseCase = orderUseCase;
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
        boolean isAdmin = authSession.hasRole(UserRole.ADMIN);
        Button addBtn = new Button("Buat Pesanan", VaadinIcon.PLUS.create(), e -> openCreateDialog());
        addBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        add(isAdmin
                ? UiHelper.pageHeader("Pesanan Produksi", "Rencana produksi per produk beserta target kuantitas dan status.", addBtn)
                : UiHelper.pageHeader("Pesanan Produksi", "Daftar pesanan produksi aktif dan histori."));

        grid.addColumn(ProductionOrder::orderNumber).setHeader("No. Pesanan").setAutoWidth(true);
        grid.addColumn(o -> {
            Product p = productMap.get(o.productId());
            return p != null ? p.sku() + " — " + p.name() : "#" + o.productId();
        }).setHeader("Produk").setFlexGrow(1);
        grid.addColumn(ProductionOrder::plannedQuantity).setHeader("Target Unit").setAutoWidth(true);
        grid.addColumn(o -> UiHelper.formatDate(o.dueDate())).setHeader("Target Selesai").setAutoWidth(true);
        grid.addComponentColumn(o -> UiHelper.badgeForStatus(o.status().name())).setHeader("Status").setAutoWidth(true);
        if (isAdmin) {
            grid.addComponentColumn(o -> {
                HorizontalLayout actions = new HorizontalLayout();
                Button statusBtn = new Button("Status", VaadinIcon.EXCHANGE.create(), e -> openStatusDialog(o));
                statusBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_SMALL);
                Button delBtn = new Button("Hapus", VaadinIcon.TRASH.create(), e ->
                        UiHelper.confirm("Hapus Pesanan?", "Hapus pesanan " + o.orderNumber() + "?", "Hapus", true, () -> {
                            try {
                                orderUseCase.delete(authSession.requireCurrentUser(), o.id());
                                UiHelper.notifySuccess("Pesanan dihapus.");
                                refresh();
                            } catch (DomainException ex) {
                                UiHelper.notifyError(ex.getMessage());
                            }
                        }));
                delBtn.addThemeVariants(ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_SMALL);
                actions.add(statusBtn, delBtn);
                return actions;
            }).setHeader("Aksi").setAutoWidth(true);
        }
        grid.setWidthFull();
        Div panel = new Div(grid, emptyBox);
        panel.addClassName("dw-panel");
        add(panel);
    }

    private void refresh() {
        User actor = authSession.requireCurrentUser();
        productMap = productUseCase.search(actor, null, null, "name", true).stream()
                .collect(Collectors.toMap(Product::id, p -> p));
        List<ProductionOrder> items = orderUseCase.listAll(actor);
        grid.setItems(items);
        grid.setVisible(!items.isEmpty());
        emptyBox.setVisible(items.isEmpty());
    }

    private void openCreateDialog() {
        User actor = authSession.requireCurrentUser();
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Buat Pesanan Produksi");
        dialog.setWidth("480px");

        TextField orderNo = new TextField("Nomor Pesanan");
        orderNo.setWidthFull();
        orderNo.setRequiredIndicatorVisible(true);
        orderNo.setPlaceholder("PO-2026-001");

        ComboBox<Product> productBox = new ComboBox<>("Produk Aktif");
        productBox.setItems(productUseCase.listActive(actor));
        productBox.setItemLabelGenerator(p -> p.sku() + " — " + p.name());
        productBox.setWidthFull();
        productBox.setRequiredIndicatorVisible(true);

        TextField ref = new TextField("Referensi Internal (Opsional)");
        ref.setWidthFull();
        IntegerField qty = new IntegerField("Kuantitas Rencana");
        qty.setMin(1);
        qty.setValue(100);
        qty.setWidthFull();
        DatePicker due = new DatePicker("Tanggal Target Selesai");
        due.setWidthFull();
        ComboBox<ProductionOrderStatus> initStatus = new ComboBox<>("Status Awal");
        initStatus.setItems(ProductionOrderStatus.DRAFT, ProductionOrderStatus.PLANNED, ProductionOrderStatus.IN_PROGRESS);
        initStatus.setValue(ProductionOrderStatus.PLANNED);
        initStatus.setWidthFull();
        TextArea notes = new TextArea("Catatan");
        notes.setWidthFull();

        VerticalLayout body = new VerticalLayout(orderNo, productBox, ref, qty, due, initStatus, notes);
        body.setPadding(false);
        dialog.add(body);

        Button save = new Button("Simpan", e -> {
            try {
                if (productBox.getValue() == null || qty.getValue() == null) {
                    UiHelper.notifyError("Produk dan kuantitas rencana wajib diisi.");
                    return;
                }
                orderUseCase.create(actor, orderNo.getValue(), productBox.getValue().id(), ref.getValue(),
                        qty.getValue(), due.getValue(), initStatus.getValue(), notes.getValue());
                UiHelper.notifySuccess("Pesanan produksi berhasil dibuat.");
                dialog.close();
                refresh();
            } catch (DomainException ex) {
                UiHelper.notifyError(ex.getMessage());
            }
        });
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        dialog.getFooter().add(new Button("Batal", e -> dialog.close()), save);
        dialog.open();
    }

    private void openStatusDialog(ProductionOrder order) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Ubah Status " + order.orderNumber());
        dialog.setWidth("380px");
        ComboBox<ProductionOrderStatus> nextStatus = new ComboBox<>("Status Baru");
        List<ProductionOrderStatus> allowed = java.util.Arrays.stream(ProductionOrderStatus.values())
                .filter(s -> order.status().canTransitionTo(s)).toList();
        nextStatus.setItems(allowed);
        nextStatus.setWidthFull();
        dialog.add(nextStatus);

        Button save = new Button("Perbarui Status", e -> {
            try {
                orderUseCase.changeStatus(authSession.requireCurrentUser(), order.id(), nextStatus.getValue());
                UiHelper.notifySuccess("Status pesanan diperbarui.");
                dialog.close();
                refresh();
            } catch (DomainException ex) {
                UiHelper.notifyError(ex.getMessage());
            }
        });
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        save.setEnabled(!allowed.isEmpty());
        dialog.getFooter().add(new Button("Batal", e -> dialog.close()), save);
        dialog.open();
    }
}
