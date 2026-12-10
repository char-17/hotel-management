package com.hotel_management.service;

import com.hotel_management.exceptions.MyResourceNotFoundException;
import com.hotel_management.model.Employee;
import com.hotel_management.model.Housekeeping;
import com.hotel_management.model.HousekeepingStatus;
import com.hotel_management.model.Room;
import com.hotel_management.model.RoomStatus;
import com.hotel_management.repository.EmployeeRepository;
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
    /* The employee is loaded by id: one given only by id was answered with 500 */
    private final EmployeeRepository employeeRepository;

    public HousekeepingService(HousekeepingRepository housekeepingRepository,
                               RoomRepository roomRepository,
                               EmployeeRepository employeeRepository) {
        this.housekeepingRepository = housekeepingRepository;
        this.roomRepository = roomRepository;
        this.employeeRepository = employeeRepository;
    }

    /* Creates a housekeeping task; validates that the referenced room and employee exist */
    @Transactional
    public Housekeeping createHousekeepingTask(Housekeeping housekeeping) {
        /* Creating never overwrites: with the id and version of an existing task, save() updated it */
        housekeeping.setHousekeepingId(null);
        housekeeping.setVersion(null);
        housekeeping.setRoom(findRoom(housekeeping.getRoom()));
        housekeeping.setEmployee(findEmployee(housekeeping.getEmployee()));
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
        VersionCheck.requireCurrent(housekeepingDetails.getVersion(), housekeeping.getVersion());

        /* Enum comparison replaces string equalsIgnoreCase */
        HousekeepingStatus previousStatus = housekeeping.getStatus();
        housekeeping.setTaskDate(housekeepingDetails.getTaskDate());
        housekeeping.setTaskDescription(housekeepingDetails.getTaskDescription());
        housekeeping.setStatus(housekeepingDetails.getStatus());
        /* Stored records, not the request's copies: saving the copied room below would have written the
           request's version of the room back over the real one */
        housekeeping.setRoom(findRoom(housekeepingDetails.getRoom()));
        housekeeping.setEmployee(findEmployee(housekeepingDetails.getEmployee()));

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

    /* Optional links: a task may name its room and the employee doing it */
    private Room findRoom(Room requested) {
        if (requested == null || requested.getId() == null) {
            return null;
        }
        return roomRepository.findById(requested.getId())
                .orElseThrow(() -> new MyResourceNotFoundException("Room not found with id: " + requested.getId()));
    }

    private Employee findEmployee(Employee requested) {
        if (requested == null || requested.getEmployeeId() == null) {
            return null;
        }
        return employeeRepository.findById(requested.getEmployeeId())
                .orElseThrow(() -> new MyResourceNotFoundException(
                        "Employee not found with id: " + requested.getEmployeeId()));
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
