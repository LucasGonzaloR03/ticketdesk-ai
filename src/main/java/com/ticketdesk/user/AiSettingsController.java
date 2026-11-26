package com.ticketdesk.user;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ticketdesk.common.CurrentUser;
import com.ticketdesk.user.dto.AiSettingsRequest;
import com.ticketdesk.user.dto.AiSettingsResponse;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/me/ai-settings")
public class AiSettingsController {

    private final CurrentUser currentUser;
    private final AiSettingsService settings;

    public AiSettingsController(CurrentUser currentUser, AiSettingsService settings) {
        this.currentUser = currentUser;
        this.settings = settings;
    }

    @GetMapping
    public AiSettingsResponse get() {
        return settings.get(currentUser.get());
    }

    @PutMapping
    public AiSettingsResponse save(@Valid @RequestBody AiSettingsRequest request) {
        return settings.save(currentUser.get(), request);
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete() {
        settings.delete(currentUser.get());
    }
}
