package gr.aueb.cf.galaxis.model.converter;

import gr.aueb.cf.galaxis.core.CodeListCache;
import gr.aueb.cf.galaxis.model.LoginEvent;
import gr.aueb.cf.galaxis.model.CodeLists;
import jakarta.persistence.Converter;

@Converter
public class LoginEventConverter extends CodeListEnumConverter<LoginEvent> {

    public LoginEventConverter(CodeListCache cache) {
        super(cache, CodeLists.LOGIN_EVENT);
    }
}