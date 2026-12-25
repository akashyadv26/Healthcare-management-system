package com.openhcms.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Forwards React Router browser routes to the bundled SPA index.html when openhcms.spa.enabled=true.
 */
@Controller
@ConditionalOnProperty(name = "openhcms.spa.enabled", havingValue = "true")
public class SpaForwardController {

    @GetMapping(value = {"/", "/login", "/setup", "/unauthorized", "/app", "/app/**", "/org/**"})
    public String forwardToSpa() {
        return "forward:/index.html";
    }
}
