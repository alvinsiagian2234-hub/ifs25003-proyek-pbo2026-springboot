package org.delcom.ifs25003springbootdefectwise.framework.view;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Menyajikan robots.txt sebagai text/plain agar tidak ditangkap router Vaadin
 * (yang mengembalikan halaman HTML dan membuat audit SEO "robots.txt is not valid" gagal).
 */
@RestController
public class RobotsController {

    @GetMapping(value = "/robots.txt", produces = MediaType.TEXT_PLAIN_VALUE)
    public String robots() {
        return "User-agent: *\nAllow: /\n";
    }
}