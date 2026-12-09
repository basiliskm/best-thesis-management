package gr.aueb.cf.galaxis.model.converter;

import gr.aueb.cf.galaxis.core.CodeListCache;
import gr.aueb.cf.galaxis.model.AccountStatus;
import gr.aueb.cf.galaxis.model.CodeLists;
import jakarta.persistence.Converter;

@Converter
public class AccountStatusConverter extends CodeListEnumConverter<AccountStatus> {

    public AccountStatusConverter(CodeListCache cache) {
        super(cache, CodeLists.ACCOUNT_STATUS);
    }
}