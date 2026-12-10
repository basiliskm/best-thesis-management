package gr.aueb.cf.galaxis.repository;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class CodeListUsageRepository {
    private record Reference(String table, String column) {
    }

    private final NamedParameterJdbcTemplate jdbc;
    private volatile List<Reference> references;

    public CodeListUsageRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Map<Long, Long> countUses(Collection<Long> valueIds) {
        Map<Long, Long> uses = new HashMap<>();
        if (valueIds.isEmpty()) {
            return uses;
        }
        MapSqlParameterSource ids = new MapSqlParameterSource("ids", valueIds);
        for (Reference reference : references()) {
            String sql = "SELECT `%2$s`, COUNT(*) FROM `%1$s` WHERE `%2$s` IN (:ids) GROUP BY `%2$s`"
                    .formatted(reference.table(), reference.column());
            jdbc.query(sql, ids, row -> {
                uses.merge(row.getLong(1), row.getLong(2), Long::sum);
            });
        }
        return uses;
    }

    public boolean isUsed(Long valueId) {
        return countUses(List.of(valueId)).getOrDefault(valueId, 0L) > 0;
    }

    private List<Reference> references() {
        List<Reference> loaded = references;
        if (loaded == null) {
            loaded = jdbc.getJdbcTemplate().query("""
                            SELECT table_name, column_name FROM information_schema.key_column_usage
                            WHERE table_schema = DATABASE()
                              AND referenced_table_name = 'code_list_values' AND referenced_column_name = 'id'""",
                    (row, n) -> new Reference(row.getString(1), row.getString(2)));
            references = loaded;
        }
        return loaded;
    }
}
