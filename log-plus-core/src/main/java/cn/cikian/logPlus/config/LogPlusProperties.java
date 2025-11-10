package cn.cikian.logPlus.config;


import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @author Cikian
 * @version 1.0
 * @implNote
 * @see <a href="https://www.cikian.cn">https://www.cikian.cn</a>
 * @since 2025-10-21 11:22
 */

@Data
@ConfigurationProperties(prefix = "log-plus")
public class LogPlusProperties {

    /**
     * 是否启用日志记录
     */
    private boolean enabled = true;

    /**
     * 是否自动创建表
     */
    private boolean autoCreateTables = true;

    /**
     * 是否显示banner
     */
    private boolean banner = true;

    /**
     * 表前缀
     */
    private String tablePrefix = "lp_";

    /**
     * 操作人获取策略
     */
    private OperatorStrategy operatorStrategy = OperatorStrategy.REQUEST;

    public enum OperatorStrategy {
        // 从请求中获取
        REQUEST,
        // 从安全上下文中获取
        SECURITY_CONTEXT,
        // 固定值
        FIXED
    }

}
