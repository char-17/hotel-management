package com.hotel_management.service;

import com.hotel_management.exceptions.MyResourceNotFoundException;
import com.hotel_management.model.Guest;
import com.hotel_management.repository.GuestRepository;
import com.hotel_management.repository.ReservationRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GuestService {

    private final GuestRepository guestRepository;
    /* Read before a guest is deleted: a guest with reservations stays */
    private final ReservationRepository reservationRepository;

    public GuestService(GuestRepository guestRepository, ReservationRepository reservationRepository) {
        this.guestRepository = guestRepository;
        this.reservationRepository = reservationRepository;
    }

    @Transactional
    public Guest createGuest(Guest guest) {
        /* Creating never overwrites: with the id and version of an existing guest, save() updated it */
        guest.setGuestID(null);
        guest.setVersion(null);
        return guestRepository.save(guest);
    }

    @Transactional(readOnly = true)
    public Guest getGuestById(Long guestId) {
        return guestRepository.findById(guestId)
                .orElseThrow(() -> new MyResourceNotFoundException("Guest not found with id: " + guestId));
    }

    /* Update all guest fields including the new nationality/passportNumber/notes */
    @Transactional
    public Guest updateGuest(Long guestId, Guest guestDetails) {
        Guest guest = getGuestById(guestId);
        VersionCheck.requireCurrent(guestDetails.getVersion(), guest.getVersion());
        guest.setFirstName(guestDetails.getFirstName());
        guest.setLastName(guestDetails.getLastName());
        guest.setEmail(guestDetails.getEmail());
        guest.setPhone(guestDetails.getPhone());
        guest.setAddress(guestDetails.getAddress());
        guest.setDateOfBirth(guestDetails.getDateOfBirth());
        guest.setNationality(guestDetails.getNationality());
        guest.setPassportNumber(guestDetails.getPassportNumber());
        guest.setNotes(guestDetails.getNotes());
        return guestRepository.save(guest);
    }

    @Transactional
    public void deleteGuest(Long guestId) {
        Guest guest = getGuestById(guestId);
        /* The stay history needs the guest; the database refused the delete with a 500 */
        if (reservationRepository.existsByGuestGuestID(guestId)) {
            throw new IllegalArgumentException("This guest has reservations, so the record is kept");
        }
        guestRepository.delete(guest);
    }

    /* Paginated list — replaces old List<Guest> return for scalability */
    @Transactional(readOnly = true)
    public Page<Guest> listGuests(Pageable pageable) {
        return guestRepository.findAll(pageable);
    }
}
