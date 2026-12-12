package org.delcom.ifs25003springbootdefectwise.framework.view;

import jakarta.servlet.http.HttpSession;
import org.delcom.ifs25003springbootdefectwise.domain.entity.User;
import org.delcom.ifs25003springbootdefectwise.domain.enums.UserRole;
import org.delcom.ifs25003springbootdefectwise.domain.exception.ValidationException;
import org.delcom.ifs25003springbootdefectwise.framework.auth.AuthSession;
import org.delcom.ifs25003springbootdefectwise.usecase.auth.AuthUseCase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.time.LocalDateTime;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LightweightLoginFilterTest {

    private static final Pattern CSRF_INPUT = Pattern.compile("name=\"_csrf\" value=\"([^\"]+)\"");

    private AuthUseCase authUseCase;
    private AuthSession authSession;
    private LightweightLoginFilter filter;

    @BeforeEach
    void setUp() {
        authUseCase = mock(AuthUseCase.class);
        authSession = new AuthSession(authUseCase);
        filter = new LightweightLoginFilter(authSession, authUseCase);
    }

    @Test
    void servesAStandaloneLoginPageWithoutVaadinAssets() throws Exception {
        when(authUseCase.isSelfRegistrationAllowed()).thenReturn(true);
        MockHttpServletRequest request = request("GET");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        String html = response.getContentAsString();
        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(response.getContentType()).isEqualTo("text/html;charset=UTF-8");
        assertThat(response.getHeader("Cache-Control")).isEqualTo("no-store");
        assertThat(html).contains("<html lang=\"id\">", "name=\"_csrf\"", "for=\"login-username\"",
                "id=\"login-submit\"", "href=\"/register\"");
        assertThat(html).doesNotContain("<script", "VAADIN/build", "lumo.css", "defectwise.css");
        assertThat(chain.getRequest()).isNull();
    }

    @Test
    void servesTheApplicationRootAsLoginForAnonymousVisitors() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/");
        request.setServletPath("/");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(response.getContentAsString()).contains("id=\"login-submit\"", "action=\"/login\"");
        assertThat(response.getContentAsString()).doesNotContain("VAADIN/build");
        assertThat(chain.getRequest()).isNull();
    }

    @Test
    void forwardsAuthenticatedApplicationRootToVaadin() throws Exception {
        User user = new User(1, "alice", "hash", "Alice", UserRole.PRODUCTION_OPERATOR,
                true, null, LocalDateTime.now(), LocalDateTime.now());
        when(authUseCase.login("alice", "secret")).thenReturn(user);
        MockHttpServletRequest loginRequest = request("GET");
        MockHttpServletResponse loginResponse = new MockHttpServletResponse();
        filter.doFilter(loginRequest, loginResponse, new MockFilterChain());
        HttpSession session = loginRequest.getSession(false);
        authSession.login(session, "alice", "secret");

        MockHttpServletRequest rootRequest = new MockHttpServletRequest("GET", "/");
        rootRequest.setServletPath("/");
        rootRequest.setSession(session);
        MockHttpServletResponse rootResponse = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(rootRequest, rootResponse, chain);

        assertThat(chain.getRequest()).isSameAs(rootRequest);
    }

    @Test
    void authenticatesWithCsrfAndRotatesTheSessionId() throws Exception {
        MockHttpServletRequest getRequest = request("GET");
        MockHttpServletResponse getResponse = new MockHttpServletResponse();
        filter.doFilter(getRequest, getResponse, new MockFilterChain());
        HttpSession session = getRequest.getSession(false);
        String originalSessionId = session.getId();
        String csrfToken = csrfToken(getResponse.getContentAsString());
        User user = new User(1, "alice", "hash", "Alice", UserRole.PRODUCTION_OPERATOR,
                true, null, LocalDateTime.now(), LocalDateTime.now());
        when(authUseCase.login("alice", "secret")).thenReturn(user);

        MockHttpServletRequest postRequest = request("POST");
        postRequest.setSession(session);
        postRequest.setParameter("_csrf", csrfToken);
        postRequest.setParameter("username", "alice");
        postRequest.setParameter("password", "secret");
        MockHttpServletResponse postResponse = new MockHttpServletResponse();

        filter.doFilter(postRequest, postResponse, new MockFilterChain());

        assertThat(postResponse.getStatus()).isEqualTo(303);
        assertThat(postResponse.getHeader("Location")).isEqualTo("/");
        assertThat(session.getId()).isNotEqualTo(originalSessionId);
        assertThat(authSession.isAuthenticated(session)).isTrue();
        assertThat(session.getAttribute(LightweightLoginFilter.CSRF_SESSION_ATTRIBUTE)).isNull();
        verify(authUseCase).login("alice", "secret");
    }

    @Test
    void rejectsLoginWithoutValidCsrfToken() throws Exception {
        MockHttpServletRequest request = request("POST");
        request.setParameter("username", "alice");
        request.setParameter("password", "secret");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        assertThat(response.getStatus()).isEqualTo(403);
        assertThat(response.getContentAsString()).contains("Sesi login tidak valid");
        verify(authUseCase, org.mockito.Mockito.never()).login("alice", "secret");
    }

    @Test
    void escapesAuthenticationErrorsBeforeRenderingThem() throws Exception {
        MockHttpServletRequest getRequest = request("GET");
        MockHttpServletResponse getResponse = new MockHttpServletResponse();
        filter.doFilter(getRequest, getResponse, new MockFilterChain());
        MockHttpServletRequest postRequest = request("POST");
        postRequest.setSession(getRequest.getSession(false));
        postRequest.setParameter("_csrf", csrfToken(getResponse.getContentAsString()));
        postRequest.setParameter("username", "alice");
        postRequest.setParameter("password", "secret");
        when(authUseCase.login("alice", "secret")).thenThrow(new ValidationException("<script>alert(1)</script>"));
        MockHttpServletResponse postResponse = new MockHttpServletResponse();

        filter.doFilter(postRequest, postResponse, new MockFilterChain());

        assertThat(postResponse.getStatus()).isEqualTo(200);
        assertThat(postResponse.getContentAsString()).contains("&lt;script&gt;alert(1)&lt;/script&gt;");
        assertThat(postResponse.getContentAsString()).doesNotContain("<script>alert(1)</script>");
    }

    @Test
    void letsRequestsToOtherPathsContinueToVaadin() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/profile");
        request.setServletPath("/profile");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertThat(chain.getRequest()).isSameAs(request);
    }

    @Test
    void letsVaadinInitializationRequestsAtRootContinueToVaadin() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/");
        request.setServletPath("/");
        request.setParameter("v-r", "init");
        request.setParameter("location", "register");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertThat(chain.getRequest()).isSameAs(request);
        assertThat(response.getContentAsString()).isEmpty();
    }

    private static MockHttpServletRequest request(String method) {
        MockHttpServletRequest request = new MockHttpServletRequest(method, "/login");
        request.setServletPath("/login");
        return request;
    }

    private static String csrfToken(String html) {
        Matcher matcher = CSRF_INPUT.matcher(html);
        assertThat(matcher.find()).isTrue();
        return matcher.group(1);
    }
}
