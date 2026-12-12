package org.delcom.ifs25003springbootdefectwise.framework.view;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.delcom.ifs25003springbootdefectwise.domain.exception.DomainException;
import org.delcom.ifs25003springbootdefectwise.framework.auth.AuthSession;
import org.delcom.ifs25003springbootdefectwise.usecase.auth.AuthUseCase;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.HtmlUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 2)
public class LightweightLoginFilter extends OncePerRequestFilter {

    static final String CSRF_SESSION_ATTRIBUTE = LightweightLoginFilter.class.getName() + ".csrf";
    private static final String CSRF_PARAMETER = "_csrf";
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final AuthSession authSession;
    private final AuthUseCase authUseCase;

    public LightweightLoginFilter(AuthSession authSession, AuthUseCase authUseCase) {
        this.authSession = authSession;
        this.authUseCase = authUseCase;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String method = request.getMethod();
        String path = requestPath(request);
        return !("/login".equals(path) && ("GET".equals(method) || "POST".equals(method))
                || "/".equals(path) && "GET".equals(method) && request.getParameter("v-r") == null);
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain chain
    ) throws ServletException, IOException {
        if ("GET".equals(request.getMethod())) {
            serveLoginPage(request, response, chain);
        } else {
            setNoStoreHeaders(response);
            processLogin(request, response);
        }
    }

    private void serveLoginPage(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain chain
    ) throws ServletException, IOException {
        String path = requestPath(request);
        HttpSession session = request.getSession(false);
        if ("/".equals(path) && authSession.isAuthenticated(session)) {
            chain.doFilter(request, response);
            return;
        }
        setNoStoreHeaders(response);
        if ("/login".equals(path) && authSession.isAuthenticated(session)) {
            redirectToApplication(request, response);
            return;
        }
        if (session == null) {
            session = request.getSession(true);
        }
        writeLoginPage(request, response, csrfToken(session), null);
    }

    private void processLogin(HttpServletRequest request, HttpServletResponse response) throws IOException {
        request.setCharacterEncoding(StandardCharsets.UTF_8.name());
        HttpSession session = request.getSession(false);
        if (!isValidCsrfToken(request, session)) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            HttpSession freshSession = session == null ? request.getSession(true) : session;
            writeLoginPage(request, response, csrfToken(freshSession),
                    "Sesi login tidak valid. Muat ulang halaman lalu coba lagi.");
            return;
        }

