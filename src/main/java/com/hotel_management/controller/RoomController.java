package com.hotel_management.controller;

import com.hotel_management.model.Room;
import com.hotel_management.model.RoomStatus;
import com.hotel_management.service.RoomService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;

import java.time.LocalDate;
import java.util.List;

@RestController
/* Standardized: /api/rooms — was /api/auth/rooms */
@RequestMapping("/api/rooms")
/* Admins and managers can read rooms (managers pick them for bookings and cleaning tasks); only admins
   change them, as only the admin panel has a rooms screen. Managers could change prices and delete rooms */
@PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
public class RoomController {

    private final RoomService roomService;

    /* Constructor injection — replaces @Autowired field injection */
    public RoomController(RoomService roomService) {
        this.roomService = roomService;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<Room> createRoom(@Valid @RequestBody Room room) {
        /* Service.save() always returns the persisted entity — null check removed */
        return ResponseEntity.ok(roomService.createRoom(room));
    }

    @GetMapping("/{roomId}")
    public ResponseEntity<Room> getRoom(@PathVariable Long roomId) {
        /* Service throws MyResourceNotFoundException if not found — null check removed */
        return ResponseEntity.ok(roomService.getRoomById(roomId));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{roomId}")
    public ResponseEntity<Room> updateRoom(@PathVariable Long roomId, @Valid @RequestBody Room roomDetails) {
        /* Service throws MyResourceNotFoundException if not found — null check removed */
        return ResponseEntity.ok(roomService.updateRoom(roomId, roomDetails));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{roomId}")
    public ResponseEntity<Void> deleteRoom(@PathVariable Long roomId) {
        roomService.deleteRoom(roomId);
        return ResponseEntity.noContent().build();
    }

    /* Paginated room list with optional status filter — e.g. GET /api/rooms?status=AVAILABLE&page=0&size=20 */
    @GetMapping
    public ResponseEntity<Page<Room>> listRooms(
            @RequestParam(required = false) RoomStatus status,
            @PageableDefault(size = 20) Pageable pageable) {
        if (status != null) {
            return ResponseEntity.ok(roomService.listRoomsByStatus(status, pageable));
        }
        return ResponseEntity.ok(roomService.listRooms(pageable));
    }

    /* Search available rooms for a date range, optionally filtered by room type.
       e.g. GET /api/rooms/available?checkIn=2026-08-01&checkOut=2026-08-05&roomType=DOUBLE */
    @GetMapping("/available")
    public ResponseEntity<List<Room>> findAvailableRooms(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkIn,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkOut,
            @RequestParam(required = false) String roomType) {
        return ResponseEntity.ok(roomService.findAvailableRooms(checkIn, checkOut, roomType));
    }
}
