package com.repairshop.repairjob.api;

import com.repairshop.common.api.PageResponse;
import com.repairshop.repairjob.domain.RepairJobStatus;
import com.repairshop.repairjob.service.RepairJobService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/api/repair-jobs")
@Tag(name = "Repair jobs", description = "Repair intake, notes, and job status workflow")
public class RepairJobController {

    private final RepairJobService repairJobService;

    public RepairJobController(RepairJobService repairJobService) {
        this.repairJobService = repairJobService;
    }

    @PostMapping
    @Operation(summary = "Open a repair job")
    public ResponseEntity<RepairJobResponse> create(@Valid @RequestBody RepairJobCreateRequest request) {
        RepairJobResponse job = repairJobService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(job.id())
                .toUri();
        return ResponseEntity.created(location).body(job);
    }

    @GetMapping
    @Operation(summary = "List and filter repair jobs")
    public PageResponse<RepairJobResponse> search(
            @RequestParam(required = false) RepairJobStatus status,
            @RequestParam(required = false) Long customerId,
            @RequestParam(required = false) Long vehicleId,
            @RequestParam(required = false) String search,
            @PageableDefault(sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return PageResponse.from(repairJobService.search(status, customerId, vehicleId, search, pageable));
    }

    @GetMapping("/{jobId}")
    @Operation(summary = "Get a repair job")
    public RepairJobResponse get(@PathVariable Long jobId) {
        return repairJobService.get(jobId);
    }

    @PutMapping("/{jobId}/notes")
    @Operation(summary = "Update reported symptoms and diagnostics")
    public RepairJobResponse updateNotes(
            @PathVariable Long jobId,
            @Valid @RequestBody RepairJobNotesRequest request) {
        return repairJobService.updateNotes(jobId, request);
    }

    @PatchMapping("/{jobId}/status")
    @Operation(summary = "Move a repair job to its next allowed status")
    public RepairJobResponse changeStatus(
            @PathVariable Long jobId,
            @Valid @RequestBody RepairJobStatusRequest request) {
        return repairJobService.changeStatus(jobId, request.status());
    }
}
