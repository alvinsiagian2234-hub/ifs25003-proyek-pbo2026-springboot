package org.delcom.ifs25003springbootdefectwise.framework.view.auth;

import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;
import org.delcom.ifs25003springbootdefectwise.domain.exception.DomainException;
import org.delcom.ifs25003springbootdefectwise.framework.auth.AuthSession;
import org.delcom.ifs25003springbootdefectwise.framework.view.dashboard.DashboardView;
import org.delcom.ifs25003springbootdefectwise.usecase.auth.AuthUseCase;

@Route("login")
@PageTitle("Masuk — DefectWise")
public class LoginView extends Div implements BeforeEnterObserver {

    private final AuthSession authSession;

    public LoginView(AuthSession authSession, AuthUseCase authUseCase) {
        this.authSession = authSession;
        addClassName("dw-auth-shell");

        VerticalLayout card = new VerticalLayout();
        card.addClassName("dw-auth-card");
        card.setPadding(false);
        card.setSpacing(true);

        Span brand = new Span(VaadinIcon.SHIELD.create(), new Span("DefectWise"));
        brand.addClassName("dw-brand");

        H1 title = new H1("Masuk ke Sistem QC");
        title.getStyle().set("font-size", "1.35rem").set("margin", "0.25rem 0 0");
        Paragraph subtitle = new Paragraph("Pengendalian mutu produksi konveksi berbasis data dan inspeksi terstruktur.");
        subtitle.addClassName("dw-page-subtitle");

        Div errorBox = new Div();
        errorBox.addClassNames("dw-alert", "dw-alert-danger");
        errorBox.setVisible(false);

        TextField usernameField = new TextField("Username");
        usernameField.setWidthFull();
        usernameField.setRequiredIndicatorVisible(true);
        usernameField.setPlaceholder("Masukkan username");

        PasswordField passwordField = new PasswordField("Password");
        passwordField.setWidthFull();
        passwordField.setRequiredIndicatorVisible(true);
        passwordField.setPlaceholder("Masukkan password");

        Button submitBtn = new Button("Masuk", VaadinIcon.SIGN_IN.create(), e -> {
            errorBox.setVisible(false);
            try {
                authSession.login(usernameField.getValue(), passwordField.getValue());
                UI.getCurrent().navigate(DashboardView.class);
            } catch (DomainException ex) {
                errorBox.setText(ex.getMessage());
                errorBox.setVisible(true);
            }
        });
        submitBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        submitBtn.setWidthFull();
        submitBtn.addClickShortcut(Key.ENTER);

        card.add(brand, title, subtitle, errorBox, usernameField, passwordField, submitBtn);

        if (authUseCase.isSelfRegistrationAllowed()) {
            Div footer = new Div(new Span("Belum memiliki akun operator? "), new RouterLink("Daftar akun baru", RegisterView.class));
            footer.getStyle().set("font-size", "0.86rem").set("color", "var(--dw-text-secondary)").set("margin-top", "0.5rem");
            card.add(footer);
        }

        add(card);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (authSession.isAuthenticated()) {
            event.rerouteTo(DashboardView.class);
        }
    }
}
