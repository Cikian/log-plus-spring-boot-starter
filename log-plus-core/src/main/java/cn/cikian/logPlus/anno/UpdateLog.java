package cn.cikian.logPlus.anno;

import java.lang.annotation.*;

/**
 * @author Cikian
 * @version 0.5.21
 * @implNote
 * @see <a href="https://www.cikian.cn">https://www.cikian.cn</a>
 * @since 2025-10-10 17:29
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface UpdateLog {
    /**
     * 默认属性 - 指定要记录的实体类（用于单参数简洁写法）
     */
    Class<?> value() default Void.class;

    /**
     * 详细属性 - 指定要记录的实体类（用于双参数明确写法）
     */
    Class<?> entityClass() default Void.class;

    /**
     * 可选参数 - 指定ID参数名称
     */
    String idParam() default "";

    boolean needRequest() default true;
}