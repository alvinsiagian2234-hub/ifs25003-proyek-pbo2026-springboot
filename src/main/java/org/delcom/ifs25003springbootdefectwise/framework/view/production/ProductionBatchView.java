package org.delcom.ifs25003springbootdefectwise.framework.view.production;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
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
import org.delcom.ifs25003springbootdefectwise.domain.entity.ProductionBatch;
import org.delcom.ifs25003springbootdefectwise.domain.entity.ProductionOrder;
import org.delcom.ifs25003springbootdefectwise.domain.entity.User;
import org.delcom.ifs25003springbootdefectwise.domain.enums.ProductionBatchStatus;
import org.delcom.ifs25003springbootdefectwise.domain.enums.UserRole;
import org.delcom.ifs25003springbootdefectwise.domain.exception.DomainException;
import org.delcom.ifs25003springbootdefectwise.framework.auth.AuthSession;
import org.delcom.ifs25003springbootdefectwise.framework.auth.RouteAccessGuard;
import org.delcom.ifs25003springbootdefectwise.framework.view.MainLayout;
import org.delcom.ifs25003springbootdefectwise.framework.view.components.UiHelper;
import org.delcom.ifs25003springbootdefectwise.usecase.production.ProductionBatchUseCase;
import org.delcom.ifs25003springbootdefectwise.usecase.production.ProductionOrderUseCase;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Route(value = "batches", layout = MainLayout.class)
@PageTitle("Batch Produksi — DefectWise")
public class ProductionBatchView extends VerticalLayout implements BeforeEnterObserver {

    private final AuthSession authSession;
    private final ProductionBatchUseCase batchUseCase;
    private final ProductionOrderUseCase orderUseCase;

    private final Grid<ProductionBatch> grid = new Grid<>(ProductionBatch.class, false);
    private final Div emptyBox = UiHelper.emptyState(VaadinIcon.CUBES,
            "Belum ada batch produksi", "Buat batch dari pesanan produksi aktif agar operator dan QC dapat memprosesnya.");
    private Map<Integer, ProductionOrder> orderMap = Map.of();

