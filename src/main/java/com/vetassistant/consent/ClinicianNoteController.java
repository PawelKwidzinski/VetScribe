package com.vetassistant.consent;

import com.vetassistant.session.rooms.ClinicianNoteRequest;
import com.vetassistant.session.rooms.Session;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Clinician-only post-visit session endpoint. */
@RestController
public class ClinicianNoteController {
    private final ClinicianNoteService clinicianNoteService;

    public ClinicianNoteController(ClinicianNoteService clinicianNoteService) {
        this.clinicianNoteService = clinicianNoteService;
    }

    @PostMapping("/api/sessions/clinician-note")
    @ResponseStatus(HttpStatus.CREATED)
    public Session create(@RequestBody ClinicianNoteRequest request) {
        return clinicianNoteService.create(request);
    }
}
