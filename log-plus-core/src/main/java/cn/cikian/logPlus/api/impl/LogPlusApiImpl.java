package cn.cikian.logPlus.api.impl;


import cn.cikian.logPlus.config.LogPlusProperties;
import cn.cikian.logPlus.entity.LogItem;
import cn.cikian.logPlus.entity.LogMain;
import cn.cikian.logPlus.entity.dto.LogModel;
import cn.cikian.logPlus.mapper.LogItemMapper;
import cn.cikian.logPlus.mapper.LogMainMapper;
import cn.cikian.logPlus.utils.CP;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.*;

/**
 * @author Cikian
 * @version 1.0
 * @implNote
 * @see <a href="https://www.cikian.cn">https://www.cikian.cn</a>
 * @since 2025-10-21 14:42
 */

@Service
public class LogPlusApiImpl implements cn.cikian.logPlus.api.LogPlusApi{
    @Autowired
    private LogPlusProperties properties;
    @Autowired
    private DataSource dataSource;

    @Override
    public LogModel getLogById(String logId) {
        return null;
    }

    @Override
    public List<LogModel> getLogList(String objId) {
        List<LogModel> logModels = new ArrayList<>();

        try (Connection conn = dataSource.getConnection()) {
            // 1. 查询主日志（LogMain）
            List<LogMain> logMains = queryLogMains(conn, objId);
            if (logMains.isEmpty()) {
                return Collections.emptyList();
            }

            // 2. 构建LogModel映射表
            Map<String, LogModel> logModelMap = new HashMap<>();
            List<String> mainIds = new ArrayList<>();
            for (LogMain main : logMains) {
                mainIds.add(main.getId());
                LogModel model = new LogModel();
                BeanUtils.copyProperties(main, model);
                model.setItems(new ArrayList<>());
                logModelMap.put(main.getId(), model);
            }

            // 3. 查询子日志（LogItem）
            List<LogItem> logItems = queryLogItems(conn, mainIds);
            for (LogItem item : logItems) {
                if (logModelMap.containsKey(item.getMainId())) {
                    logModelMap.get(item.getMainId()).getItems().add(item);
                }
            }

            // 4. 排序返回
            logModels.addAll(logModelMap.values());
            logModels.sort(Comparator.comparing(LogModel::getLogTime).reversed());
        } catch (SQLException e) {
            throw new RuntimeException("Database query failed", e);
        }
        return logModels;
    }

    // 查询LogMain表
    private List<LogMain> queryLogMains(Connection conn, String objId) throws SQLException {
        List<LogMain> logMains = new ArrayList<>();
        String sql = "SELECT * FROM " + properties.getTablePrefix() + "log"  + " WHERE entity_id = ? ORDER BY log_time DESC";
        CP.printInfo("SQL: " + sql);

        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, objId);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                LogMain main = new LogMain();
                main.setId(rs.getString("id"));
                main.setEntityId(rs.getString("entity_id"));
                main.setLogTime(rs.getTimestamp("log_time").toLocalDateTime());
                main.setOperator(rs.getString("operator"));
                main.setEntity(rs.getString("entity"));
                main.setType(rs.getString("type"));
                main.setRemark(rs.getString("remark"));
                logMains.add(main);
            }
        }
        return logMains;
    }

    // 查询LogItem表
    private List<LogItem> queryLogItems(Connection conn, List<String> mainIds) throws SQLException {
        List<LogItem> logItems = new ArrayList<>();
        if (mainIds.isEmpty()) {
            return logItems;
        }

        String sql = "SELECT * FROM " + properties.getTablePrefix() + "log_item"  + " WHERE main_id IN (" +
                String.join(",", Collections.nCopies(mainIds.size(), "?")) + ")";

        CP.printInfo("SQL: " + sql);

        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            for (int i = 0; i < mainIds.size(); i++) {
                stmt.setString(i + 1, mainIds.get(i));
            }

            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                LogItem item = new LogItem();
                item.setId(rs.getString("id"));
                item.setMainId(rs.getString("main_id"));
                item.setLogObj(rs.getString("log_obj"));
                item.setLogProperty(rs.getString("log_property"));
                item.setBeforeOperation(rs.getString("before_operation"));
                item.setAfterOperation(rs.getString("after_operation"));
                item.setRemark(rs.getString("remark"));
                logItems.add(item);
            }
        }
        return logItems;
    }
}