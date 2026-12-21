package com.mindease.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Sends browser routes (e.g. /dashboard) to the React app. */
@Controller
public class SpaController {
    @GetMapping({"/", "/login", "/join", "/for-organizations", "/for-therapists", "/dashboard", "/check-in",
            "/therapists", "/sessions", "/records", "/privacy-center", "/therapist", "/org", "/admin", "/terms", "/privacy"})
    public String index() {
        return "forward:/index.html";
    }
}
