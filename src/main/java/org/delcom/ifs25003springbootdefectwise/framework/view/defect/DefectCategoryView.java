package org.delcom.ifs25003springbootdefectwise.framework.view.defect;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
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
import org.delcom.ifs25003springbootdefectwise.domain.entity.DefectCategory;
import org.delcom.ifs25003springbootdefectwise.domain.entity.User;
import org.delcom.ifs25003springbootdefectwise.domain.enums.UserRole;
import org.delcom.ifs25003springbootdefectwise.domain.exception.DomainException;
import org.delcom.ifs25003springbootdefectwise.framework.auth.AuthSession;
import org.delcom.ifs25003springbootdefectwise.framework.auth.RouteAccessGuard;
import org.delcom.ifs25003springbootdefectwise.framework.view.MainLayout;
import org.delcom.ifs25003springbootdefectwise.framework.view.components.UiHelper;
import org.delcom.ifs25003springbootdefectwise.usecase.defect.DefectCategoryUseCase;

import java.util.List;

@Route(value = "defect-categories", layout = MainLayout.class)
@PageTitle("Kategori Kecacatan — DefectWise")
public class DefectCategoryView extends VerticalLayout implements BeforeEnterObserver {

    private final AuthSession authSession;
    private final DefectCategoryUseCase categoryUseCase;
    private final Grid<DefectCategory> grid = new Grid<>(DefectCategory.class, false);
    private final Div emptyBox = UiHelper.emptyState(VaadinIcon.TAGS,
            "Belum ada kategori kecacatan", "Tambahkan kategori untuk klasifikasi temuan inspeksi yang konsisten.");

    public DefectCategoryView(AuthSession authSession, DefectCategoryUseCase categoryUseCase) {
        this.authSession = authSession;
        this.categoryUseCase = categoryUseCase;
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
        Button addBtn = new Button("Tambah Kategori", VaadinIcon.PLUS.create(), e -> openForm(null));
        addBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        add(isAdmin
                ? UiHelper.pageHeader("Master Kategori Kecacatan", "Kamus standar jenis kecacatan produk konveksi.", addBtn)
                : UiHelper.pageHeader("Kategori Kecacatan", "Daftar kategori kecacatan untuk pencatatan inspeksi."));

        grid.addColumn(DefectCategory::code).setHeader("Kode").setAutoWidth(true);
        grid.addColumn(DefectCategory::name).setHeader("Nama Kategori").setAutoWidth(true);
        grid.addColumn(c -> c.description() == null ? "—" : c.description()).setHeader("Deskripsi").setFlexGrow(1);
        grid.addComponentColumn(c -> UiHelper.badgeForStatus(c.active() ? "AKTIF" : "NONAKTIF")).setHeader("Status").setAutoWidth(true);
        if (isAdmin) {
            grid.addComponentColumn(c -> {
                Button edit = new Button("Ubah", VaadinIcon.EDIT.create(), e -> openForm(c));
                edit.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_SMALL);
                Button del = new Button("Hapus", VaadinIcon.TRASH.create(), e ->
                        UiHelper.confirm("Hapus Kategori?", "Hapus kategori " + c.code() + "?", "Hapus", true, () -> {
                            try {
                                categoryUseCase.delete(authSession.requireCurrentUser(), c.id());
                                UiHelper.notifySuccess("Kategori dihapus.");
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
        Div panel = new Div(grid, emptyBox);
        panel.addClassName("dw-panel");
        add(panel);
    }

    private void refresh() {
        List<DefectCategory> items = categoryUseCase.listAll(authSession.requireCurrentUser());
        grid.setItems(items);
        grid.setVisible(!items.isEmpty());
        emptyBox.setVisible(items.isEmpty());
    }

    private void openForm(DefectCategory existing) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle(existing == null ? "Tambah Kategori Kecacatan" : "Ubah Kategori " + existing.code());
        dialog.setWidth("440px");

        TextField code = new TextField("Kode Kategori");
        code.setWidthFull();
        code.setRequiredIndicatorVisible(true);
        TextField name = new TextField("Nama Kategori");
        name.setWidthFull();
        name.setRequiredIndicatorVisible(true);
        TextArea desc = new TextArea("Deskripsi");
        desc.setWidthFull();
        Checkbox active = new Checkbox("Kategori Aktif", existing == null || existing.active());

        if (existing != null) {
            code.setValue(existing.code());
            name.setValue(existing.name());
            desc.setValue(existing.description() == null ? "" : existing.description());
        }

        VerticalLayout body = new VerticalLayout(code, name, desc);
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
                    categoryUseCase.create(actor, code.getValue(), name.getValue(), desc.getValue());
                    UiHelper.notifySuccess("Kategori ditambahkan.");
                } else {
                    categoryUseCase.update(actor, existing.id(), code.getValue(), name.getValue(), desc.getValue(), active.getValue());
                    UiHelper.notifySuccess("Kategori diperbarui.");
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
