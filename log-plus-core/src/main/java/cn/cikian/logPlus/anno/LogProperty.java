package cn.cikian.logPlus.anno;

import java.lang.annotation.*;

/**
 * 标记属性的别名
 *
 * @author Cikian
 * @version 0.5.21
 * @implNote
 * @see <a href="https://www.cikian.cn">https://www.cikian.cn</a>
 * @since 2025-10-10 17:29
 */
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface LogProperty {
    // 属性中文名称
    String value();
}