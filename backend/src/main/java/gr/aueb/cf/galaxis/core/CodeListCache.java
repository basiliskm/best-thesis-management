package gr.aueb.cf.galaxis.core;

import gr.aueb.cf.galaxis.model.CodeLists;
import gr.aueb.cf.galaxis.model.CodeLists.EnumBinding;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
public class CodeListCache {
    private record Entry(String listCode, String ucode) {
    }

    private final DataSource dataSource;

    private volatile Map<Long, Entry> byId;
    private volatile Map<String, Long> idByKey;

    public CodeListCache(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public <E extends Enum<E>> Long idOf(EnumBinding<E> binding, E value) {
        if (value == null) {
            return null;
        }
        Long id = ids().get(key(binding.listCode(), binding.ucodeOf(value)));
        if (id == null) {
            throw new IllegalStateException("No value " + binding.ucodeOf(value) + " in list " + binding.listCode());
        }
        return id;
    }

    public <E extends Enum<E>> E valueOf(EnumBinding<E> binding, Long id) {
        if (id == null) {
            return null;
        }
        Entry entry = entries().get(id);
        if (entry == null || !entry.listCode().equals(binding.listCode())) {
            throw new IllegalStateException("Value id " + id + " is not in list " + binding.listCode());
        }
        return Enum.valueOf(binding.type(), entry.ucode().substring(binding.prefix().length()));
    }

    @EventListener(ApplicationReadyEvent.class)
    public void verify() {
        List<String> missing = new ArrayList<>();
        for (EnumBinding<?> binding : CodeLists.ENUMS) {
            for (Enum<?> constant : binding.type().getEnumConstants()) {
                String ucode = binding.prefix() + constant.name();
                if (!ids().containsKey(key(binding.listCode(), ucode))) {
                    missing.add(binding.listCode() + "." + ucode);
                }
            }
        }
        if (!missing.isEmpty()) {
            throw new IllegalStateException("Code list values missing for enum constants: " + missing);
        }
        log.info("Code lists verified: {} enums", CodeLists.ENUMS.size());
    }

    private Map<Long, Entry> entries() {
        if (byId == null) {
            load();
        }
        return byId;
    }

    private Map<String, Long> ids() {
        if (idByKey == null) {
            load();
        }
        return idByKey;
    }

    private synchronized void load() {
        if (byId != null) {
            return;
        }
        Map<Long, Entry> entries = new HashMap<>();
        Map<String, Long> ids = new HashMap<>();
        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery("SELECT id, cl_code, ucode FROM code_list_values")) {
            while (rows.next()) {
                long id = rows.getLong("id");
                Entry entry = new Entry(rows.getString("cl_code"), rows.getString("ucode"));
                entries.put(id, entry);
                ids.put(key(entry.listCode(), entry.ucode()), id);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Cannot read code_list_values", e);
        }
        idByKey = Map.copyOf(ids);
        byId = Map.copyOf(entries);
    }

    private static String key(String listCode, String ucode) {
        return listCode + ":" + ucode;
    }
}
