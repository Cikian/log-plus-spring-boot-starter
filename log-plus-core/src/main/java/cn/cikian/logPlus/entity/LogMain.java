package cn.cikian.logPlus.entity;


import lombok.Data;

import java.time.LocalDateTime;

/**
 * @author Cikian
 * @version 1.0
 * @implNote
 * @see <a href="https://www.cikian.cn">https://www.cikian.cn</a>
 * @since 2025-10-20 14:27
 */
@Data
public class LogMain {
    private String id;
    private String entityId;
    private LocalDateTime logTime;
    private String operator;
    private String entity;
    private String type;
    private String remark;
}
