package org.delcom.ifs25003springbootdefectwise.framework.view.auth;

import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Main;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;
import org.delcom.ifs25003springbootdefectwise.domain.exception.DomainException;
import org.delcom.ifs25003springbootdefectwise.framework.auth.AuthSession;
import org.delcom.ifs25003springbootdefectwise.framework.view.components.UiHelper;
import org.delcom.ifs25003springbootdefectwise.framework.view.dashboard.DashboardView;
import org.delcom.ifs25003springbootdefectwise.usecase.auth.AuthUseCase;

@Route("register")
@PageTitle("Registrasi — DefectWise")
public class RegisterView extends Main implements BeforeEnterObserver {

    private final AuthSession authSession;
    private final AuthUseCase authUseCase;

    public RegisterView(AuthSession authSession, AuthUseCase authUseCase) {
        this.authSession = authSession;
        this.authUseCase = authUseCase;
        addClassName("dw-auth-shell");

        VerticalLayout card = new VerticalLayout();
        card.addClassName("dw-auth-card");
        card.setPadding(false);
        card.setSpacing(true);

        Span brand = new Span(VaadinIcon.SHIELD.create(), new Span("DefectWise"));
        brand.addClassName("dw-brand");

        H1 title = new H1("Registrasi Akun Operator");
        title.getStyle().set("font-size", "1.35rem").set("margin", "0.25rem 0 0");
        Paragraph subtitle = new Paragraph("Akun baru otomatis mendapat peran PRODUCTION_OPERATOR. Perubahan peran hanya dilakukan Administrator.");
        subtitle.addClassName("dw-page-subtitle");

        Div errorBox = new Div();
        errorBox.addClassNames("dw-alert", "dw-alert-danger");
        errorBox.setVisible(false);

        TextField fullNameField = new TextField("Nama Lengkap");
        fullNameField.setWidthFull();
        fullNameField.setRequiredIndicatorVisible(true);

        TextField usernameField = new TextField("Username");
        usernameField.setWidthFull();
        usernameField.setRequiredIndicatorVisible(true);

        PasswordField passwordField = new PasswordField("Password (minimal 8 karakter)");
        passwordField.setWidthFull();
        passwordField.setRequiredIndicatorVisible(true);

        PasswordField confirmField = new PasswordField("Konfirmasi Password");
        confirmField.setWidthFull();
        confirmField.setRequiredIndicatorVisible(true);

        ProgressBar progressBar = new ProgressBar();
        progressBar.setIndeterminate(true);
        progressBar.setVisible(false);

        Button registerBtn = new Button("Daftar", VaadinIcon.USER_CHECK.create(), e -> {
            errorBox.setVisible(false);
            if (!passwordField.getValue().equals(confirmField.getValue())) {
                errorBox.setText("Konfirmasi password tidak cocok.");
                errorBox.setVisible(true);
                return;
            }
            progressBar.setVisible(true);
            try {
                authUseCase.register(usernameField.getValue(), passwordField.getValue(), fullNameField.getValue());
                UiHelper.notifySuccess("Registrasi berhasil. Silakan login menggunakan akun Anda.");
                UI.getCurrent().navigate(LoginView.class);
            } catch (DomainException ex) {
                progressBar.setVisible(false);
                errorBox.setText(ex.getMessage());
                errorBox.setVisible(true);
            }
        });
        registerBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        registerBtn.setWidthFull();
        registerBtn.addClickShortcut(Key.ENTER);

        Div footer = new Div(new Span("Sudah memiliki akun? "), new RouterLink("Masuk di sini", LoginView.class));
        footer.getStyle().set("font-size", "0.86rem").set("color", "var(--dw-text-secondary)").set("margin-top", "0.5rem");

        card.add(brand, title, subtitle, errorBox, fullNameField, usernameField, passwordField, confirmField, progressBar, registerBtn, footer);
        add(card);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (authSession.isAuthenticated()) {
            event.rerouteTo(DashboardView.class);
        } else if (!authUseCase.isSelfRegistrationAllowed()) {
            UiHelper.notifyError("Pendaftaran mandiri saat ini dinonaktifkan.");
            event.rerouteTo(LoginView.class);
        }
    }
}