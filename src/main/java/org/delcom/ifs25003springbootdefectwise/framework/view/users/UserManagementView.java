package org.delcom.ifs25003springbootdefectwise.framework.view.users;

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
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25003springbootdefectwise.domain.entity.User;
import org.delcom.ifs25003springbootdefectwise.domain.enums.UserRole;
import org.delcom.ifs25003springbootdefectwise.domain.exception.DomainException;
import org.delcom.ifs25003springbootdefectwise.framework.auth.AuthSession;
import org.delcom.ifs25003springbootdefectwise.framework.auth.RouteAccessGuard;
import org.delcom.ifs25003springbootdefectwise.framework.view.MainLayout;
import org.delcom.ifs25003springbootdefectwise.framework.view.components.UiHelper;
import org.delcom.ifs25003springbootdefectwise.usecase.auth.UserManagementUseCase;

@Route(value = "users", layout = MainLayout.class)
@PageTitle("Manajemen Pengguna — DefectWise")
public class UserManagementView extends VerticalLayout implements BeforeEnterObserver {

    private final AuthSession authSession;
    private final UserManagementUseCase userMgmtUseCase;
    private final Grid<User> grid = new Grid<>(User.class, false);

    public UserManagementView(AuthSession authSession, UserManagementUseCase userMgmtUseCase) {
        this.authSession = authSession;
        this.userMgmtUseCase = userMgmtUseCase;
        addClassName("dw-page");
        setPadding(false);
        setSpacing(true);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (!RouteAccessGuard.enforceRole(authSession, event, UserRole.ADMIN)) {
            return;
        }
        buildOnce();
        refresh();
    }

    private void buildOnce() {
        if (getComponentCount() > 0) {
            return;
        }
        Button addBtn = new Button("Tambah Pengguna", VaadinIcon.USER_CHECK.create(), e -> openCreateDialog());
        addBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        add(UiHelper.pageHeader("Manajemen Pengguna & Hak Akses",
                "Pengelolaan akun, penetapan role, dan aktivasi/nonaktivasi pengguna khusus Administrator.", addBtn));

        grid.addColumn(User::username).setHeader("Username").setAutoWidth(true);
        grid.addColumn(User::fullName).setHeader("Nama Lengkap").setFlexGrow(1);
        grid.addComponentColumn(u -> UiHelper.statusBadge(u.role().name(), "info")).setHeader("Role").setAutoWidth(true);
        grid.addComponentColumn(u -> UiHelper.badgeForStatus(u.active() ? "AKTIF" : "NONAKTIF")).setHeader("Status").setAutoWidth(true);
        grid.addColumn(u -> UiHelper.formatDateTime(u.createdAt())).setHeader("Terdaftar").setAutoWidth(true);
        grid.addComponentColumn(u -> {
            Button edit = new Button("Ubah", VaadinIcon.EDIT.create(), e -> openEditDialog(u));
            edit.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_SMALL);
            Button resetPw = new Button("Reset PW", VaadinIcon.KEY.create(), e -> openResetPasswordDialog(u));
            resetPw.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_SMALL);
            return new HorizontalLayout(edit, resetPw);
        }).setHeader("Aksi").setAutoWidth(true);
        grid.setWidthFull();

        Div panel = new Div(grid);
        panel.addClassName("dw-panel");
        add(panel);
    }

    private void refresh() {
        grid.setItems(userMgmtUseCase.listAll(authSession.requireCurrentUser()));
    }

    private void openCreateDialog() {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Tambah Pengguna Baru");
        dialog.setWidth("440px");

        TextField username = new TextField("Username");
        username.setWidthFull();
        TextField fullName = new TextField("Nama Lengkap");
        fullName.setWidthFull();
        PasswordField password = new PasswordField("Password Awal (min 8 karakter)");
        password.setWidthFull();
        ComboBox<UserRole> role = new ComboBox<>("Role");
        role.setItems(UserRole.values());
        role.setValue(UserRole.QC_INSPECTOR);
        role.setWidthFull();

        VerticalLayout body = new VerticalLayout(username, fullName, password, role);
        body.setPadding(false);
        dialog.add(body);

        Button save = new Button("Simpan", e -> {
            try {
                userMgmtUseCase.createUser(authSession.requireCurrentUser(),
                        username.getValue(), password.getValue(), fullName.getValue(), role.getValue());
                UiHelper.notifySuccess("Pengguna berhasil ditambahkan.");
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

    private void openEditDialog(User target) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Ubah Pengguna: " + target.username());
        dialog.setWidth("420px");

        TextField fullName = new TextField("Nama Lengkap");
        fullName.setValue(target.fullName());
        fullName.setWidthFull();
        ComboBox<UserRole> role = new ComboBox<>("Role");
        role.setItems(UserRole.values());
        role.setValue(target.role());
        role.setWidthFull();
        Checkbox active = new Checkbox("Akun Aktif", target.active());

        VerticalLayout body = new VerticalLayout(fullName, role, active);
        body.setPadding(false);
        dialog.add(body);

        Button save = new Button("Simpan", e -> {
            try {
                userMgmtUseCase.updateUser(authSession.requireCurrentUser(),
                        target.id(), fullName.getValue(), role.getValue(), active.getValue());
                UiHelper.notifySuccess("Pengguna diperbarui.");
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

    private void openResetPasswordDialog(User target) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Reset Password: " + target.username());
        dialog.setWidth("400px");

        PasswordField newPw = new PasswordField("Password Baru (min 8 karakter)");
        newPw.setWidthFull();
        dialog.add(newPw);

        Button save = new Button("Reset", e -> {
            try {
                userMgmtUseCase.resetPassword(authSession.requireCurrentUser(), target.id(), newPw.getValue());
                UiHelper.notifySuccess("Password pengguna direset.");
                dialog.close();
            } catch (DomainException ex) {
                UiHelper.notifyError(ex.getMessage());
            }
        });
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        dialog.getFooter().add(new Button("Batal", e -> dialog.close()), save);
        dialog.open();
    }
}
