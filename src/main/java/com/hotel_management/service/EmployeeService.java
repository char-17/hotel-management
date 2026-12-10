package com.hotel_management.service;

import com.hotel_management.exceptions.MyResourceNotFoundException;
import com.hotel_management.model.Employee;
import com.hotel_management.repository.EmployeeRepository;
import com.hotel_management.repository.HousekeepingRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EmployeeService {

    private final EmployeeRepository employeeRepository;
    /* Read before an employee is deleted: tasks would point at nobody */
    private final HousekeepingRepository housekeepingRepository;

    public EmployeeService(EmployeeRepository employeeRepository, HousekeepingRepository housekeepingRepository) {
        this.employeeRepository = employeeRepository;
        this.housekeepingRepository = housekeepingRepository;
    }

    @Transactional
    public Employee createEmployee(Employee employee) {
        /* Creating never overwrites: with the id and version of an existing employee, save() updated it */
        employee.setEmployeeId(null);
        employee.setVersion(null);
        return employeeRepository.save(employee);
    }

    @Transactional(readOnly = true)
    public Employee getEmployeeById(Long employeeId) {
        return employeeRepository.findById(employeeId)
                .orElseThrow(() -> new MyResourceNotFoundException("Employee not found with id: " + employeeId));
    }

    @Transactional
    public Employee updateEmployee(Long employeeId, Employee employeeDetails) {
        /* Fetch existing employee or throw 404 */
        Employee employee = getEmployeeById(employeeId);
        VersionCheck.requireCurrent(employeeDetails.getVersion(), employee.getVersion());
        employee.setFirstName(employeeDetails.getFirstName());
        employee.setLastName(employeeDetails.getLastName());
        employee.setRole(employeeDetails.getRole());
        employee.setEmail(employeeDetails.getEmail());
        employee.setPhone(employeeDetails.getPhone());
        employee.setSalary(employeeDetails.getSalary());
        return employeeRepository.save(employee);
    }

    @Transactional
    public void deleteEmployee(Long employeeId) {
        Employee employee = getEmployeeById(employeeId);
        /* The database refused the delete with a 500; say what to do instead */
        if (housekeepingRepository.existsByEmployeeEmployeeId(employeeId)) {
            throw new IllegalArgumentException(
                    "This employee has housekeeping tasks; give them to someone else or delete them first");
        }
        employeeRepository.delete(employee);
    }

    /* Paginated list of all employees */
    @Transactional(readOnly = true)
    public Page<Employee> listEmployees(Pageable pageable) {
        return employeeRepository.findAll(pageable);
    }
}
