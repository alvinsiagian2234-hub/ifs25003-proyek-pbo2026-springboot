package org.delcom.ifs25003springbootdefectwise.framework.view.products;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25003springbootdefectwise.domain.entity.Product;
import org.delcom.ifs25003springbootdefectwise.domain.entity.User;
import org.delcom.ifs25003springbootdefectwise.domain.enums.UserRole;
import org.delcom.ifs25003springbootdefectwise.domain.exception.DomainException;
import org.delcom.ifs25003springbootdefectwise.framework.auth.AuthSession;
import org.delcom.ifs25003springbootdefectwise.framework.auth.RouteAccessGuard;
import org.delcom.ifs25003springbootdefectwise.framework.view.MainLayout;
import org.delcom.ifs25003springbootdefectwise.framework.view.components.UiHelper;
import org.delcom.ifs25003springbootdefectwise.usecase.product.ProductUseCase;

import java.util.List;

@Route(value = "products", layout = MainLayout.class)
@PageTitle("Produk — DefectWise")
public class ProductListView extends VerticalLayout implements BeforeEnterObserver {

    private final AuthSession authSession;
    private final ProductUseCase productUseCase;

    private final TextField searchField = new TextField("Cari SKU / Nama / Jenis");
    private final ComboBox<String> statusFilter = new ComboBox<>("Status");
    private final ComboBox<String> sortFilter = new ComboBox<>("Urutkan");
    private final Grid<Product> grid = new Grid<>(Product.class, false);
    private final Div emptyBox = UiHelper.emptyState(VaadinIcon.PACKAGE,
            "Belum ada data produk", "Administrator dapat menambahkan master produk konveksi baru.");

    public ProductListView(AuthSession authSession, ProductUseCase productUseCase) {
        this.authSession = authSession;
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
        Button addBtn = new Button("Tambah Produk", VaadinIcon.PLUS.create(), e -> openForm(null));
        addBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        add(isAdmin
                ? UiHelper.pageHeader("Manajemen Produk Konveksi", "Master produk yang digunakan pada pesanan dan inspeksi.", addBtn)
                : UiHelper.pageHeader("Daftar Produk Konveksi", "Daftar master produk aktif dan riwayat produk."));

        searchField.setPlaceholder("Contoh: SKU-01 atau Kaos");
        searchField.setClearButtonVisible(true);
        searchField.setWidth("260px");
        statusFilter.setItems("Semua", "Aktif", "Nonaktif");
        statusFilter.setValue("Semua");
        sortFilter.setItems("created_at", "name", "sku", "product_type");
        sortFilter.setItemLabelGenerator(key -> switch (key) {
            case "sku" -> "SKU";
            case "product_type" -> "Jenis Produk";
            case "created_at" -> "Terbaru";
            default -> "Nama Produk";
        });
        sortFilter.setValue("created_at");

        Button filterBtn = new Button("Cari", VaadinIcon.SEARCH.create(), e -> refresh());
        filterBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        Div filterPanel = new Div();
        filterPanel.addClassName("dw-panel");
        Div filterBar = new Div(searchField, statusFilter, sortFilter, filterBtn);
        filterBar.addClassName("dw-filter-bar");
        filterPanel.add(filterBar);

        grid.addColumn(Product::sku).setHeader("SKU").setAutoWidth(true);
        grid.addColumn(Product::name).setHeader("Nama Produk").setFlexGrow(1);
        grid.addColumn(Product::productType).setHeader("Jenis").setAutoWidth(true);
        grid.addComponentColumn(p -> UiHelper.badgeForStatus(p.active() ? "AKTIF" : "NONAKTIF")).setHeader("Status").setAutoWidth(true);
        grid.addColumn(p -> UiHelper.formatDateTime(p.updatedAt())).setHeader("Diperbarui").setAutoWidth(true);
        if (isAdmin) {
            grid.addComponentColumn(p -> {
                Button edit = new Button("Ubah", VaadinIcon.EDIT.create(), e -> openForm(p));
                edit.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_SMALL);
                Button del = new Button("Hapus", VaadinIcon.TRASH.create(), e ->
                        UiHelper.confirm("Hapus Produk?", "Hapus permanen produk " + p.sku() + "? Produk yang sudah dipakai pesanan tidak dapat dihapus.",
                                "Hapus", true, () -> {
                                    try {
                                        productUseCase.delete(authSession.requireCurrentUser(), p.id());
                                        UiHelper.notifySuccess("Produk dihapus.");
                                        refresh();
                                    } catch (DomainException ex) {
                                        UiHelper.notifyError(ex.getMessage());
                                    }
                                }));
                del.addThemeVariants(ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_SMALL);
                return new HorizontalLayout(edit, del);
            }).setHeader("Aksi").setAutoWidth(true);
        }
        grid.setWidthFull();

