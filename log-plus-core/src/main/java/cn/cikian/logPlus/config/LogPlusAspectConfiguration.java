package cn.cikian.logPlus.config;


import cn.cikian.logPlus.aspect.UpdateLogAspect;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;

/**
 * @author Cikian
 * @version 1.0
 * @implNote
 * @see <a href="https://www.cikian.cn">https://www.cikian.cn</a>
 * @since 2025-10-21 11:24
 */

@Configuration
public class LogPlusAspectConfiguration {
    @Bean
    @ConditionalOnMissingBean
    public UpdateLogAspect updateLogAspect(DataSource dataSource, ObjectMapper objectMapper) {
        UpdateLogAspect aspect = new UpdateLogAspect();
        aspect.setDataSource(dataSource);
        aspect.setObjectMapper(objectMapper);
        return aspect;
    }
}
