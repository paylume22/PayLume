package com.workharbor.hr.persistence;

import com.workharbor.hr.security.PayrollFieldEncryption;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.dao.IncorrectResultSizeDataAccessException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** Creates small, SQL-backed repository proxies using Spring JdbcClient. */
@Component
public class JdbcRepositoryFactory {
    private static final Pattern LOGICAL = Pattern.compile("(And|Or)");
    private final JdbcClient jdbc;
    private final PayrollFieldEncryption encryption;
    private final Map<Class<?>, Model<?>> models = new HashMap<>();

    public JdbcRepositoryFactory(JdbcClient jdbc, PayrollFieldEncryption encryption) {
        this.jdbc = jdbc;
        this.encryption = encryption;
    }

    @SuppressWarnings("unchecked")
    public <R> R create(Class<R> repositoryType) {
        Class<?> modelType = modelType(repositoryType);
        Model<?> model = models.computeIfAbsent(modelType, this::inspect);
        InvocationHandler handler = (proxy, method, args) -> invoke(proxy, method, args, model);
        return (R) Proxy.newProxyInstance(repositoryType.getClassLoader(), new Class<?>[]{repositoryType}, handler);
    }

    private Object invoke(Object proxy, Method method, Object[] args, Model<?> model) throws Throwable {
        String name = method.getName();
        Object[] values = args == null ? new Object[0] : args;
        if (method.getDeclaringClass() == Object.class) {
            return switch (name) {
                case "toString" -> "JdbcClientRepository[" + model.type.getSimpleName() + "]";
                case "hashCode" -> System.identityHashCode(proxy);
                case "equals" -> proxy == values[0];
                default -> throw new UnsupportedOperationException(name);
            };
        }
        return switch (name) {
            case "save" -> save(model, values[0]);
            case "saveAll" -> saveAll(model, (Iterable<?>) values[0]);
            case "findById" -> findById(model, values[0]);
            case "findAll" -> queryList(model, select(model), Map.of());
            case "existsById" -> existsById(model, values[0]);
            case "count" -> count(model, "", Map.of());
            case "deleteById" -> { deleteById(model, values[0]); yield null; }
            case "delete" -> { delete(model, values[0]); yield null; }
            case "deleteAll" -> { deleteAll(model, values.length == 0 ? null : (Iterable<?>) values[0]); yield null; }
            default -> executeDerived(method, values, model);
        };
    }

    private Object executeDerived(Method method, Object[] args, Model<?> model) {
        QueryPlan plan = QueryPlan.parse(method, model);
        BoundQuery bound = plan.bind(args, model);
        if (bound.emptyResult) return emptyValue(method.getReturnType());
        if (plan.operation == Operation.DELETE) {
            int changed = update(bound.sql, bound.parameters);
            if (method.getReturnType() == int.class || method.getReturnType() == Integer.class) return changed;
            if (method.getReturnType() == long.class || method.getReturnType() == Long.class) return (long) changed;
            return null;
        }
        if (plan.operation == Operation.COUNT) return count(model, bound.where, bound.parameters);
        if (plan.operation == Operation.EXISTS) return count(model, bound.where, bound.parameters) > 0;

        String select = select(model) + bound.where + bound.order + bound.limit + bound.lock;
        List<?> rows = queryList(model, select, bound.parameters);
        if (method.getReturnType() == List.class) return rows;
        if (method.getReturnType() == Optional.class) {
            if (rows.size() > 1) throw new IncorrectResultSizeDataAccessException(1, rows.size());
            return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
        }
        if (rows.size() != 1) throw new IncorrectResultSizeDataAccessException(1, rows.size());
        return rows.get(0);
    }

