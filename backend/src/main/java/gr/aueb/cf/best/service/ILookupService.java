package gr.aueb.cf.best.service;

import gr.aueb.cf.best.dto.DepartmentReadOnlyDTO;

import java.util.List;

public interface ILookupService {
    List<DepartmentReadOnlyDTO> getAllDepartments();
}
