package com.dyno.controller;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController

public class HomeController {

    @GetMapping("/api/v1")
    public Map<String, String> home() {
        return Map.of("application", "Dynocloud API", "status", "Running", "message",
                "DynoCloud backend is up & running");
    }
}
