package cn.cikian.logPlus.aspect;

import cn.cikian.logPlus.utils.CP;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.swagger.annotations.ApiModelProperty;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import cn.cikian.logPlus.anno.LogObjId;
import cn.cikian.logPlus.anno.LogProperty;
import cn.cikian.logPlus.anno.UpdateLog;
import cn.cikian.logPlus.entity.LogItem;
import cn.cikian.logPlus.entity.LogMain;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;
import javax.sql.DataSource;
import java.lang.reflect.Field;
import java.net.URLDecoder;
import java.sql.*;
import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.Date;
import java.util.concurrent.ConcurrentHashMap;

import static com.baomidou.mybatisplus.core.toolkit.StringUtils.underlineToCamel;

@Aspect
@Component
public class UpdateLogAspect {

    private static final ThreadLocal<Map<String, Object>> beforeUpdateCache = new ThreadLocal<>();

    private DataSource dataSource;
    private ObjectMapper objectMapper;

    @Autowired
    private HttpServletRequest req;

    // 移除@Autowired，提供setter方法
    public void setDataSource(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public void setObjectMapper(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /**
     * 在方法执行前获取原始对象
     */
    @Before("@annotation(updateLog)")
    public void beforeUpdate(JoinPoint joinPoint, UpdateLog updateLog) {
        try {
            // 获取实体ID
            String entityId = extractEntityId(joinPoint, updateLog);
            if (entityId == null) {
                return;
            }

            // 获取原始对象
            Object originalEntity = getOriginalEntityFromDB(getEntityClass(updateLog), entityId);
            if (originalEntity != null) {
                Map<String, Object> cache = new ConcurrentHashMap<>();
                cache.put("entity", originalEntity);
                cache.put("entityId", entityId);
                beforeUpdateCache.set(cache);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * 在方法执行后记录修改日志
     */
    @AfterReturning(value = "@annotation(updateLog)", returning = "result")
    public void afterUpdate(JoinPoint joinPoint, UpdateLog updateLog, Object result) {
        try {
            Map<String, Object> cache = beforeUpdateCache.get();
            if (cache == null) {
                return;
            }

            Object originalEntity = cache.get("entity");
            String entityId = (String) cache.get("entityId");
            if (originalEntity == null || entityId == null) {
                return;
            }

            // 从数据库查询更新后的对象，而不是使用返回结果
            Object updatedEntity = getOriginalEntityFromDB(getEntityClass(updateLog), entityId);
            if (updatedEntity == null) {
                return;
            }

            // 创建主日志记录
            LogMain logMain = createLogMain(updateLog, entityId);

            // 比较属性变化
            List<LogItem> logItems = compareEntityChanges(originalEntity, updatedEntity);

            String operator = this.getOperator();
            logMain.setOperator(operator);

            // 保存日志
            if (!logItems.isEmpty()) {
                saveLogToDB(logMain, logItems);
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            beforeUpdateCache.remove();
        }
    }

    private String getOperator() {
        HttpServletRequest req = ((ServletRequestAttributes) RequestContextHolder
                .currentRequestAttributes()).getRequest();

        String operatorUri = req.getHeader("Operator");
        // uri解码
        if (operatorUri != null) {
            try {
                return URLDecoder.decode(operatorUri, "UTF-8");
            } catch (Exception e) {
                CP.printError("操作人解码失败，存储为unknown！");
                return "unknow";
            }
        }
        return "unknow";
    }

    /**
     * 比较实体属性变化
     */
    private List<LogItem> compareEntityChanges(Object original, Object updated) throws Exception {
        List<LogItem> logItems = new ArrayList<>();
        Class<?> clazz = original.getClass();

        Field[] declaredFields = clazz.getDeclaredFields();
        for (Field field : declaredFields) {
            try {
                Object originalValue = getFieldValueSafely(original, field);
                Object updatedValue = getFieldValueSafely(updated, field);

                if (!Objects.equals(originalValue, updatedValue)) {
                    LogItem logItem = createLogItem(field, originalValue, updatedValue);
                    logItems.add(logItem);
                }
            } catch (Exception e) {
                System.err.println("Error comparing field " + field.getName() + ": " + e.getMessage());
            }
        }

        return logItems;
    }

    private LogItem createLogItem(Field field, Object beforeValue, Object afterValue) {
        LogItem item = new LogItem();
        item.setId(generateId());
        item.setLogProperty(field.getName());
        item.setBeforeOperation(formatValue(beforeValue));
        item.setAfterOperation(formatValue(afterValue));
        item.setLogObj(getPropertyName(field));
        return item;
    }

    private Object getFieldValueSafely(Object obj, Field field) throws Exception {
        field.setAccessible(true);
        Object value = field.get(obj);

        // 处理LocalDateTime到Date的转换
        if (value instanceof LocalDateTime && field.getType() == Date.class) {
            return convertToDate((LocalDateTime) value);
        }

        // 处理Date到LocalDateTime的转换
        if (value instanceof Date && field.getType() == LocalDateTime.class) {
            return convertToLocalDateTime((Date) value);
        }

        return value;
    }

    private Date convertToDate(LocalDateTime localDateTime) {
        return Date.from(localDateTime.atZone(ZoneId.systemDefault()).toInstant());
    }

    private LocalDateTime convertToLocalDateTime(Date date) {
        return date.toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime();
    }

    private String formatValue(Object value) {
        if (value == null) {
            return null;
        }

        // 处理日期类型的格式化
        if (value instanceof Date) {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            return sdf.format((Date) value);
        }

        if (value instanceof LocalDateTime) {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
            return ((LocalDateTime) value).format(formatter);
        }

        return value.toString();
    }

    /**
     * 获取属性中文名称
     */
    private String getPropertyName(Field field) {
        // 优先使用ApiModelProperty
        ApiModelProperty apiModelProperty = field.getAnnotation(ApiModelProperty.class);
        if (apiModelProperty != null && StringUtils.hasText(apiModelProperty.value())) {
            return apiModelProperty.value();
        }

        // 其次使用LogProperty
        LogProperty logProperty = field.getAnnotation(LogProperty.class);
        if (logProperty != null && StringUtils.hasText(logProperty.value())) {
            return logProperty.value();
        }

        // 默认返回字段名
        return field.getName();
    }

    /**
     * 获取表名
     */
    private String getTableName(Class<?> entityClass) {
        // 检查是否有TableName注解
        TableName tableNameAnnotation = entityClass.getAnnotation(TableName.class);
        if (tableNameAnnotation != null) {
            return tableNameAnnotation.value();
        }

        // 没有注解则将类名转为下划线格式
        return camelToUnderline(entityClass.getSimpleName());
    }


    /**
     * 从数据库查询原始对象
     */
    private Object getOriginalEntityFromDB(Class<?> entityClass, String entityId) throws Exception {
        String tableName = getTableName(entityClass);
        String idColumn = getIdColumn(entityClass);

        String sql = "SELECT * FROM " + tableName + " WHERE " + idColumn + " = ?";

        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, entityId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                Object entity = entityClass.newInstance();
                ResultSetMetaData metaData = rs.getMetaData();
                int columnCount = metaData.getColumnCount();

                for (int i = 1; i <= columnCount; i++) {
                    String columnName = metaData.getColumnName(i);
                    Object value = rs.getObject(i);

                    if (value == null) {
                        continue; // 跳过null值
                    }
                    // 将数据库列名转换为实体属性名（下划线转驼峰）
                    String fieldName = underlineToCamel(columnName);
                    Field field = null;
                    try {
                        field = entityClass.getDeclaredField(fieldName);
                        field.setAccessible(true);

                        // 特殊处理Date类型
                        if (field.getType() == Date.class && value instanceof Timestamp) {
                            field.set(entity, new Date(((Timestamp) value).getTime()));
                        }
                        // 处理其他类型转换
                        else if (field.getType() == Integer.class || field.getType() == int.class) {
                            field.set(entity, rs.getInt(i));
                        } else if (field.getType() == Long.class || field.getType() == long.class) {
                            field.set(entity, rs.getLong(i));
                        } else if (field.getType() == Double.class || field.getType() == double.class) {
                            field.set(entity, rs.getDouble(i));
                        } else if (field.getType() == Float.class || field.getType() == float.class) {
                            field.set(entity, rs.getFloat(i));
                        } else if (field.getType() == Boolean.class || field.getType() == boolean.class) {
                            field.set(entity, rs.getBoolean(i));
                        } else {
                            // 其他类型直接设置
                            field.set(entity, value);
                        }
                    } catch (NoSuchFieldException e) {
                        // 忽略不存在的字段
                    } catch (IllegalArgumentException e) {
                        // 类型转换失败时记录警告
                        System.err.println("Field type mismatch for " + fieldName +
                                ", expected " + field.getType() +
                                ", got " + value.getClass());
                    }
                }
                return entity;
            }
        }
        return null;
    }

    /**
     * 从JoinPoint中提取实体ID
     */
    private String extractEntityId(JoinPoint joinPoint, UpdateLog updateLog) {
        Object[] args = joinPoint.getArgs();
        if (args == null || args.length == 0) {
            return null;
        }

        // 如果指定了idParam，则按参数名查找
        if (StringUtils.hasText(updateLog.idParam())) {
            for (Object arg : args) {
                // arg为Object对象，遍历arg的属性
                if (arg != null) {
                    List<Field> declaredFields = getAllFields(arg.getClass());
                    for (Field field : declaredFields) {
                        if (field.getName().equals(updateLog.idParam())) {
                            field.setAccessible(true);
                            try {
                                return field.get(arg).toString();
                            } catch (IllegalAccessException e) {
                            }
                        }
                    }
                }
            }
        }

        // 否则尝试从参数对象中提取ID
        for (Object arg : args) {
            if (arg != null) {
                String id = extractIdFromObject(arg);
                if (id != null) {
                    return id;
                }
            }
        }

        // 如果没有注解也没有指定id，尝试获取属性中是否有“id”属性，如果有，获取id属性的值
        for (Object arg : args) {
            List<Field> allFields = getAllFields(arg.getClass());
            for (Field field : allFields) {
                if ("id".equals(field.getName())) {
                    try {
                        field.setAccessible(true);
                        Object value = field.get(arg);
                        return value != null ? value.toString() : null;
                    } catch (IllegalAccessException e) {
                        return null;
                    }
                }
            }
        }

        return null;
    }

    /**
     * 获取一个类及其所有父类中声明的所有字段。
     * 子类的字段会覆盖父类的同名字段。
     *
     * @param clazz 要分析的类
     * @return 包含所有字段的列表，按从子类到父类的顺序排列
     */
    public static List<Field> getAllFields(Class<?> clazz) {
        // 使用 LinkedHashMap 来保持字段的声明顺序（从子类到父类）
        // 并且可以自动处理子类字段覆盖父类同名字段的情况
        Map<String, Field> fieldMap = new LinkedHashMap<>();

        Class<?> currentClass = clazz;
        // 当父类不为 null 时，循环向上遍历
        while (currentClass != null && currentClass != Object.class) {
            // 获取当前类的所有声明字段
            Field[] declaredFields = currentClass.getDeclaredFields();
            for (Field field : declaredFields) {
                // 如果字段名不存在于 map 中，则放入
                // 由于是 LinkedHashMap，后put的(父类)不会覆盖先put的(子类)同名字段
                if (!fieldMap.containsKey(field.getName())) {
                    fieldMap.put(field.getName(), field);
                }
            }
            // 移动到父类
            currentClass = currentClass.getSuperclass();
        }

        // 将 Map 中的值（Field对象）转换为 List
        return new ArrayList<>(fieldMap.values());
    }

    /**
     * 从对象中提取ID
     */
    private String extractIdFromObject(Object obj) {
        if (obj == null) {
            return null;
        }

        // 如果是基本类型或String，直接返回
        if (obj instanceof String || obj instanceof Number) {
            return obj.toString();
        }

        List<Field> allFields = getAllFields(obj.getClass());
        // 通过反射查找带有@LogObjId注解的字段
        for (Field field : allFields) {
            if (field.isAnnotationPresent(LogObjId.class)) {
                try {
                    field.setAccessible(true);
                    Object value = field.get(obj);
                    return value != null ? value.toString() : null;
                } catch (IllegalAccessException e) {
                    return null;
                }
            }
        }

        return null;
    }

    /**
     * 获取实体类的ID列名
     */
    private String getIdColumn(Class<?> entityClass) {
        // 查找带有@LogObjId注解的字段
        for (Field field : entityClass.getDeclaredFields()) {
            if (field.isAnnotationPresent(LogObjId.class)) {
                // 如果有@TableField注解，使用其value作为列名
                TableField tableField = field.getAnnotation(TableField.class);
                if (tableField != null && StringUtils.hasText(tableField.value())) {
                    return tableField.value();
                }
                // 否则将字段名转为下划线格式
                return camelToUnderline(field.getName());
            }
        }
        // 默认返回"id"
        return "id";
    }

    /**
     * 创建主日志记录
     */
    private LogMain createLogMain(UpdateLog updateLog, String entityId) {
        LogMain logMain = new LogMain();
        logMain.setId(generateId());
        logMain.setEntityId(entityId);
        logMain.setLogTime(LocalDateTime.now());
        logMain.setOperator(getCurrentOperator());
        logMain.setEntity(getEntityClass(updateLog).getName());
        logMain.setType("update");
        logMain.setRemark("");
        return logMain;
    }

    private Class<?> getEntityClass(UpdateLog updateLog) {
        // 优先检查value属性（单参数简洁写法）
        if (updateLog.value() != Void.class) {
            return updateLog.value();
        }

        // 其次检查entityClass属性（双参数明确写法）
        if (updateLog.entityClass() != Void.class) {
            return updateLog.entityClass();
        }

        // 如果两个属性都没有设置，抛出异常或记录警告
        throw new IllegalArgumentException("UpdateLog注解必须指定实体类");
    }

    /**
     * 保存日志到数据库
     */
    private void saveLogToDB(LogMain logMain, List<LogItem> logItems) {
        String insertLogSql = "INSERT INTO lp_log (id, entity_id, log_time, operator, entity, type, remark) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?)";

        String insertItemSql = "INSERT INTO lp_log_item (id, main_id, log_obj, log_property, before_operation, after_operation) " +
                "VALUES (?, ?, ?, ?, ?, ?)";

        try (Connection conn = dataSource.getConnection()) {
            // 保存主日志
            try (PreparedStatement stmt = conn.prepareStatement(insertLogSql)) {
                stmt.setString(1, logMain.getId());
                stmt.setString(2, logMain.getEntityId());
                stmt.setTimestamp(3, Timestamp.valueOf(logMain.getLogTime()));
                stmt.setString(4, logMain.getOperator());
                stmt.setString(5, logMain.getEntity());
                stmt.setString(6, logMain.getType());
                stmt.setString(7, logMain.getRemark());
                stmt.executeUpdate();
            }

            // 保存日志项
            for (LogItem item : logItems) {
                try (PreparedStatement stmt = conn.prepareStatement(insertItemSql)) {
                    stmt.setString(1, item.getId());
                    stmt.setString(2, logMain.getId());
                    stmt.setString(3, item.getLogObj());
                    stmt.setString(4, item.getLogProperty());
                    stmt.setString(5, item.getBeforeOperation());
                    stmt.setString(6, item.getAfterOperation());
                    stmt.executeUpdate();
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    /**
     * 驼峰转下划线
     */
    private String camelToUnderline(String str) {
        if (str == null || str.isEmpty()) {
            return str;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < str.length(); i++) {
            char c = str.charAt(i);
            if (Character.isUpperCase(c)) {
                if (i > 0) {
                    sb.append('_');
                }
                sb.append(Character.toLowerCase(c));
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    /**
     * 获取当前操作人
     */
    private String getCurrentOperator() {
        try {
            HttpServletRequest request = ((ServletRequestAttributes) RequestContextHolder.getRequestAttributes()).getRequest();
            // 这里根据实际情况获取操作人，可能是从token或session中获取
            return request.getRemoteUser();
        } catch (Exception e) {
            return "system";
        }
    }

    /**
     * 从参数中提取实体ID
     */
    private String extractEntityId(Object arg) {
        if (arg == null) {
            return null;
        }
        // 这里需要根据实际情况实现，可能是直接返回String类型的ID
        // 或者是通过反射获取ID字段的值
        try {
            if (arg instanceof String) {
                return (String) arg;
            }
            Field idField = arg.getClass().getDeclaredField("id");
            idField.setAccessible(true);
            Object idValue = idField.get(arg);
            return idValue != null ? idValue.toString() : null;
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 获取原始对象（这里需要根据实际情况实现）
     */
    private Object getOriginalEntity(Class<?> entityClass, String entityId) {
        // 这里需要根据实际情况实现，可能是从数据库查询
        // 或者从缓存中获取
        // 返回null表示无法获取原始对象
        return null;
    }

    /**
     * 生成ID
     */
    private String generateId() {
        return UUID.randomUUID().toString();
    }
}