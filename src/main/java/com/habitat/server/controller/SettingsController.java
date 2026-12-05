package com.habitat.server.controller;

import com.habitat.server.dto.SettingsDto;
import com.habitat.server.service.SettingsService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/settings")
public class SettingsController {
    private final SettingsService settingsService;

    public SettingsController(SettingsService settingsService) {
        this.settingsService = settingsService;
    }

    @GetMapping
    public SettingsDto get() { return settingsService.get(); }

    @PutMapping
    public SettingsDto save(@Valid @RequestBody SettingsDto settings) { return settingsService.save(settings); }
}
