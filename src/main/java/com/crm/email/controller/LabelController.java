package com.crm.email.controller;

import com.crm.email.dto.CreateLabelRequest;
import com.crm.email.model.Label;
import com.crm.email.service.LabelService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/labels")
public class LabelController {

    private final LabelService labelService;

    public LabelController(LabelService labelService) {
        this.labelService = labelService;
    }

    @PostMapping
    public ResponseEntity<Label> createLabel(
            @Valid @RequestBody CreateLabelRequest request
    ) {
        Label label = labelService.createLabel(
                request.getName(),
                request.getColor()
        );

        return ResponseEntity.ok(label);
    }

    @GetMapping
    public ResponseEntity<List<Label>> getAllLabels() {
        return ResponseEntity.ok(labelService.getAllLabels());
    }
}