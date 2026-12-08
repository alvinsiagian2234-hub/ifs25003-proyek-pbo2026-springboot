package org.delcom.ifs25003springbootdefectwise.framework.view.correctiveactions;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25003springbootdefectwise.domain.entity.CorrectiveAction;
import org.delcom.ifs25003springbootdefectwise.domain.entity.User;
import org.delcom.ifs25003springbootdefectwise.domain.enums.CorrectiveActionStatus;
import org.delcom.ifs25003springbootdefectwise.domain.enums.UserRole;
import org.delcom.ifs25003springbootdefectwise.domain.exception.DomainException;
import org.delcom.ifs25003springbootdefectwise.framework.auth.AuthSession;
import org.delcom.ifs25003springbootdefectwise.framework.auth.RouteAccessGuard;
import org.delcom.ifs25003springbootdefectwise.framework.view.MainLayout;
import org.delcom.ifs25003springbootdefectwise.framework.view.components.UiHelper;
import org.delcom.ifs25003springbootdefectwise.usecase.auth.UserManagementUseCase;
import org.delcom.ifs25003springbootdefectwise.usecase.correctiveaction.CorrectiveActionUseCase;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Route(value = "corrective-actions", layout = MainLayout.class)
@PageTitle("Corrective Action — DefectWise")
public class CorrectiveActionView extends VerticalLayout implements BeforeEnterObserver {

    private final AuthSession authSession;
    private final CorrectiveActionUseCase actionUseCase;
    private final UserManagementUseCase userMgmtUseCase;

    private final ComboBox<CorrectiveActionStatus> statusFilter = new ComboBox<>("Filter Status");
    private final Grid<CorrectiveAction> grid = new Grid<>(CorrectiveAction.class, false);
    private final Div emptyBox = UiHelper.emptyState(VaadinIcon.TOOLS,
            "Belum ada tindakan perbaikan", "Tindakan perbaikan dapat dibuat dari halaman Detail Inspeksi.");
    private Map<Integer, String> userNameMap = Map.of();

    public CorrectiveActionView(AuthSession authSession, CorrectiveActionUseCase actionUseCase, UserManagementUseCase userMgmtUseCase) {
        this.authSession = authSession;
        this.actionUseCase = actionUseCase;
        this.userMgmtUseCase = userMgmtUseCase;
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
        add(UiHelper.pageHeader("Corrective Action & Verifikasi",
                "Pemantauan penugasan perbaikan, catatan pelaksanaan operator, dan verifikasi QC."));

        statusFilter.setItems(CorrectiveActionStatus.values());
        statusFilter.setClearButtonVisible(true);
        statusFilter.addValueChangeListener(e -> refresh());

        Div filterPanel = new Div(statusFilter);
        filterPanel.addClassName("dw-panel");

        grid.addColumn(a -> "#" + a.id()).setHeader("ID").setAutoWidth(true);
        grid.addColumn(a -> "Inspeksi #" + a.inspectionId()).setHeader("Referensi").setAutoWidth(true);
        grid.addColumn(CorrectiveAction::title).setHeader("Judul Tindakan").setFlexGrow(1);
        grid.addColumn(a -> userNameMap.getOrDefault(a.assignedTo(), "#" + a.assignedTo())).setHeader("Penanggung Jawab").setAutoWidth(true);
        grid.addColumn(a -> UiHelper.formatDate(a.dueDate())).setHeader("Tenggat").setAutoWidth(true);
        grid.addComponentColumn(a -> UiHelper.badgeForStatus(a.status().name())).setHeader("Status").setAutoWidth(true);
        grid.addComponentColumn(this::buildActions).setHeader("Tindak Lanjut").setAutoWidth(true);
        grid.setWidthFull();

        Div panel = new Div(grid, emptyBox);
        panel.addClassName("dw-panel");
        add(filterPanel, panel);
    }

