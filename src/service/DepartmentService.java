package service;

import model.Department;
import repository.DepartmentRepository;

import java.util.List;

public class DepartmentService {

    private final DepartmentRepository departmentRepository;

    public DepartmentService() {
        this.departmentRepository = new DepartmentRepository();
    }

    public List<Department> getAllDepartments() {
        return departmentRepository.findAll();
    }

    public void addDepartment(Department department) {
        if (department.getName() == null || department.getName().isEmpty()) {
            throw new IllegalArgumentException("Department name is required");
        }
        departmentRepository.save(department);
    }
}
