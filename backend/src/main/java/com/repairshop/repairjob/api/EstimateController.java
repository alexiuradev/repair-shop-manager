package com.repairshop.repairjob.api;

import com.repairshop.repairjob.service.EstimateService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/repair-jobs/{jobId}/estimates")
@Tag(name = "Estimates", description = "Versioned repair estimates and approval decisions")
public class EstimateController {

    private final EstimateService estimateService;

    public EstimateController(EstimateService estimateService) {
        this.estimateService = estimateService;
    }

    @PostMapping
    @Operation(summary = "Create the next estimate version")
    public ResponseEntity<EstimateResponse> create(
            @PathVariable Long jobId,
            @Valid @RequestBody EstimateCreateRequest request) {
        EstimateResponse estimate = estimateService.create(jobId, request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{estimateId}")
                .buildAndExpand(estimate.id())
                .toUri();
        return ResponseEntity.created(location).body(estimate);
    }

    @GetMapping
    @Operation(summary = "List estimate history for a repair job")
    public List<EstimateResponse> list(@PathVariable Long jobId) {
        return estimateService.list(jobId);
    }

    @GetMapping("/{estimateId}")
    @Operation(summary = "Get an estimate version")
    public EstimateResponse get(@PathVariable Long jobId, @PathVariable Long estimateId) {
        return estimateService.get(jobId, estimateId);
    }

    @PostMapping("/{estimateId}/send")
    @Operation(summary = "Send the current draft estimate for customer approval")
    public EstimateResponse send(@PathVariable Long jobId, @PathVariable Long estimateId) {
        return estimateService.send(jobId, estimateId);
    }

    @PostMapping("/{estimateId}/decision")
    @Operation(summary = "Record a customer approval or decline")
    public EstimateResponse decide(
            @PathVariable Long jobId,
            @PathVariable Long estimateId,
            @Valid @RequestBody EstimateDecisionRequest request) {
        return estimateService.decide(jobId, estimateId, request);
    }
}
