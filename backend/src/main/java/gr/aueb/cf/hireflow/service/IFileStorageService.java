package gr.aueb.cf.hireflow.service;

import gr.aueb.cf.hireflow.core.exceptions.EntityInvalidArgumentException;
import gr.aueb.cf.hireflow.core.exceptions.EntityNotFoundException;
import gr.aueb.cf.hireflow.model.StoredFile;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

public interface IFileStorageService {
    StoredFile storeCv(MultipartFile file) throws EntityInvalidArgumentException;

    Resource load(String storagePath) throws EntityNotFoundException;

    void delete(String storagePath);
}
