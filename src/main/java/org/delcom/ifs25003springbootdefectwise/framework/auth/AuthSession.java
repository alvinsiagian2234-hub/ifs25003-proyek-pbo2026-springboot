package org.delcom.ifs25003springbootdefectwise.framework.auth;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.server.VaadinSession;
import com.vaadin.flow.server.WrappedSession;
import jakarta.servlet.http.HttpSession;
import org.delcom.ifs25003springbootdefectwise.domain.entity.User;
import org.delcom.ifs25003springbootdefectwise.domain.enums.UserRole;
import org.delcom.ifs25003springbootdefectwise.usecase.auth.AuthUseCase;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;

@Component
public class AuthSession {

    private static final String SESSION_USER_KEY = "defectwise.authenticated.user";

    private final AuthUseCase authUseCase;

    public AuthSession(AuthUseCase authUseCase) {
        this.authUseCase = authUseCase;
    }

    public User login(String username, String password) {
        User user = authenticate(username, password);
        setCurrentUser(user);
        return user;
    }

    public User login(HttpSession session, String username, String password) {
        Objects.requireNonNull(session, "session");
        User user = authenticate(username, password);
        session.setAttribute(SESSION_USER_KEY, user);
        return user;
    }

    public boolean isAuthenticated(HttpSession session) {
        return session != null && session.getAttribute(SESSION_USER_KEY) instanceof User;
    }

    private User authenticate(String username, String password) {
        return authUseCase.login(username, password);
    }

    public void setCurrentUser(User user) {
        VaadinSession session = VaadinSession.getCurrent();
        if (session != null) {
            session.setAttribute(SESSION_USER_KEY, user);
        }
    }

    public Optional<User> getCurrentUser() {
        VaadinSession session = VaadinSession.getCurrent();
        if (session == null) {
            return Optional.empty();
        }
        Object attr = session.getAttribute(SESSION_USER_KEY);
        return attr instanceof User u ? Optional.of(u) : Optional.empty();
    }

    public User requireCurrentUser() {
        return getCurrentUser().orElse(null);
    }

    public boolean isAuthenticated() {
        return getCurrentUser().isPresent();
    }

    public boolean hasRole(UserRole... roles) {
        return getCurrentUser()
                .map(u -> Arrays.stream(roles).anyMatch(r -> r == u.role()))
                .orElse(false);
    }

    public void logout() {
        User current = getCurrentUser().orElse(null);
        authUseCase.logout(current);
        VaadinSession session = VaadinSession.getCurrent();
        if (session != null) {
            session.setAttribute(SESSION_USER_KEY, null);
            WrappedSession wrapped = session.getSession();
            if (wrapped != null) {
                wrapped.invalidate();
            }
            session.close();
        }
        UI ui = UI.getCurrent();
        if (ui != null) {
            ui.getPage().setLocation("/login");
        }
    }
}
