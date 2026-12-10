package org.delcom.ifs25003springbootdefectwise.framework.view;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletResponseWrapper;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Set;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 1)
public class ImmutableStaticAssetCacheFilter extends OncePerRequestFilter {

    private static final String IMMUTABLE_CACHE_CONTROL = "public, max-age=31536000, immutable";
    private static final Set<String> VERSIONED_STYLES = Set.of("/lumo/lumo.css", "/styles/defectwise.css");
    private static final Set<String> HASHED_EXTENSIONS = Set.of("js", "css", "svg", "woff", "woff2");
    private static final int MIN_HASH_LENGTH = 8;
    private static final int MAX_VERSION_LENGTH = 64;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !("GET".equals(request.getMethod()) || "HEAD".equals(request.getMethod()))
                || !isImmutableAsset(request);
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain chain
    ) throws ServletException, IOException {
        chain.doFilter(request, new ImmutableCacheResponse(response));
    }

    private boolean isImmutableAsset(HttpServletRequest request) {
        String path = request.getRequestURI();
        String contextPath = request.getContextPath();
        if (contextPath != null && !contextPath.isEmpty() && path.startsWith(contextPath)) {
            path = path.substring(contextPath.length());
        }

        if (path.startsWith("/VAADIN/build/")) {
            return isHashedBuildAsset(path.substring(path.lastIndexOf('/') + 1));
        }

        if (VERSIONED_STYLES.contains(path)) {
            return isVersionHash(request.getParameter("v-c"));
        }

        if (path.startsWith("/VAADIN/static/")) {
            return isVersionHash(request.getParameter("v"));
        }

        return false;
    }

    /** Nama file build Vaadin berbentuk "nama-HASH.ext", HASH minimal 8 karakter dan mengandung huruf besar/angka. */
    private static boolean isHashedBuildAsset(String filename) {
        int dot = filename.lastIndexOf('.');
        if (dot <= 0 || !HASHED_EXTENSIONS.contains(filename.substring(dot + 1))) {
            return false;
        }
        if (!hasUpperCaseOrDigit(filename)) {
            return false;
        }
        String base = filename.substring(0, dot);
        int end = base.length();
        if (end < MIN_HASH_LENGTH + 2) {
            return false;
        }
        for (int i = end - MIN_HASH_LENGTH; i < end; i++) {
            if (!isHashChar(base.charAt(i))) {
                return false;
            }
        }
        for (int p = end - MIN_HASH_LENGTH - 1; p >= 1; p--) {
            char c = base.charAt(p);
            if (c == '-') {
                return true;
            }
            if (!isHashChar(c)) {
                return false;
            }
        }
        return false;
    }

    private static final class ImmutableCacheResponse extends HttpServletResponseWrapper {

        private ImmutableCacheResponse(HttpServletResponse response) {
            super(response);
            setHeader("Cache-Control", IMMUTABLE_CACHE_CONTROL);
        }

        @Override
        public void setHeader(String name, String value) {
            super.setHeader(name, isCacheControl(name) ? IMMUTABLE_CACHE_CONTROL : value);
        }

        @Override
        public void addHeader(String name, String value) {
            if (isCacheControl(name)) {
                super.setHeader(name, IMMUTABLE_CACHE_CONTROL);
            } else {
                super.addHeader(name, value);
            }
        }

        private static boolean isCacheControl(String name) {
            return "Cache-Control".equalsIgnoreCase(name);
        }
    }

    private static boolean isVersionHash(String value) {
        if (value == null || value.length() < MIN_HASH_LENGTH || value.length() > MAX_VERSION_LENGTH) {
            return false;
        }
        for (int i = 0; i < value.length(); i++) {
            if (!isHexChar(value.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    private static boolean hasUpperCaseOrDigit(String value) {
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if ((c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9')) {
                return true;
            }
        }
        return false;
    }

    private static boolean isHashChar(char c) {
        return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9') || c == '_' || c == '-';
    }

    private static boolean isHexChar(char c) {
        return (c >= '0' && c <= '9') || (c >= 'a' && c <= 'f') || (c >= 'A' && c <= 'F');
    }
}