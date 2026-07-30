package com.hotel_management.controller;

import com.hotel_management.model.Housekeeping;
import com.hotel_management.service.HousekeepingService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.List;

@RestController
/* Standardized: /api/housekeeping — was /housekeeping */
@RequestMapping("/api/housekeeping")
/* Admins, managers, and staff can handle housekeeping tasks */
@PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'STAFF')")
public class HousekeepingController {

    private final HousekeepingService housekeepingService;

    /* Constructor injection — replaces @Autowired field injection */
    public HousekeepingController(HousekeepingService housekeepingService) {
        this.housekeepingService = housekeepingService;
    }

    @PostMapping
    public ResponseEntity<Housekeeping> createHousekeepingTask(@Valid @RequestBody Housekeeping housekeeping) {
        return ResponseEntity.ok(housekeepingService.createHousekeepingTask(housekeeping));
    }

    @GetMapping("/{taskId}")
    public ResponseEntity<Housekeeping> getHousekeepingTask(@PathVariable Long taskId) {
        /* Service throws MyResourceNotFoundException if not found — null check removed */
        return ResponseEntity.ok(housekeepingService.getHousekeepingTaskById(taskId));
    }

    @PutMapping("/{taskId}")
    public ResponseEntity<Housekeeping> updateHousekeepingTask(@PathVariable Long taskId, @Valid @RequestBody Housekeeping taskDetails) {
        /* Service throws MyResourceNotFoundException if not found — null check removed */
        return ResponseEntity.ok(housekeepingService.updateHousekeepingTask(taskId, taskDetails));
    }

    @DeleteMapping("/{taskId}")
    public ResponseEntity<Void> deleteHousekeepingTask(@PathVariable Long taskId) {
        housekeepingService.deleteHousekeepingTask(taskId);
        return ResponseEntity.noContent().build();
    }

    /* Paginated housekeeping list — e.g. GET /api/housekeeping?page=0&size=20 */
    @GetMapping
    public ResponseEntity<Page<Housekeeping>> listHousekeepingTasks(@PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(housekeepingService.listHousekeepingTasks(pageable));
    }

    /* Get all housekeeping tasks for a specific room */
    @GetMapping("/room/{roomId}")
    public ResponseEntity<List<Housekeeping>> getTasksByRoom(@PathVariable Long roomId) {
        return ResponseEntity.ok(housekeepingService.getTasksByRoom(roomId));
    }

    /* Get pending tasks for a specific room */
    @GetMapping("/room/{roomId}/pending")
    public ResponseEntity<List<Housekeeping>> getPendingTasksByRoom(@PathVariable Long roomId) {
        return ResponseEntity.ok(housekeepingService.getPendingTasksByRoom(roomId));
    }
}
