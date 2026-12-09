package gr.aueb.cf.galaxis.model.converter;

import gr.aueb.cf.galaxis.core.CodeListCache;
import gr.aueb.cf.galaxis.model.Role;
import gr.aueb.cf.galaxis.model.CodeLists;
import jakarta.persistence.Converter;

@Converter
public class RoleConverter extends CodeListEnumConverter<Role> {

    public RoleConverter(CodeListCache cache) {
        super(cache, CodeLists.ROLE);
    }
}