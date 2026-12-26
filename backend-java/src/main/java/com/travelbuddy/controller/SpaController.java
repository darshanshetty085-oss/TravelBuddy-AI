package com.travelbuddy.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Serves the React single-page application for frontend routes so http://localhost:8080/
 * works directly without a 404 Whitelabel Error Page.
 */
@Controller
public class SpaController {

    @GetMapping({"/", "/chat", "/navigator", "/explore", "/login", "/community", "/payment",
            "/bookings", "/itinerary", "/about", "/privacy", "/terms", "/contact"})
    public String forwardToSpa() {
        return "forward:/index.html";
    }
}
