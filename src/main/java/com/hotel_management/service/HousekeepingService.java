package com.hotel_management.service;

import com.hotel_management.exceptions.MyResourceNotFoundException;
import com.hotel_management.model.Housekeeping;
import com.hotel_management.repository.HousekeepingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class HousekeepingService {

    private final HousekeepingRepository housekeepingRepository;

    public HousekeepingService(HousekeepingRepository housekeepingRepository) {
        this.housekeepingRepository = housekeepingRepository;
    }

    @Transactional
    public Housekeeping createHousekeepingTask(Housekeeping housekeeping) {
        return housekeepingRepository.save(housekeeping);
    }

    @Transactional(readOnly = true)
    public Housekeeping getHousekeepingTaskById(Long taskId) {
        return housekeepingRepository.findById(taskId)
                .orElseThrow(() -> new MyResourceNotFoundException("Housekeeping task not found with id: " + taskId));
    }

    @Transactional
    public Housekeeping updateHousekeepingTask(Long taskId, Housekeeping housekeepingDetails) {
        /* Fetch existing task or throw 404 */
        Housekeeping housekeeping = getHousekeepingTaskById(taskId);
        housekeeping.setTaskDate(housekeepingDetails.getTaskDate());
        housekeeping.setTaskDescription(housekeepingDetails.getTaskDescription());
        housekeeping.setStatus(housekeepingDetails.getStatus());
        housekeeping.setRoom(housekeepingDetails.getRoom());
        housekeeping.setEmployee(housekeepingDetails.getEmployee());
        return housekeepingRepository.save(housekeeping);
    }

    @Transactional
    public void deleteHousekeepingTask(Long taskId) {
        if (!housekeepingRepository.existsById(taskId)) {
            throw new MyResourceNotFoundException("Housekeeping task not found with id: " + taskId);
        }
        housekeepingRepository.deleteById(taskId);
    }

    @Transactional(readOnly = true)
    public List<Housekeeping> listHousekeepingTasks() {
        return housekeepingRepository.findAll();
    }
}
