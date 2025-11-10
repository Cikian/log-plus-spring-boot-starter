package cn.cikian.logPlus.entity;


import lombok.Data;

/**
 * @author Cikian
 * @version 1.0
 * @implNote
 * @see <a href="https://www.cikian.cn">https://www.cikian.cn</a>
 * @since 2025-10-20 14:27
 */
@Data
public class LogItem {
    private String id;
    private String mainId;
    private String logObj;
    private String logProperty;
    private String beforeOperation;
    private String afterOperation;
    private String remark;
}
