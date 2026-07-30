package com.hotel_management.controller;

import com.hotel_management.model.Guest;
import com.hotel_management.service.GuestService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;

/* Manages Guest entity (hotel visitors) — no longer touches User/UserRepository */
@RestController
@RequestMapping("/api/guests")
@PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
public class GuestController {

    private final GuestService guestService;

    /* Inject GuestService instead of UserRepository — fixes the entity mismatch */
    public GuestController(GuestService guestService) {
        this.guestService = guestService;
    }

    /* Paginated guests list — e.g. GET /api/guests?page=0&size=20 */
    @GetMapping
    public ResponseEntity<Page<Guest>> getAllGuests(@PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(guestService.listGuests(pageable));
    }

    /* Single guest by ID — was missing from the original controller */
    @GetMapping("/{id}")
    public ResponseEntity<Guest> getGuestById(@PathVariable Long id) {
        return ResponseEntity.ok(guestService.getGuestById(id));
    }

    @PostMapping
    public Guest createGuest(@Valid @RequestBody Guest guest) {
        return guestService.createGuest(guest);
    }

    @PutMapping("/{id}")
    public Guest updateGuest(@PathVariable Long id, @Valid @RequestBody Guest guestDetails) {
        return guestService.updateGuest(id, guestDetails);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteGuest(@PathVariable Long id) {
        guestService.deleteGuest(id);
        return ResponseEntity.noContent().build();
    }
}
