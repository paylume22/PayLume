package com.workharbor.hr;

import java.lang.reflect.Constructor;
import java.lang.reflect.RecordComponent;
import java.math.BigDecimal;
import java.sql.Date;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import org.springframework.dao.DataRetrievalFailureException;
import org.springframework.dao.IncorrectResultSizeDataAccessException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Executes parameterized SQL through Spring JdbcClient and maps record projections. */
@Repository
class JdbcClientExecutor {
    private final JdbcClient jdbc;

    JdbcClientExecutor(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    Statement sql(String statement) { return new Statement(statement); }

    final class Statement {
        private final String statement;
        private final Map<String, Object> parameters = new LinkedHashMap<>();

        private Statement(String statement) { this.statement = statement; }

        Statement param(String name, Object value) {
            parameters.put(name, value);
            return this;
        }

        int update() {
            return jdbc.sql(statement).params(parameters).update();
        }

        @SuppressWarnings("unchecked")
        <T> Results<T> query(Class<T> resultType) {
            List<T> results = jdbc.sql(statement).params(parameters)
                    .query((row, rowNumber) -> (T) mapResult(row, resultType)).list();
            return new Results<>(results);
        }
    }

    static final class Results<T> {
        private final List<T> values;
        private Results(List<T> values) { this.values = values; }
        List<T> list() { return List.copyOf(values); }
        Optional<T> optional() {
            if (values.size() > 1) throw new IncorrectResultSizeDataAccessException(1, values.size());
            return values.isEmpty() ? Optional.empty() : Optional.ofNullable(values.get(0));
        }
        T single() {
            if (values.size() != 1) throw new IncorrectResultSizeDataAccessException(1, values.size());
            return values.get(0);
        }
    }

    private static Object mapResult(ResultSet row, Class<?> target) throws SQLException {
        ResultSetMetaData metadata = row.getMetaData();
        Object[] values = new Object[metadata.getColumnCount()];
        String[] aliases = new String[metadata.getColumnCount()];
        for (int i = 0; i < values.length; i++) {
            values[i] = row.getObject(i + 1);
            aliases[i] = metadata.getColumnLabel(i + 1);
        }
        if (!target.isRecord()) {
            if (values.length != 1) throw new DataRetrievalFailureException("Expected one SQL column for " + target.getName());
            return convert(values[0], target);
        }

        RecordComponent[] components = target.getRecordComponents();
        Object[] arguments = new Object[components.length];
        Class<?>[] parameterTypes = new Class<?>[components.length];
        Map<String, Integer> aliasIndexes = new LinkedHashMap<>();
        for (int i = 0; i < aliases.length; i++) aliasIndexes.put(normalize(aliases[i]), i);
        for (int i = 0; i < components.length; i++) {
            RecordComponent component = components[i];
            Integer index = aliasIndexes.get(normalize(component.getName()));
            if (index == null) index = i;
            if (index >= values.length) throw new DataRetrievalFailureException("SQL projection does not match " + target.getName());
            parameterTypes[i] = component.getType();
            arguments[i] = convert(values[index], component.getType());
        }
        try {
            Constructor<?> constructor = target.getDeclaredConstructor(parameterTypes);
            constructor.setAccessible(true);
            return constructor.newInstance(arguments);
        } catch (ReflectiveOperationException failure) {
            throw new DataRetrievalFailureException("Could not map SQL projection to " + target.getName(), failure);
        }
    }

    private static String normalize(String name) {
        return name == null ? "" : name.replace("_", "").toLowerCase(Locale.ROOT);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Object convert(Object value, Class<?> target) {
        if (value == null) return null;
        if (target.isInstance(value)) return value;
        if (target == String.class) return value.toString();
        if (target == BigDecimal.class) return value instanceof Number n ? new BigDecimal(n.toString()) : new BigDecimal(value.toString());
        if (target == Integer.class || target == int.class) return ((Number) value).intValue();
        if (target == Long.class || target == long.class) return ((Number) value).longValue();
        if (target == Double.class || target == double.class) return ((Number) value).doubleValue();
        if (target == Boolean.class || target == boolean.class) return value instanceof Boolean b ? b : ((Number) value).intValue() != 0;
        if (target == LocalDate.class && value instanceof Date date) return date.toLocalDate();
        if (target == LocalTime.class && value instanceof Time time) return time.toLocalTime();
        if (target == LocalDateTime.class && value instanceof Timestamp timestamp) return timestamp.toLocalDateTime();
        if (target == OffsetDateTime.class && value instanceof Timestamp timestamp) return timestamp.toInstant().atOffset(ZoneOffset.UTC);
        if (target == OffsetDateTime.class && value instanceof LocalDateTime dateTime) return dateTime.atOffset(ZoneOffset.UTC);
        if (target.isEnum()) return Enum.valueOf((Class<? extends Enum>) target, value.toString());
        return value;
    }
}