    public ProductionBatchView(AuthSession authSession, ProductionBatchUseCase batchUseCase, ProductionOrderUseCase orderUseCase) {
        this.authSession = authSession;
        this.batchUseCase = batchUseCase;
        this.orderUseCase = orderUseCase;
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
        boolean canUpdateProgress = authSession.hasRole(UserRole.ADMIN, UserRole.PRODUCTION_OPERATOR);

        Button addBtn = new Button("Buat Batch", VaadinIcon.PLUS.create(), e -> openCreateDialog());
        addBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        add(isAdmin
                ? UiHelper.pageHeader("Batch Produksi", "Pelaksanaan produksi per batch, kuantitas aktual, dan kesiapan inspeksi.", addBtn)
                : UiHelper.pageHeader("Batch Produksi", "Pantau dan perbarui progres produksi batch."));

        grid.addColumn(ProductionBatch::batchCode).setHeader("Kode Batch").setAutoWidth(true);
        grid.addColumn(b -> {
            ProductionOrder o = orderMap.get(b.productionOrderId());
            return o != null ? o.orderNumber() : "#" + b.productionOrderId();
        }).setHeader("No. Pesanan").setAutoWidth(true);
        grid.addColumn(b -> b.producedQuantity() + " / " + b.targetQuantity()).setHeader("Aktual / Target").setAutoWidth(true);
        grid.addComponentColumn(b -> UiHelper.badgeForStatus(b.status().name())).setHeader("Status").setAutoWidth(true);
        grid.addColumn(b -> UiHelper.formatDateTime(b.startedAt())).setHeader("Mulai").setAutoWidth(true);
        grid.addColumn(b -> b.notes() == null ? "—" : b.notes()).setHeader("Catatan").setFlexGrow(1);

        if (canUpdateProgress) {
            grid.addComponentColumn(b -> {
                HorizontalLayout actions = new HorizontalLayout();
                Button upd = new Button("Progres", VaadinIcon.SLIDERS.create(), e -> openProgressDialog(b));
                upd.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_SMALL);
                actions.add(upd);
                if (isAdmin) {
                    Button del = new Button("Hapus", VaadinIcon.TRASH.create(), e ->
                            UiHelper.confirm("Hapus Batch?", "Hapus batch " + b.batchCode() + "?", "Hapus", true, () -> {
                                try {
                                    batchUseCase.delete(authSession.requireCurrentUser(), b.id());
                                    UiHelper.notifySuccess("Batch dihapus.");
                                    refresh();
                                } catch (DomainException ex) {
                                    UiHelper.notifyError(ex.getMessage());
                                }
                            }));
                    del.addThemeVariants(ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_SMALL);
                    actions.add(del);
                }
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
        orderMap = orderUseCase.listAll(actor).stream().collect(Collectors.toMap(ProductionOrder::id, o -> o));
        List<ProductionBatch> items = batchUseCase.listAll(actor);
        grid.setItems(items);
        grid.setVisible(!items.isEmpty());
        emptyBox.setVisible(items.isEmpty());
    }

    private void openCreateDialog() {
        User actor = authSession.requireCurrentUser();
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Buat Batch Produksi");
        dialog.setWidth("460px");

        TextField code = new TextField("Kode Batch");
        code.setWidthFull();
        code.setRequiredIndicatorVisible(true);
        code.setPlaceholder("BATCH-2026-001");

        ComboBox<ProductionOrder> orderBox = new ComboBox<>("Pesanan Produksi");
        orderBox.setItems(orderUseCase.listAll(actor));
        orderBox.setItemLabelGenerator(o -> o.orderNumber() + " (" + o.status() + ")");
        orderBox.setWidthFull();
        orderBox.setRequiredIndicatorVisible(true);

        IntegerField targetQty = new IntegerField("Target Kuantitas Batch");
        targetQty.setMin(1);
        targetQty.setValue(100);
        targetQty.setWidthFull();

        TextArea notes = new TextArea("Catatan Operasional");
        notes.setWidthFull();

        VerticalLayout body = new VerticalLayout(code, orderBox, targetQty, notes);
        body.setPadding(false);
        dialog.add(body);

        Button save = new Button("Simpan", e -> {
            try {
                if (orderBox.getValue() == null || targetQty.getValue() == null) {
                    UiHelper.notifyError("Pesanan produksi dan target kuantitas wajib diisi.");
                    return;
                }
                batchUseCase.create(actor, code.getValue(), orderBox.getValue().id(), targetQty.getValue(), notes.getValue());
                UiHelper.notifySuccess("Batch produksi berhasil dibuat.");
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

    private void openProgressDialog(ProductionBatch batch) {
        User actor = authSession.requireCurrentUser();
        boolean isAdmin = actor.role() == UserRole.ADMIN;
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Perbarui Progres " + batch.batchCode());
        dialog.setWidth("440px");

        IntegerField produced = new IntegerField("Kuantitas Aktual (Maks: " + batch.targetQuantity() + ")");
        produced.setMin(0);
        produced.setMax(batch.targetQuantity());
        produced.setValue(batch.producedQuantity());
        produced.setWidthFull();

        List<ProductionBatchStatus> choices = new ArrayList<>();
        choices.add(batch.status());
        for (ProductionBatchStatus s : ProductionBatchStatus.values()) {
            if (batch.status().canTransitionTo(s, isAdmin)) {
                choices.add(s);
            }
        }
        ComboBox<ProductionBatchStatus> statusBox = new ComboBox<>("Status Batch");
        statusBox.setItems(choices);
        statusBox.setValue(batch.status());
        statusBox.setWidthFull();

        TextArea notes = new TextArea("Catatan Operasional");
        notes.setValue(batch.notes() == null ? "" : batch.notes());
        notes.setWidthFull();

        VerticalLayout body = new VerticalLayout(produced, statusBox, notes);
        body.setPadding(false);
        dialog.add(body);

        Button save = new Button("Simpan Progres", e -> {
            try {
                if (produced.getValue() == null) {
                    UiHelper.notifyError("Kuantitas aktual wajib diisi.");
                    return;
                }
                batchUseCase.updateProgress(actor, batch.id(), produced.getValue(), statusBox.getValue(), notes.getValue());
                UiHelper.notifySuccess("Progres batch diperbarui.");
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
}
