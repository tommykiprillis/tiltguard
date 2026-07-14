package com.tiltguard.api.web;

import com.tiltguard.api.dto.InterventionDto;
import com.tiltguard.api.service.SessionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/interventions")
@Tag(name = "Interventions", description = "Derived tiered interventions for scored sessions.")
public class InterventionController {

    private final SessionService sessionService;

    public InterventionController(SessionService sessionService) {
        this.sessionService = sessionService;
    }

    @GetMapping
    @Operation(summary = "List interventions derived from all scored sessions.")
    public List<InterventionDto> list() {
        return sessionService.listInterventions();
    }
}
