package org.delcom.ifs25003springbootdefectwise.framework.view.components;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public final class UiHelper {

    public static final DateTimeFormatter DATE_TIME_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm");
    public static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy");

    private UiHelper() {
    }

    public static void notifySuccess(String message) {
        Notification n = Notification.show(message, 3500, Notification.Position.TOP_END);
        n.addThemeVariants(NotificationVariant.LUMO_SUCCESS);
    }

    public static void notifyError(String message) {
        Notification n = Notification.show(message, 4500, Notification.Position.TOP_END);
        n.addThemeVariants(NotificationVariant.LUMO_ERROR);
    }

    public static void notifyInfo(String message) {
        Notification n = Notification.show(message, 3500, Notification.Position.TOP_END);
        n.addThemeVariants(NotificationVariant.LUMO_PRIMARY);
    }

    public static String formatDateTime(LocalDateTime value) {
        return value == null ? "—" : DATE_TIME_FMT.format(value);
    }

    public static String formatDate(LocalDate value) {
        return value == null ? "—" : DATE_FMT.format(value);
    }

    public static Span statusBadge(String text, String tone) {
        Span badge = new Span(text);
        badge.addClassNames("dw-badge", "dw-badge-" + tone);
        return badge;
    }

    public static Span badgeForStatus(String status) {
        if (status == null) {
            return statusBadge("—", "neutral");
        }
        return switch (status) {
            case "COMPLETED", "REVIEWED", "VERIFIED", "CLOSED", "APPROVED", "AKTIF" -> statusBadge(status, "success");
            case "IN_PROGRESS", "SUBMITTED", "READY_FOR_INSPECTION", "PLANNED", "GENERATED" -> statusBadge(status, "info");
            case "WAITING_VERIFICATION", "MEDIUM", "HIGH", "OPEN" -> statusBadge(status, "warning");
            case "CANCELLED", "REJECTED", "FAILED", "CRITICAL", "NONAKTIF" -> statusBadge(status, "danger");
            default -> statusBadge(status, "neutral");
        };
    }

    public static Div metricCard(String label, String value, String subtitle) {
        Div card = new Div();
        card.addClassName("dw-metric-card");
        Span lbl = new Span(label);
        lbl.addClassName("dw-metric-label");
        Span val = new Span(value);
        val.addClassName("dw-metric-value");
        card.add(lbl, val);
        if (subtitle != null && !subtitle.isBlank()) {
            Span sub = new Span(subtitle);
            sub.addClassName("dw-metric-sub");
            card.add(sub);
        }
        return card;
    }

    public static HorizontalLayout pageHeader(String title, String subtitle, Button... actions) {
        VerticalLayout left = new VerticalLayout();
        left.setPadding(false);
        left.setSpacing(false);
        H2 h2 = new H2(title);
        h2.addClassName("dw-page-title");
        left.add(h2);
        if (subtitle != null && !subtitle.isBlank()) {
            Paragraph p = new Paragraph(subtitle);
            p.addClassName("dw-page-subtitle");
            left.add(p);
        }
        HorizontalLayout bar = new HorizontalLayout(left);
        bar.addClassName("dw-page-header");
        bar.setWidthFull();
        if (actions.length > 0) {
            HorizontalLayout right = new HorizontalLayout(actions);
            right.setSpacing(true);
            bar.add(right);
        }
        return bar;
    }

    public static Div emptyState(VaadinIcon iconType, String title, String guidance) {
        Div box = new Div();
        box.addClassName("dw-empty-state");
        Icon icon = iconType.create();
        icon.setSize("28px");
        icon.getStyle().set("color", "var(--dw-text-secondary)");
        Paragraph h = new Paragraph(title);
        h.getStyle().set("font-weight", "600").set("color", "var(--dw-text)").set("margin", "0.5rem 0 0.25rem");
        Paragraph p = new Paragraph(guidance);
        p.getStyle().set("margin", "0").set("font-size", "0.88rem");
        box.add(icon, h, p);
        return box;
    }

    public static void confirm(String header, String message, String confirmLabel, boolean danger, Runnable onConfirm) {
        ConfirmDialog dialog = new ConfirmDialog();
        dialog.setHeader(header);
        dialog.setText(message);
        dialog.setCancelable(true);
        dialog.setCancelText("Batal");
        dialog.setConfirmText(confirmLabel);
        if (danger) {
            dialog.setConfirmButtonTheme(ButtonVariant.LUMO_ERROR.getVariantName() + " " + ButtonVariant.LUMO_PRIMARY.getVariantName());
        } else {
            dialog.setConfirmButtonTheme(ButtonVariant.LUMO_PRIMARY.getVariantName());
        }
        dialog.addConfirmListener(e -> onConfirm.run());
        dialog.open();
    }
}
