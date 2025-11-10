package cn.cikian.logPlus.config;


import cn.cikian.logPlus.api.LogPlusApi;
import cn.cikian.logPlus.api.impl.LogPlusApiImpl;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

import javax.sql.DataSource;

/**
 * @author Cikian
 * @version 1.0
 * @implNote
 * @see <a href="https://www.cikian.cn">https://www.cikian.cn</a>
 * @since 2025-10-21 11:23
 */
@Configuration
@ConditionalOnClass(DataSource.class)
@EnableConfigurationProperties(LogPlusProperties.class)
@ConditionalOnProperty(prefix = "log-plus", name = "enabled", havingValue = "true", matchIfMissing = true)
@Import({LogTableInitializer.class, LogPlusAspectConfiguration.class})
public class LogPlusAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public LogTableInitializer logTableInitializer() {
        return new LogTableInitializer();
    }

    @Bean
    public LogPlusApi logPlusApi() {
        return new LogPlusApiImpl();
    }
}
