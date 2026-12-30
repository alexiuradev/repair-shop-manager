package com.repairshop.notification.api;

import com.repairshop.notification.domain.NotificationStatus;
import com.repairshop.notification.service.NotificationAdminService;
import jakarta.validation.constraints.Positive;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationAdminService notificationAdminService;

    public NotificationController(NotificationAdminService notificationAdminService) {
        this.notificationAdminService = notificationAdminService;
    }

    @GetMapping
    public Page<NotificationResponse> list(
            @RequestParam(required = false) NotificationStatus status,
            Pageable pageable) {
        return notificationAdminService.list(status, pageable);
    }

    @PatchMapping("/{id}/retry")
    public NotificationResponse retry(@PathVariable @Positive Long id) {
        return notificationAdminService.retry(id);
    }
}
