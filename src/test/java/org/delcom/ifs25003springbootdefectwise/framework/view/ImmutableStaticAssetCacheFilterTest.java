package org.delcom.ifs25003springbootdefectwise.framework.view;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;

class ImmutableStaticAssetCacheFilterTest {

    @Test
    void cachesHashedVaadinBundlesAndVersionedStylesheets() throws Exception {
        ImmutableStaticAssetCacheFilter filter = new ImmutableStaticAssetCacheFilter();

        MockHttpServletResponse bundleResponse = filterRequest(
                filter, "/VAADIN/build/generated-flow-imports-B-aQruVm.js", null);
        MockHttpServletResponse stylesheetResponse = filterRequest(
                filter, "/lumo/lumo.css", "v-c=80042ca7");

        assertThat(bundleResponse.getHeader("Cache-Control"))
                .isEqualTo("public, max-age=31536000, immutable");
        assertThat(stylesheetResponse.getHeader("Cache-Control"))
                .isEqualTo("public, max-age=31536000, immutable");
    }

    @Test
    void doesNotCacheHtmlOrUnversionedAssets() throws Exception {
        ImmutableStaticAssetCacheFilter filter = new ImmutableStaticAssetCacheFilter();

        MockHttpServletResponse htmlResponse = filterRequest(filter, "/", null);
        MockHttpServletResponse unversionedResponse = filterRequest(
                filter, "/VAADIN/build/generated-flow-imports.js", null);
        MockHttpServletResponse unversionedStylesheetResponse = filterRequest(
                filter, "/styles/defectwise.css", null);

        assertThat(htmlResponse.getHeader("Cache-Control")).isNull();
        assertThat(unversionedResponse.getHeader("Cache-Control")).isNull();
        assertThat(unversionedStylesheetResponse.getHeader("Cache-Control")).isNull();
    }

    private MockHttpServletResponse filterRequest(
            ImmutableStaticAssetCacheFilter filter,
            String path,
            String query
    ) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI(path);
        request.setServletPath(path);
        if (query != null) {
            request.setQueryString(query);
            for (String pair : query.split("&")) {
                String[] parts = pair.split("=", 2);
                request.setParameter(parts[0], parts[1]);
            }
        }

        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, new MockFilterChain());
        return response;
    }
}
