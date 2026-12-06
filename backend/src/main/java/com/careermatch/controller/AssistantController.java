package com.careermatch.controller;

import com.careermatch.dto.AssistantRequest;
import com.careermatch.security.CurrentUser;
import com.careermatch.service.StudentSpaceService;

import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** Assistant d'orientation professionnelle : POST /api/assistant {message} */
@RestController
@RequestMapping("/api/assistant")
public class AssistantController {

    private final StudentSpaceService service;

    public AssistantController(StudentSpaceService service) {
        this.service = service;
    }

    @PostMapping
    public Map<String, Object> ask(@Valid @RequestBody AssistantRequest body, HttpSession session) {
        return service.assistant(CurrentUser.get(session).studentId(), body.message().trim());
    }
}
