package gr.aueb.cf.galaxis.service;

import gr.aueb.cf.galaxis.core.exceptions.EntityInvalidArgumentException;
import gr.aueb.cf.galaxis.core.exceptions.EntityNotFoundException;
import gr.aueb.cf.galaxis.dto.CodeListValueDTO;
import gr.aueb.cf.galaxis.model.CodeListValue;

import java.util.List;

public interface ICodeListService {
    List<CodeListValueDTO> getActiveValues(String listCode) throws EntityNotFoundException;

    CodeListValue requireActiveValue(Long id, String listCode, String field) throws EntityInvalidArgumentException;
}