    private <S> S save(Model<S> model, Object value) {
        S entity = model.type.cast(value);
        Object id = model.get(model.id, entity);
        if (id == null) throw new IllegalArgumentException("Missing id for " + model.type.getSimpleName());
        Map<String, Object> parameters = model.values(entity, id, encryption);
        String updateSql;
        if (model.version == null) {
            List<FieldMapping> changedFields = model.fields.stream().filter(field -> field != model.id).toList();
            if (changedFields.isEmpty()) return entity;
            String assignments = String.join(", ", changedFields.stream()
                    .map(field -> quote(field.column) + " = :" + field.field.getName()).toList());
            updateSql = "UPDATE " + quote(model.table) + " SET " + assignments + " WHERE "
                    + quote(model.id.column) + " = :" + model.id.field.getName();
        } else {
            Object currentValue = model.get(model.version, entity);
            long current = currentValue instanceof Number number ? number.longValue() : 0L;
            long next = current + 1;
            parameters.put(model.version.field.getName(), next);
            parameters.put("__expectedVersion", current);
            String assignments = String.join(", ", model.fields.stream()
                    .filter(field -> field != model.id && field != model.version)
                    .map(field -> quote(field.column) + " = :" + field.field.getName()).toList());
            if (!assignments.isEmpty()) assignments += ", ";
            assignments += quote(model.version.column) + " = :" + model.version.field.getName();
            updateSql = "UPDATE " + quote(model.table) + " SET " + assignments + " WHERE "
                    + quote(model.id.column) + " = :" + model.id.field.getName() + " AND "
                    + quote(model.version.column) + " = :__expectedVersion";
        }

        int changed = update(updateSql, parameters);
        if (changed > 0) {
            if (model.version != null) model.set(model.version, entity, parameters.get(model.version.field.getName()));
            return entity;
        }
        if (existsById(model, id)) {
            throw new OptimisticLockingFailureException("Concurrent update for " + model.type.getSimpleName() + " " + id);
        }

        if (model.version != null) {
            model.set(model.version, entity, 0L);
            parameters.put(model.version.field.getName(), 0L);
        }
        List<FieldMapping> insertFields = model.fields.stream()
                .filter(field -> field == model.id || model.get(field, entity) != null).toList();
        String columns = String.join(", ", insertFields.stream().map(field -> quote(field.column)).toList());
        String bindings = String.join(", ", insertFields.stream().map(field -> ":" + field.field.getName()).toList());
        update("INSERT INTO " + quote(model.table) + " (" + columns + ") VALUES (" + bindings + ")", parameters);
        return entity;
    }

