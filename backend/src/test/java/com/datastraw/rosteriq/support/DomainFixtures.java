package com.datastraw.rosteriq.support;

import java.time.LocalDate;
import java.util.UUID;

import com.datastraw.rosteriq.entity.Brand;
import com.datastraw.rosteriq.entity.Employee;
import com.datastraw.rosteriq.entity.OperationalProcess;
import com.datastraw.rosteriq.entity.Pod;
import com.datastraw.rosteriq.entity.enums.BrandStatus;
import com.datastraw.rosteriq.entity.enums.EmployeeStatus;
import com.datastraw.rosteriq.entity.enums.ProcessStatus;

public final class DomainFixtures {

    private DomainFixtures() {
    }

    public static Pod pod(String name) {
        Pod pod = new Pod();
        pod.setId(UUID.randomUUID());
        pod.setName(name);
        pod.setDescription("Operational pod");
        return pod;
    }

    public static Employee employee(String code, String firstName, String email, Pod pod) {
        Employee employee = new Employee();
        employee.setId(UUID.randomUUID());
        employee.setEmployeeCode(code);
        employee.setFirstName(firstName);
        employee.setLastName("Test");
        employee.setEmail(email);
        employee.setStatus(EmployeeStatus.ACTIVE);
        employee.setPod(pod);
        employee.setJoiningDate(LocalDate.of(2023, 1, 1));
        return employee;
    }

    public static Brand brand(String name) {
        Brand brand = new Brand();
        brand.setId(UUID.randomUUID());
        brand.setName(name);
        brand.setStatus(BrandStatus.ACTIVE);
        return brand;
    }

    public static OperationalProcess process(String name, String code) {
        OperationalProcess process = new OperationalProcess();
        process.setId(UUID.randomUUID());
        process.setName(name);
        process.setCode(code);
        process.setStatus(ProcessStatus.ACTIVE);
        return process;
    }
}
