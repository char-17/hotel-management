package com.hotel_management.repository;

import com.hotel_management.model.Housekeeping;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HousekeepingRepository extends JpaRepository<Housekeeping, Long> {

    /* Find all tasks for a specific room — used to check pending/in-progress work */
    List<Housekeeping> findByRoomId(Long roomId);

    /* Find tasks by room and status — e.g. find incomplete tasks for a room */
    List<Housekeeping> findByRoomIdAndStatus(Long roomId, String status);
}