    private List<?> saveAll(Model<?> model, Iterable<?> entities) {
        List<Object> saved = new ArrayList<>();
        for (Object entity : entities) saved.add(saveUnchecked(model, entity));
        return saved;
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private Object saveUnchecked(Model model, Object entity) { return save(model, entity); }

    private Optional<?> findById(Model<?> model, Object id) {
        if (id == null) return Optional.empty();
        String query = select(model) + " WHERE " + quote(model.id.column) + " = :id";
        List<?> rows = queryList(model, query, Map.of("id", id));
        return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
    }

    private boolean existsById(Model<?> model, Object id) {
        if (id == null) return false;
        return count(model, " WHERE " + quote(model.id.column) + " = :id", Map.of("id", id)) > 0;
    }

    private void deleteById(Model<?> model, Object id) {
        update("DELETE FROM " + quote(model.table) + " WHERE " + quote(model.id.column) + " = :id", Map.of("id", id));
    }

    private void delete(Model<?> model, Object entity) {
        deleteById(model, model.get(model.id, entity));
    }

    private void deleteAll(Model<?> model, Iterable<?> entities) {
        if (entities == null) {
            update("DELETE FROM " + quote(model.table), Map.of());
            return;
        }
        for (Object entity : entities) delete(model, entity);
    }

    private long count(Model<?> model, String where, Map<String, Object> parameters) {
        String sql = "SELECT COUNT(*) FROM " + quote(model.table) + where;
        return jdbc.sql(sql).params(parameters).query(Long.class).single();
    }

    private int update(String sql, Map<String, Object> parameters) {
        return jdbc.sql(sql).params(parameters).update();
    }

    private List<?> queryList(Model<?> model, String sql, Map<String, Object> parameters) {
        RowMapper<?> mapper = (row, rowNumber) -> model.map(row, encryption);
        return jdbc.sql(sql).params(parameters).query(mapper).list();
    }

    private static String select(Model<?> model) {
        String columns = String.join(", ", model.fields.stream().map(field -> quote(field.column)).toList());
        return "SELECT " + columns + " FROM " + quote(model.table);
    }

    static String quote(String identifier) {
        return "\"" + identifier.replace("\"", "\"\"") + "\"";
    }

    private static Object emptyValue(Class<?> type) {
        if (type == List.class) return List.of();
        if (type == Optional.class) return Optional.empty();
        if (type == boolean.class || type == Boolean.class) return false;
        if (type == int.class || type == Integer.class || type == long.class || type == Long.class) return 0;
        return null;
    }

    private static Class<?> modelType(Class<?> repositoryType) {
        for (java.lang.reflect.Type implemented : repositoryType.getGenericInterfaces()) {
            if (implemented instanceof ParameterizedType parameterized
                    && parameterized.getRawType() == JdbcRepository.class) {
                return (Class<?>) parameterized.getActualTypeArguments()[0];
            }
        }
        throw new IllegalArgumentException(repositoryType.getName() + " must extend JdbcRepository<T>");
    }

    private Model<?> inspect(Class<?> type) {
        JdbcTable table = type.getAnnotation(JdbcTable.class);
        if (table == null) throw new IllegalArgumentException("Missing @JdbcTable on " + type.getName());
        List<FieldMapping> fields = Arrays.stream(type.getDeclaredFields())
                .filter(field -> !java.lang.reflect.Modifier.isStatic(field.getModifiers()))
                .map(field -> {
                    JdbcColumn column = field.getAnnotation(JdbcColumn.class);
                    if (column == null) throw new IllegalArgumentException("Missing @JdbcColumn on " + type.getName() + "." + field.getName());
                    field.setAccessible(true);
                    boolean encrypted = field.isAnnotationPresent(JdbcEncrypted.class);
                    if (encrypted && field.getType() != String.class) {
                        throw new IllegalArgumentException("@JdbcEncrypted requires a String field.");
                    }
                    return new FieldMapping(field, column.value(), encrypted);
                }).toList();
        FieldMapping id = fields.stream().filter(field -> field.field.isAnnotationPresent(JdbcId.class)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Missing @JdbcId on " + type.getName()));
        FieldMapping version = fields.stream().filter(field -> field.field.isAnnotationPresent(JdbcVersion.class)).findFirst().orElse(null);
        return new Model<>(type, table.value(), fields, id, version);
    }

    List<EncryptedTable> encryptedTables(Class<?>... types) {
        return Arrays.stream(types).map(this::inspect).map(model -> new EncryptedTable(model.table, model.id.column,
                model.fields.stream().filter(FieldMapping::encrypted).map(FieldMapping::column).toList()))
                .filter(table -> !table.columns().isEmpty()).toList();
    }

    record EncryptedTable(String table, String id, List<String> columns) {}

    private record FieldMapping(Field field, String column, boolean encrypted) {}

    private static final class Model<T> {
        private final Class<T> type;
        private final String table;
        private final List<FieldMapping> fields;
        private final FieldMapping id;
        private final FieldMapping version;

        private Model(Class<?> type, String table, List<FieldMapping> fields, FieldMapping id, FieldMapping version) {
            this.type = (Class<T>) type;
            this.table = table;
            this.fields = fields;
            this.id = id;
            this.version = version;
        }

        private Map<String, Object> values(T entity, Object idValue, PayrollFieldEncryption encryption) {
            Map<String, Object> values = new LinkedHashMap<>();
            for (FieldMapping mapping : fields) {
                Object value = get(mapping, entity);
                values.put(mapping.field.getName(), mapping.encrypted
                        ? encryption.protect((String) value, table, mapping.column, idValue) : value);
            }
            return values;
        }

        private Object get(FieldMapping mapping, Object target) {
            try { return mapping.field.get(target); }
            catch (IllegalAccessException error) { throw new IllegalStateException(error); }
        }

        private void set(FieldMapping mapping, Object target, Object value) {
            try { mapping.field.set(target, convert(value, mapping.field.getType())); }
            catch (IllegalAccessException error) { throw new IllegalStateException(error); }
        }

        private T map(ResultSet row, PayrollFieldEncryption encryption) throws SQLException {
            try {
                T target = type.getDeclaredConstructor().newInstance();
                Object idValue = row.getObject(id.column);
                for (FieldMapping mapping : fields) {
                    Object value = mapping == id ? idValue : row.getObject(mapping.column);
                    set(mapping, target, mapping.encrypted
                            ? encryption.read((String) value, table, mapping.column, idValue) : value);
                }
                return target;
            } catch (ReflectiveOperationException error) {
                throw new SQLException("Could not map a row to " + type.getName(), error);
            }
        }
    }

    private enum Operation { FIND, COUNT, EXISTS, DELETE }

    private static final class QueryPlan {
        private final Operation operation;
        private final List<Condition> conditions;
        private final List<String> connectors;
        private final List<Order> orders;
        private final boolean forUpdate;
        private final int limit;
        private final boolean single;

        private QueryPlan(Operation operation, List<Condition> conditions, List<String> connectors,
                          List<Order> orders, boolean forUpdate, int limit, boolean single) {
            this.operation = operation;
            this.conditions = conditions;
            this.connectors = connectors;
            this.orders = orders;
            this.forUpdate = forUpdate;
            this.limit = limit;
            this.single = single;
        }

        private static QueryPlan parse(Method method, Model<?> model) {
            String name = method.getName();
            Operation operation;
            String remainder;
            boolean forUpdate = method.isAnnotationPresent(JdbcForUpdate.class);
            int limit = 0;
            boolean single = false;
            if (name.startsWith("findForUpdateBy")) {
                operation = Operation.FIND; remainder = name.substring("findForUpdateBy".length()); forUpdate = true; single = true; limit = 1;
            } else if (name.startsWith("lockBy")) {
                operation = Operation.FIND; remainder = name.substring("lockBy".length()); forUpdate = true; single = true; limit = 1;
            } else if (name.startsWith("deleteAllBy")) {
                operation = Operation.DELETE; remainder = name.substring("deleteAllBy".length());
            } else if (name.startsWith("deleteBy")) {
                operation = Operation.DELETE; remainder = name.substring("deleteBy".length());
            } else if (name.startsWith("existsBy")) {
                operation = Operation.EXISTS; remainder = name.substring("existsBy".length());
            } else if (name.startsWith("countBy")) {
                operation = Operation.COUNT; remainder = name.substring("countBy".length());
            } else if (name.startsWith("findAllBy")) {
                operation = Operation.FIND; remainder = name.substring("findAllBy".length());
            } else if (name.startsWith("findFirstBy")) {
                operation = Operation.FIND; remainder = name.substring("findFirstBy".length()); single = true; limit = 1;
            } else if (name.startsWith("findTop")) {
                int by = name.indexOf("By", "findTop".length());
                if (by < 0) throw unsupported(method);
                String size = name.substring("findTop".length(), by);
                operation = Operation.FIND; remainder = name.substring(by + 2); single = true; limit = size.isBlank() ? 1 : Integer.parseInt(size);
            } else if (name.startsWith("findBy")) {
                operation = Operation.FIND; remainder = name.substring("findBy".length()); single = true;
            } else {
                throw unsupported(method);
            }

            String orderText = "";
            int orderIndex = remainder.indexOf("OrderBy");
            if (orderIndex >= 0) {
                orderText = remainder.substring(orderIndex + "OrderBy".length());
                remainder = remainder.substring(0, orderIndex);
            }
            List<Condition> conditions = new ArrayList<>();
            List<String> connectors = new ArrayList<>();
            if (!remainder.isEmpty()) {
                Matcher matcher = LOGICAL.matcher(remainder);
                int start = 0;
                while (matcher.find()) {
                    conditions.add(parseCondition(remainder.substring(start, matcher.start()), model, method));
                    connectors.add(matcher.group());
                    start = matcher.end();
                }
                conditions.add(parseCondition(remainder.substring(start), model, method));
            }
            List<Order> orders = parseOrder(orderText, model, method);
            return new QueryPlan(operation, conditions, connectors, orders, forUpdate, limit, single);
        }

        private static Condition parseCondition(String token, Model<?> model, Method method) {
            List<FieldMapping> fields = model.fields.stream().sorted(Comparator.comparingInt((FieldMapping f) -> pascal(f.field.getName()).length()).reversed()).toList();
            for (FieldMapping field : fields) {
                String property = pascal(field.field.getName());
                if (token.startsWith(property)) {
                    if (field.encrypted) throw unsupported(method);
                    String suffix = token.substring(property.length());
                    boolean ignoreCase = suffix.endsWith("IgnoreCase");
                    if (ignoreCase) suffix = suffix.substring(0, suffix.length() - "IgnoreCase".length());
                    return new Condition(field, suffix, ignoreCase);
                }
            }
            throw unsupported(method);
        }

        private static List<Order> parseOrder(String text, Model<?> model, Method method) {
            List<Order> orders = new ArrayList<>();
            int cursor = 0;
            while (cursor < text.length()) {
                String remaining = text.substring(cursor);
                FieldMapping match = model.fields.stream()
                        .filter(field -> remaining.startsWith(pascal(field.field.getName())))
                        .max(Comparator.comparingInt(field -> pascal(field.field.getName()).length()))
                        .orElseThrow(() -> unsupported(method));
                if (match.encrypted) throw unsupported(method);
                cursor += pascal(match.field.getName()).length();
                boolean descending = text.startsWith("Desc", cursor);
                if (descending) cursor += "Desc".length();
                else if (text.startsWith("Asc", cursor)) cursor += "Asc".length();
                orders.add(new Order(match, descending));
            }
            return orders;
        }

        private BoundQuery bind(Object[] args, Model<?> model) {
            Map<String, Object> parameters = new LinkedHashMap<>();
            List<String> clauses = new ArrayList<>();
            int parameter = 0;
            for (int index = 0; index < conditions.size(); index++) {
                Condition condition = conditions.get(index);
                String column = quote(condition.field.column);
                String operator = condition.operator;
                String clause;
                if (operator.isEmpty() || operator.equals("Is") || operator.equals("Equals")) {
                    Object value = args[parameter]; String key = "p" + parameter++;
                    if (value == null) clause = column + " IS NULL";
                    else { parameters.put(key, value); clause = comparable(column, key, condition.ignoreCase, "="); }
                } else if (operator.equals("Not")) {
                    Object value = args[parameter]; String key = "p" + parameter++;
                    if (value == null) clause = column + " IS NOT NULL";
                    else { parameters.put(key, value); clause = comparable(column, key, condition.ignoreCase, "<>"); }
                } else if (operator.equals("IsNull") || operator.equals("Null")) {
                    clause = column + " IS NULL";
                } else if (operator.equals("IsNotNull") || operator.equals("NotNull")) {
                    clause = column + " IS NOT NULL";
                } else if (operator.equals("True") || operator.equals("IsTrue")) {
                    clause = column + " = TRUE";
                } else if (operator.equals("False") || operator.equals("IsFalse")) {
                    clause = column + " = FALSE";
                } else if (operator.equals("In") || operator.equals("NotIn")) {
                    Object value = args[parameter];
                    if (!(value instanceof Iterable<?> iterable)) throw new IllegalArgumentException("Expected a collection for " + condition.field.field.getName() + "In");
                    List<?> items = toList(iterable);
                    if (items.isEmpty()) {
                        if (operator.equals("In")) return BoundQuery.empty();
                        clause = "TRUE";
                    } else {
                        String key = "p" + parameter++;
                        parameters.put(key, items);
                        clause = column + (operator.equals("NotIn") ? " NOT IN (" : " IN (") + ":" + key + ")";
                    }
                } else if (operator.equals("Between")) {
                    String low = "p" + parameter++; String high = "p" + parameter++;
                    parameters.put(low, args[parameter - 2]); parameters.put(high, args[parameter - 1]);
                    clause = column + " BETWEEN :" + low + " AND :" + high;
                } else {
                    String sqlOperator = switch (operator) {
                        case "GreaterThan", "After" -> ">";
                        case "GreaterThanEqual" -> ">=";
                        case "LessThan", "Before" -> "<";
                        case "LessThanEqual" -> "<=";
                        case "StartingWith" -> "LIKE";
                        case "Containing" -> "LIKE";
                        case "Like" -> "LIKE";
                        default -> throw new IllegalArgumentException("Unsupported query operator " + operator);
                    };
                    Object value = args[parameter]; String key = "p" + parameter++;
                    if (operator.equals("StartingWith")) value = value + "%";
                    if (operator.equals("Containing")) value = "%" + value + "%";
                    parameters.put(key, value);
                    clause = comparable(column, key, condition.ignoreCase, sqlOperator);
                }
                clauses.add(clause);
            }

            StringBuilder where = new StringBuilder();
            if (!clauses.isEmpty()) {
                where.append(" WHERE ").append(clauses.get(0));
                for (int index = 1; index < clauses.size(); index++) {
                    where.append(' ').append(connectors.get(index - 1).toUpperCase(Locale.ROOT)).append(' ').append(clauses.get(index));
                }
            }
            String order = orders.isEmpty() ? "" : " ORDER BY " + String.join(", ", orders.stream()
                    .map(item -> quote(item.field.column) + (item.descending ? " DESC" : " ASC")).toList());
            String limitClause = limit > 0 ? " LIMIT " + limit : "";
            String lock = forUpdate ? " FOR UPDATE" : "";
            String sql = operation == Operation.DELETE
                    ? "DELETE FROM " + quote(model.table) + where
                    : "";
            return new BoundQuery(sql, where.toString(), order, limitClause, lock, parameters, false);
        }

        private static String comparable(String column, String key, boolean ignoreCase, String operator) {
            return ignoreCase ? "LOWER(" + column + ") " + operator + " LOWER(:" + key + ")" : column + " " + operator + " :" + key;
        }

        private static List<?> toList(Iterable<?> values) {
            List<Object> items = new ArrayList<>();
            values.forEach(items::add);
            return items;
        }

        private static IllegalArgumentException unsupported(Method method) {
            return new IllegalArgumentException("Unsupported JdbcClient repository method: " + method.toGenericString());
        }
    }

    private record Condition(FieldMapping field, String operator, boolean ignoreCase) {}
    private record Order(FieldMapping field, boolean descending) {}
    private record BoundQuery(String sql, String where, String order, String limit, String lock,
                              Map<String, Object> parameters, boolean emptyResult) {
        private static BoundQuery empty() { return new BoundQuery("", "", "", "", "", Map.of(), true); }
    }

    private static String pascal(String value) {
        return value.isEmpty() ? value : Character.toUpperCase(value.charAt(0)) + value.substring(1);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Object convert(Object value, Class<?> target) {
        if (value == null) return null;
        if (target.isInstance(value)) return value;
        if (target == String.class) return value.toString();
        if (target == BigDecimal.class) return value instanceof Number n ? new BigDecimal(n.toString()) : new BigDecimal(value.toString());
        if (target == Integer.class || target == int.class) return ((Number) value).intValue();
        if (target == Long.class || target == long.class) return ((Number) value).longValue();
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