        Div tablePanel = new Div(grid, emptyBox);
        tablePanel.addClassName("dw-panel");
        add(filterPanel, tablePanel);
    }

    private void refresh() {
        User actor = authSession.requireCurrentUser();
        Boolean activeOnly = switch (statusFilter.getValue()) {
            case "Aktif" -> Boolean.TRUE;
            case "Nonaktif" -> Boolean.FALSE;
            default -> null;
        };
        boolean ascending = !"created_at".equals(sortFilter.getValue());
        List<Product> items = productUseCase.search(actor, searchField.getValue(), activeOnly, sortFilter.getValue(), ascending);
        grid.setItems(items);
        grid.setVisible(!items.isEmpty());
        emptyBox.setVisible(items.isEmpty());
    }

    private void openForm(Product existing) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle(existing == null ? "Tambah Produk Baru" : "Ubah Produk " + existing.sku());
        dialog.setWidth("460px");

        TextField sku = new TextField("SKU");
        sku.setWidthFull();
        sku.setRequiredIndicatorVisible(true);
        TextField name = new TextField("Nama Produk");
        name.setWidthFull();
        name.setRequiredIndicatorVisible(true);
        ComboBox<String> type = new ComboBox<>("Jenis Produk");
        type.setItems("Kaos", "Kemeja", "Jaket", "Celana", "Seragam", "Hoodie", "Lainnya");
        type.setAllowCustomValue(true);
        type.addCustomValueSetListener(e -> type.setValue(e.getDetail()));
        type.setWidthFull();
        type.setRequiredIndicatorVisible(true);
        TextArea desc = new TextArea("Deskripsi");
        desc.setWidthFull();
        Checkbox active = new Checkbox("Produk Aktif", existing == null || existing.active());

        if (existing != null) {
            sku.setValue(existing.sku());
            name.setValue(existing.name());
            type.setValue(existing.productType());
            desc.setValue(existing.description() == null ? "" : existing.description());
        }

        VerticalLayout body = new VerticalLayout(sku, name, type, desc);
        if (existing != null) {
            body.add(active);
        }
        body.setPadding(false);
        dialog.add(body);

        Button cancel = new Button("Batal", e -> dialog.close());
        Button save = new Button("Simpan", e -> {
            try {
                User actor = authSession.requireCurrentUser();
                if (existing == null) {
                    productUseCase.create(actor, sku.getValue(), name.getValue(), type.getValue(), desc.getValue());
                    UiHelper.notifySuccess("Produk berhasil ditambahkan.");
                } else {
                    productUseCase.update(actor, existing.id(), sku.getValue(), name.getValue(),
                            type.getValue(), desc.getValue(), active.getValue());
                    UiHelper.notifySuccess("Produk berhasil diperbarui.");
                }
                dialog.close();
                refresh();
            } catch (DomainException ex) {
                UiHelper.notifyError(ex.getMessage());
            }
        });
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        dialog.getFooter().add(cancel, save);
        dialog.open();
    }
}
