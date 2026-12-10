package org.delcom.ifs25003springbootdefectwise.framework.view;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Set;
import java.util.regex.Pattern;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 1)
public class ImmutableStaticAssetCacheFilter extends OncePerRequestFilter {

    private static final String IMMUTABLE_CACHE_CONTROL = "public, max-age=31536000, immutable";
    private static final Pattern HASHED_BUILD_ASSET =
            Pattern.compile("(?=.*[A-Z0-9]).+-[A-Za-z0-9_-]{8,}\\.(?:js|css|svg|woff2?)");
    private static final Pattern VERSION_HASH = Pattern.compile("[A-Fa-f0-9]{8,64}");
    private static final Set<String> VERSIONED_STYLES = Set.of("/lumo/lumo.css", "/styles/defectwise.css");

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !isImmutableAsset(request);
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain chain
    ) throws ServletException, IOException {
        response.setHeader("Cache-Control", IMMUTABLE_CACHE_CONTROL);
        chain.doFilter(request, response);
    }

    private boolean isImmutableAsset(HttpServletRequest request) {
        String path = request.getRequestURI();
        String contextPath = request.getContextPath();
        if (contextPath != null && !contextPath.isEmpty() && path.startsWith(contextPath)) {
            path = path.substring(contextPath.length());
        }

        if (path.startsWith("/VAADIN/build/")) {
            String filename = path.substring(path.lastIndexOf('/') + 1);
            return HASHED_BUILD_ASSET.matcher(filename).matches();
        }

        if (VERSIONED_STYLES.contains(path)) {
            String version = request.getParameter("v-c");
            return version != null && VERSION_HASH.matcher(version).matches();
        }

        if (path.startsWith("/VAADIN/static/")) {
            String version = request.getParameter("v");
            return version != null && VERSION_HASH.matcher(version).matches();
        }

        return false;
    }
}
