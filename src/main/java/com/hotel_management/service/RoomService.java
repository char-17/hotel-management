package com.hotel_management.service;

import com.hotel_management.exceptions.MyResourceNotFoundException;
import com.hotel_management.model.Room;
import com.hotel_management.repository.RoomRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class RoomService {

    private final RoomRepository roomRepository;

    public RoomService(RoomRepository roomRepository) {
        this.roomRepository = roomRepository;
    }

    @Transactional
    public Room createRoom(Room room) {
        return roomRepository.save(room);
    }

    @Transactional(readOnly = true)
    public Room getRoomById(Long roomId) {
        return roomRepository.findById(roomId)
                .orElseThrow(() -> new MyResourceNotFoundException("Room not found with id: " + roomId));
    }

    @Transactional
    public Room updateRoom(Long roomId, Room roomDetails) {
        /* Fetch existing room or throw 404 */
        Room room = getRoomById(roomId);
        room.setRoomNumber(roomDetails.getRoomNumber());
        room.setRoomType(roomDetails.getRoomType());
        room.setCapacity(roomDetails.getCapacity());
        room.setRoomPrice(roomDetails.getRoomPrice());
        room.setRoomStatus(roomDetails.getRoomStatus());
        return roomRepository.save(room);
    }

    @Transactional
    public void deleteRoom(Long roomId) {
        /* Verify the room exists before deleting */
        if (!roomRepository.existsById(roomId)) {
            throw new MyResourceNotFoundException("Room not found with id: " + roomId);
        }
        roomRepository.deleteById(roomId);
    }

    @Transactional(readOnly = true)
    public List<Room> listRooms() {
        return roomRepository.findAll();
    }
}
