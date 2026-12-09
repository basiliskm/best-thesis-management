package gr.aueb.cf.galaxis.model.converter;

import gr.aueb.cf.galaxis.core.CodeListCache;
import gr.aueb.cf.galaxis.model.CodeLists.EnumBinding;
import jakarta.persistence.AttributeConverter;

public abstract class CodeListEnumConverter<E extends Enum<E>> implements AttributeConverter<E, Long> {
    private final CodeListCache cache;
    private final EnumBinding<E> binding;

    protected CodeListEnumConverter(CodeListCache cache, EnumBinding<E> binding) {
        this.cache = cache;
        this.binding = binding;
    }

    @Override
    public Long convertToDatabaseColumn(E value) {
        return cache.idOf(binding, value);
    }

    @Override
    public E convertToEntityAttribute(Long id) {
        return cache.valueOf(binding, id);
    }
}
