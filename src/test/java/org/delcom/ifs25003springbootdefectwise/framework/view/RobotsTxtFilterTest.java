package org.delcom.ifs25003springbootdefectwise.framework.view;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;

class RobotsTxtFilterTest {

    @Test
    void servesRobotsTextForContextPathRequest() throws Exception {
        RobotsTxtFilter filter = new RobotsTxtFilter();
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setContextPath("/defectwise");
        request.setRequestURI("/defectwise/robots.txt");
        request.setServletPath("/robots.txt");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(response.getContentType()).isEqualTo("text/plain;charset=UTF-8");
        assertThat(response.getContentAsString()).isEqualTo("User-agent: *\nAllow: /\n");
        assertThat(response.getHeader("Cache-Control")).isEqualTo("public, max-age=3600");
        assertThat(chain.getRequest()).isNull();
    }
}
