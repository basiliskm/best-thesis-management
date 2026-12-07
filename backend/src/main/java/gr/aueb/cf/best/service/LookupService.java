package gr.aueb.cf.best.service;

import gr.aueb.cf.best.dto.DepartmentReadOnlyDTO;
import gr.aueb.cf.best.mapper.Mapper;
import gr.aueb.cf.best.repository.DepartmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class LookupService implements ILookupService {

    private final DepartmentRepository departmentRepository;
    private final Mapper mapper;

    @Override
    @Transactional(readOnly = true)
    public List<DepartmentReadOnlyDTO> getAllDepartments() {
        return departmentRepository.findAllWithUniversity().stream()
                .map(mapper::mapToDepartmentReadOnlyDTO)
                .toList();
    }
}
