package com.tiltguard.api.web;

import com.tiltguard.api.dto.SessionRequest;
import com.tiltguard.api.dto.SessionResponse;
import com.tiltguard.api.service.SessionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/sessions")
@Tag(name = "Sessions", description = "Ingest, list and score betting sessions.")
public class SessionController {

    private final SessionService sessionService;

    public SessionController(SessionService sessionService) {
        this.sessionService = sessionService;
    }

    @PostMapping
    @Operation(summary = "Ingest a betting session (unscored).")
    public ResponseEntity<SessionResponse> create(@Valid @RequestBody SessionRequest request) {
        SessionResponse response = sessionService.createSession(request);
        return ResponseEntity.created(URI.create("/api/sessions/" + response.id())).body(response);
    }

    @GetMapping
    @Operation(summary = "List all sessions with their scores and bands.")
    public List<SessionResponse> list() {
        return sessionService.listSessions();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a single session.")
    public SessionResponse get(@PathVariable Long id) {
        return sessionService.getSession(id);
    }

    @PostMapping("/{id}/score")
    @Operation(summary = "Score a session via the ML service and store the result.")
    public SessionResponse score(@PathVariable Long id) {
        return sessionService.scoreSession(id);
    }
}
