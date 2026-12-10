package com.hotel_management.repository;

import com.hotel_management.model.Housekeeping;
import com.hotel_management.model.HousekeepingStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HousekeepingRepository extends JpaRepository<Housekeeping, Long> {

    /* Find all tasks for a specific room — used to check pending/in-progress work */
    List<Housekeeping> findByRoomId(Long roomId);

    /* Find tasks by room and status — enum-based, no case sensitivity needed */
    List<Housekeeping> findByRoomIdAndStatus(Long roomId, HousekeepingStatus status);

    /* A room or employee with tasks is kept until the tasks are gone */
    boolean existsByRoomId(Long roomId);

    boolean existsByEmployeeEmployeeId(Long employeeId);
}
