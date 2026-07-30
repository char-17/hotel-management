package com.hotel_management.service;

import com.hotel_management.exceptions.MyResourceNotFoundException;
import com.hotel_management.model.Housekeeping;
import com.hotel_management.model.HousekeepingStatus;
import com.hotel_management.model.Room;
import com.hotel_management.model.RoomStatus;
import com.hotel_management.repository.HousekeepingRepository;
import com.hotel_management.repository.RoomRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class HousekeepingService {

    private final HousekeepingRepository housekeepingRepository;
    private final RoomRepository roomRepository;

    public HousekeepingService(HousekeepingRepository housekeepingRepository,
                               RoomRepository roomRepository) {
        this.housekeepingRepository = housekeepingRepository;
        this.roomRepository = roomRepository;
    }

    /* Creates a housekeeping task; validates that the referenced room exists */
    @Transactional
    public Housekeeping createHousekeepingTask(Housekeeping housekeeping) {
        if (housekeeping.getRoom() != null && housekeeping.getRoom().getId() != null) {
            Room room = roomRepository.findById(housekeeping.getRoom().getId())
                    .orElseThrow(() -> new MyResourceNotFoundException("Room not found"));
            housekeeping.setRoom(room);
        }
        return housekeepingRepository.save(housekeeping);
    }

    @Transactional(readOnly = true)
    public Housekeeping getHousekeepingTaskById(Long taskId) {
        return housekeepingRepository.findById(taskId)
                .orElseThrow(() -> new MyResourceNotFoundException("Housekeeping task not found with id: " + taskId));
    }

    /* Updates a task; when status changes to COMPLETED, the linked room is set to AVAILABLE */
    @Transactional
    public Housekeeping updateHousekeepingTask(Long taskId, Housekeeping housekeepingDetails) {
        /* Fetch existing task or throw 404 */
        Housekeeping housekeeping = getHousekeepingTaskById(taskId);

        /* Enum comparison replaces string equalsIgnoreCase */
        HousekeepingStatus previousStatus = housekeeping.getStatus();
        housekeeping.setTaskDate(housekeepingDetails.getTaskDate());
        housekeeping.setTaskDescription(housekeepingDetails.getTaskDescription());
        housekeeping.setStatus(housekeepingDetails.getStatus());
        housekeeping.setRoom(housekeepingDetails.getRoom());
        housekeeping.setEmployee(housekeepingDetails.getEmployee());

        Housekeeping saved = housekeepingRepository.save(housekeeping);

        /* Transition room to AVAILABLE when housekeeping task is completed */
        if (housekeepingDetails.getStatus() == HousekeepingStatus.COMPLETED
                && previousStatus != HousekeepingStatus.COMPLETED
                && housekeeping.getRoom() != null) {
            Room room = housekeeping.getRoom();
            if (room.getRoomStatus() == RoomStatus.DIRTY) {
                room.setRoomStatus(RoomStatus.AVAILABLE);
                roomRepository.save(room);
            }
        }

        return saved;
    }

    @Transactional
    public void deleteHousekeepingTask(Long taskId) {
        if (!housekeepingRepository.existsById(taskId)) {
            throw new MyResourceNotFoundException("Housekeeping task not found with id: " + taskId);
        }
        housekeepingRepository.deleteById(taskId);
    }

    /* Paginated list of all housekeeping tasks */
    @Transactional(readOnly = true)
    public Page<Housekeeping> listHousekeepingTasks(Pageable pageable) {
        return housekeepingRepository.findAll(pageable);
    }

    /* Find all tasks for a specific room */
    @Transactional(readOnly = true)
    public List<Housekeeping> getTasksByRoom(Long roomId) {
        return housekeepingRepository.findByRoomId(roomId);
    }

    /* Find incomplete tasks for a specific room — enum-based query */
    @Transactional(readOnly = true)
    public List<Housekeeping> getPendingTasksByRoom(Long roomId) {
        return housekeepingRepository.findByRoomIdAndStatus(roomId, HousekeepingStatus.PENDING);
    }
}
