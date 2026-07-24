package com.hotel_management.service;

import com.hotel_management.exceptions.MyResourceNotFoundException;
import com.hotel_management.model.Guest;
import com.hotel_management.repository.GuestRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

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

    @Transactional
    public Guest updateGuest(Long guestId, Guest guestDetails) {
        /* Fetch existing guest or throw 404 */
        Guest guest = getGuestById(guestId);
        guest.setFirstName(guestDetails.getFirstName());
        guest.setLastName(guestDetails.getLastName());
        guest.setEmail(guestDetails.getEmail());
        guest.setPhone(guestDetails.getPhone());
        guest.setAddress(guestDetails.getAddress());
        guest.setDateOfBirth(guestDetails.getDateOfBirth());
        return guestRepository.save(guest);
    }

    @Transactional
    public void deleteGuest(Long guestId) {
        if (!guestRepository.existsById(guestId)) {
            throw new MyResourceNotFoundException("Guest not found with id: " + guestId);
        }
        guestRepository.deleteById(guestId);
    }

    @Transactional(readOnly = true)
    public List<Guest> listGuests() {
        return guestRepository.findAll();
    }
}