        try {
            authSession.login(session, request.getParameter("username"), request.getParameter("password"));
            request.changeSessionId();
            session.removeAttribute(CSRF_SESSION_ATTRIBUTE);
            response.setStatus(HttpServletResponse.SC_SEE_OTHER);
            response.setHeader("Location", applicationUrl(request));
        } catch (DomainException exception) {
            writeLoginPage(request, response, csrfToken(session), exception.getMessage());
        }
    }

    private static boolean isValidCsrfToken(HttpServletRequest request, HttpSession session) {
        if (session == null) {
            return false;
        }
        Object expected = session.getAttribute(CSRF_SESSION_ATTRIBUTE);
        String submitted = request.getParameter(CSRF_PARAMETER);
        return expected instanceof String expectedToken
                && submitted != null
                && MessageDigest.isEqual(
                        expectedToken.getBytes(StandardCharsets.UTF_8),
                        submitted.getBytes(StandardCharsets.UTF_8)
                );
    }

    private static String csrfToken(HttpSession session) {
        Object existing = session.getAttribute(CSRF_SESSION_ATTRIBUTE);
        if (existing instanceof String token) {
            return token;
        }
        byte[] bytes = new byte[32];
        SECURE_RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        session.setAttribute(CSRF_SESSION_ATTRIBUTE, token);
        return token;
    }

    private void writeLoginPage(
            HttpServletRequest request,
            HttpServletResponse response,
            String csrfToken,
            String errorMessage
    ) throws IOException {
        String error = errorMessage == null
                ? ""
                : "<p class=\"error\" role=\"alert\">" + HtmlUtils.htmlEscape(errorMessage) + "</p>";
        String registrationLink = authUseCase.isSelfRegistrationAllowed()
                ? "<p class=\"register\">Belum memiliki akun operator? <a href=\""
                + HtmlUtils.htmlEscape(contextPath(request) + "/register")
                + "\">Daftar akun baru</a></p>"
                : "";
        String html = """
                <!doctype html>
                <html lang="id">
                <head>
                  <meta charset="UTF-8">
                  <meta name="viewport" content="width=device-width, initial-scale=1">
                  <meta name="description" content="Masuk ke DefectWise, sistem pengendalian mutu produksi konveksi.">
                  <meta name="color-scheme" content="light">
                  <title>Masuk — DefectWise</title>
                  <link rel="icon" href="data:,">
                  <style>
                    :root { color-scheme: light; font-family: system-ui, -apple-system, "Segoe UI", sans-serif; color: #0f172a; background: #f1f5f9; }
                    * { box-sizing: border-box; }
                    body { min-height: 100vh; margin: 0; padding: 24px; display: grid; place-items: center; background: linear-gradient(160deg, #f8fafc, #eff6ff); }
                    main { width: min(100%, 420px); padding: 32px; border: 1px solid #e2e8f0; border-radius: 12px; background: #fff; box-shadow: 0 8px 24px rgb(15 23 42 / 8%); }
                    .brand { margin: 0 0 24px; color: #2563eb; font-size: 1.05rem; font-weight: 700; letter-spacing: -0.02em; }
                    h1 { margin: 0; font-size: 1.35rem; }
                    .subtitle { margin: 8px 0 24px; color: #64748b; font-size: 0.9rem; line-height: 1.5; }
                    .error { margin: 0 0 16px; padding: 12px 14px; border: 1px solid #fca5a5; border-radius: 8px; background: #fef2f2; color: #991b1b; font-size: 0.9rem; }
                    label { display: block; margin: 16px 0 6px; font-size: 0.9rem; font-weight: 600; }
                    input { width: 100%; min-height: 44px; padding: 10px 12px; border: 1px solid #cbd5e1; border-radius: 6px; background: #fff; color: inherit; font: inherit; }
                    input:focus-visible, button:focus-visible, a:focus-visible { outline: 3px solid #93c5fd; outline-offset: 2px; }
                    button { width: 100%; min-height: 44px; margin-top: 24px; border: 0; border-radius: 6px; background: #2563eb; color: #fff; font: inherit; font-weight: 600; cursor: pointer; }
                    button:hover { background: #1d4ed8; }
                    .register { margin: 20px 0 0; color: #64748b; font-size: 0.88rem; }
                    a { color: #1d4ed8; font-weight: 600; }
                    @media (max-width: 480px) { main { padding: 24px; } }
                  </style>
                </head>
                <body>
                  <main>
                    <p class="brand">DefectWise</p>
                    <h1>Masuk ke Sistem QC</h1>
                    <p class="subtitle">Pengendalian mutu produksi konveksi berbasis data dan inspeksi terstruktur.</p>
                    __ERROR__
                    <form method="post" action="__LOGIN_URL__">
                      <input type="hidden" name="_csrf" value="__CSRF_TOKEN__">
                      <label for="login-username">Username</label>
                      <input id="login-username" name="username" type="text" autocomplete="username" placeholder="Masukkan username" required>
                      <label for="login-password">Password</label>
                      <input id="login-password" name="password" type="password" autocomplete="current-password" placeholder="Masukkan password" required>
                      <button id="login-submit" type="submit">Masuk</button>
                    </form>
                    __REGISTER_LINK__
                  </main>
                </body>
                </html>
                """;
        html = html.replace("__ERROR__", error)
                .replace("__LOGIN_URL__", HtmlUtils.htmlEscape(contextPath(request) + "/login"))
                .replace("__CSRF_TOKEN__", HtmlUtils.htmlEscape(csrfToken))
                .replace("__REGISTER_LINK__", registrationLink);
        response.setContentType("text/html;charset=UTF-8");
        response.getWriter().write(html);
    }

    private static String requestPath(HttpServletRequest request) {
        String requestUri = request.getRequestURI();
        String contextPath = contextPath(request);
        if (requestUri != null && requestUri.startsWith(contextPath)) {
            return requestUri.substring(contextPath.length());
        }
        return request.getServletPath();
    }

    private static String contextPath(HttpServletRequest request) {
        String contextPath = request.getContextPath();
        return contextPath == null ? "" : contextPath;
    }

    private static String applicationUrl(HttpServletRequest request) {
        return contextPath(request) + "/";
    }

    private static void redirectToApplication(HttpServletRequest request, HttpServletResponse response) {
        response.setStatus(HttpServletResponse.SC_SEE_OTHER);
        response.setHeader("Location", applicationUrl(request));
    }

    private static void setNoStoreHeaders(HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        response.setHeader("X-Content-Type-Options", "nosniff");
    }
}
