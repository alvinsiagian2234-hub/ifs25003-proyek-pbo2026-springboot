package org.delcom.ifs25003springbootdefectwise.framework.auth;

import com.vaadin.flow.router.BeforeEnterEvent;
import org.delcom.ifs25003springbootdefectwise.domain.enums.UserRole;
import org.delcom.ifs25003springbootdefectwise.framework.view.auth.LoginView;
import org.delcom.ifs25003springbootdefectwise.framework.view.components.UiHelper;
import org.delcom.ifs25003springbootdefectwise.framework.view.dashboard.DashboardView;

public final class RouteAccessGuard {

    private RouteAccessGuard() {
    }

    public static boolean enforceAuthenticated(AuthSession authSession, BeforeEnterEvent event) {
        if (!authSession.isAuthenticated()) {
            event.forwardTo(LoginView.class);
            return false;
        }
        return true;
    }

    public static boolean enforceRole(AuthSession authSession, BeforeEnterEvent event, UserRole... allowedRoles) {
        if (!enforceAuthenticated(authSession, event)) {
            return false;
        }
        if (!authSession.hasRole(allowedRoles)) {
            UiHelper.notifyError("Anda tidak memiliki izin untuk mengakses halaman tersebut.");
            event.rerouteTo(DashboardView.class);
            return false;
        }
        return true;
    }
}