    private HorizontalLayout buildActions(CorrectiveAction a) {
        User actor = authSession.requireCurrentUser();
        boolean isQcOrAdmin = actor.role() == UserRole.ADMIN || actor.role() == UserRole.QC_INSPECTOR;
        HorizontalLayout row = new HorizontalLayout();

        if (a.status() == CorrectiveActionStatus.OPEN) {
            Button startBtn = new Button("Mulai", e -> runAndRefresh(() -> actionUseCase.startProgress(actor, a.id()), "Tindakan dimulai."));
            startBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SMALL);
            row.add(startBtn);
        }
        if (a.status() == CorrectiveActionStatus.IN_PROGRESS) {
            Button submitBtn = new Button("Ajukan Verifikasi", e -> openNotesDialog(
                    "Ajukan Verifikasi", "Catatan Pelaksanaan", "Kirim ke QC",
                    notes -> actionUseCase.submitForVerification(actor, a.id(), notes)));
            submitBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SMALL);
            row.add(submitBtn);
        }
        if (isQcOrAdmin && a.status() == CorrectiveActionStatus.WAITING_VERIFICATION) {
            Button verifyBtn = new Button("Verifikasi", e -> openNotesDialog(
                    "Verifikasi Tindakan", "Catatan Verifikasi QC (Opsional)", "Setujui Verifikasi",
                    notes -> actionUseCase.verify(actor, a.id(), true, notes)));
            verifyBtn.addThemeVariants(ButtonVariant.LUMO_SUCCESS, ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SMALL);

            Button returnBtn = new Button("Kembalikan", e -> openNotesDialog(
                    "Kembalikan ke Operator", "Alasan Pengembalian (Wajib)", "Kembalikan",
                    notes -> actionUseCase.verify(actor, a.id(), false, notes)));
            returnBtn.addThemeVariants(ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_SMALL);
            row.add(verifyBtn, returnBtn);
        }
        if (isQcOrAdmin && a.status() == CorrectiveActionStatus.VERIFIED) {
            Button closeBtn = new Button("Tutup", e -> runAndRefresh(() -> actionUseCase.close(actor, a.id()), "Tindakan ditutup."));
            closeBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SMALL);
            row.add(closeBtn);
        }
        if (isQcOrAdmin && (a.status() == CorrectiveActionStatus.CLOSED || a.status() == CorrectiveActionStatus.REJECTED)) {
            Button reopenBtn = new Button("Buka Ulang", e -> openNotesDialog(
                    "Buka Ulang Tindakan", "Alasan Pembukaan Ulang (Wajib)", "Buka Ulang",
                    notes -> actionUseCase.reopen(actor, a.id(), notes)));
            reopenBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_SMALL);
            row.add(reopenBtn);
        }
        return row;
    }

    private void openNotesDialog(String title, String label, String confirmText, java.util.function.Consumer<String> action) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle(title);
        dialog.setWidth("420px");
        TextArea notes = new TextArea(label);
        notes.setWidthFull();
        dialog.add(notes);
        Button ok = new Button(confirmText, e -> {
            try {
                action.accept(notes.getValue());
                UiHelper.notifySuccess("Status tindakan perbaikan diperbarui.");
                dialog.close();
                refresh();
            } catch (DomainException ex) {
                UiHelper.notifyError(ex.getMessage());
            }
        });
        ok.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        dialog.getFooter().add(new Button("Batal", e -> dialog.close()), ok);
        dialog.open();
    }

    private void runAndRefresh(Runnable op, String okMsg) {
        try {
            op.run();
            UiHelper.notifySuccess(okMsg);
            refresh();
        } catch (DomainException ex) {
            UiHelper.notifyError(ex.getMessage());
        }
    }

    private void refresh() {
        User actor = authSession.requireCurrentUser();
        userNameMap = userMgmtUseCase.listActiveOperatorsAndStaff(actor).stream()
                .collect(Collectors.toMap(User::id, User::fullName));
        List<CorrectiveAction> items = actionUseCase.listForUser(actor, statusFilter.getValue());
        grid.setItems(items);
        grid.setVisible(!items.isEmpty());
        emptyBox.setVisible(items.isEmpty());
    }
}
