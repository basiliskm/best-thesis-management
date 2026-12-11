package gr.aueb.cf.galaxis.service;

import gr.aueb.cf.galaxis.core.exceptions.EntityAlreadyExistsException;
import gr.aueb.cf.galaxis.core.exceptions.EntityInvalidArgumentException;
import gr.aueb.cf.galaxis.core.exceptions.EntityInvalidStateException;
import gr.aueb.cf.galaxis.core.exceptions.EntityNotFoundException;
import gr.aueb.cf.galaxis.dto.CodeListOrderDTO;
import gr.aueb.cf.galaxis.dto.CodeListReadOnlyDTO;
import gr.aueb.cf.galaxis.dto.CodeListValueAdminDTO;
import gr.aueb.cf.galaxis.dto.CodeListValueDTO;
import gr.aueb.cf.galaxis.dto.CodeListValueInsertDTO;
import gr.aueb.cf.galaxis.model.CodeListValue;

import java.util.List;

public interface ICodeListService {
    List<CodeListValueDTO> getActiveValues(String listCode) throws EntityNotFoundException;

    CodeListValue requireActiveValue(Long id, String listCode, String field) throws EntityInvalidArgumentException;

    // ο admin

    List<CodeListReadOnlyDTO> getLists();

    List<CodeListValueAdminDTO> getAllValues(String listCode) throws EntityNotFoundException;

    CodeListValueAdminDTO addValue(String listCode, CodeListValueInsertDTO dto)
            throws EntityNotFoundException, EntityInvalidStateException, EntityAlreadyExistsException,
            EntityInvalidArgumentException;

    CodeListValueAdminDTO renameValue(String listCode, Long valueId, CodeListValueInsertDTO dto)
            throws EntityNotFoundException, EntityInvalidStateException, EntityAlreadyExistsException,
            EntityInvalidArgumentException;

    List<CodeListValueAdminDTO> reorder(String listCode, CodeListOrderDTO dto)
            throws EntityNotFoundException, EntityInvalidStateException, EntityInvalidArgumentException;

    CodeListValueAdminDTO deactivateValue(String listCode, Long valueId)
            throws EntityNotFoundException, EntityInvalidStateException;

    CodeListValueAdminDTO activateValue(String listCode, Long valueId)
            throws EntityNotFoundException, EntityInvalidStateException;

    void deleteValue(String listCode, Long valueId) throws EntityNotFoundException, EntityInvalidStateException;

    String newUcode(String listCode, String name);
}
