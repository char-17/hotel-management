package com.hotel_management.service;

import com.hotel_management.exceptions.MyResourceNotFoundException;
import com.hotel_management.model.Guest;
import com.hotel_management.repository.GuestRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GuestService {

    private final GuestRepository guestRepository;

    public GuestService(GuestRepository guestRepository) {
        this.guestRepository = guestRepository;
    }

    @Transactional
    public Guest createGuest(Guest guest) {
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
        if (!guestRepository.existsById(guestId)) {
            throw new MyResourceNotFoundException("Guest not found with id: " + guestId);
        }
        guestRepository.deleteById(guestId);
    }

    /* Paginated list — replaces old List<Guest> return for scalability */
    @Transactional(readOnly = true)
    public Page<Guest> listGuests(Pageable pageable) {
        return guestRepository.findAll(pageable);
    }
}
