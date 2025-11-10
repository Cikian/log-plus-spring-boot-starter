package cn.cikian.logPlus.entity.dto;


import cn.cikian.logPlus.entity.LogItem;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * @author Cikian
 * @version 1.0
 * @implNote
 * @see <a href="https://www.cikian.cn">https://www.cikian.cn</a>
 * @since 2025-10-21 14:39
 */

@Data
public class LogModel {
    private String id;
    private String entityId;
    private LocalDateTime logTime;
    private String operator;
    private String entity;
    private String type;
    private String remark;
    private List<LogItem> items;
}
