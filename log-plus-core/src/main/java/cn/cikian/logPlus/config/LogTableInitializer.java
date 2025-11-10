package cn.cikian.logPlus.config;


import cn.cikian.logPlus.utils.CP;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.Statement;

/**
 * @author Cikian
 * @version 1.0
 * @implNote
 * @see <a href="https://www.cikian.cn">https://www.cikian.cn</a>
 * @since 2025-10-21 11:25
 */
public class LogTableInitializer implements ApplicationRunner {
    private static final Logger logger = LoggerFactory.getLogger(LogTableInitializer.class);

    @Autowired
    private DataSource dataSource;

    @Autowired
    private LogPlusProperties properties;


    @Override
    public void run(ApplicationArguments args) throws Exception {
        if (properties.isBanner()) {
            this.banner();
        }
        logger.info("[LogPlus]:  初始化...");
        if (properties.isAutoCreateTables()) {
            initializeTables();
        }
    }

    public void initializeTables() {
        String mainTableName = properties.getTablePrefix() + "log";
        String itemTableName = properties.getTablePrefix() + "log_item";


        try (Connection conn = dataSource.getConnection();
             Statement stmt = conn.createStatement()) {
            CP.printInfo("[LogPlus]: ", "数据库连接成功，开始检查...");

            if (!tableExists(conn, mainTableName)) {
                CP.printWarning("[LogPlus]: ", "日志主表" + mainTableName + "不存在，开始创建...");
                stmt.execute(getMainTableSql(mainTableName));
                CP.printOk("[LogPlus]: ", "日志主表" + mainTableName + "创建成功");
            }

            if (!tableExists(conn, itemTableName)) {
                CP.printWarning("[LogPlus]: ", "表" + mainTableName + "不存在，开始创建...");
                stmt.execute(getItemTableSql(itemTableName));
                CP.printOk("[LogPlus]: ", "表" + itemTableName + "创建成功");
            }
            CP.printOk("[LogPlus]:", "初始化成功！系统正在启动...");
        } catch (Exception e) {
            logger.error("表初始化失败", e);
        }
    }

    private String getMainTableSql(String tableName) {
        return "create table " + tableName +
                "(" +
                "    id        varchar(128)                       not null" +
                "        primary key," +
                "    entity_id varchar(100)                       null comment '实体ID'," +
                "    log_time  datetime default CURRENT_TIMESTAMP not null comment '时间'," +
                "    operator  varchar(2000)                       null comment '操作人'," +
                "    entity    varchar(1000)                      null comment '实体类名'," +
                "    type      varchar(20)                        null comment '操作类型'," +
                "    remark    varchar(1000)                      null comment '备注'" +
                ")" +
                "    comment 'LogPlus日志主表' engine = InnoDB" +
                "                              collate = utf8mb4_bin;";
    }

    private String getItemTableSql(String tableName) {
        return "create table " + tableName +
                "(" +
                "    id               varchar(128)  not null" +
                "        primary key," +
                "    main_id          varchar(50)   null comment '主表id'," +
                "    log_obj          varchar(255)  null comment '日志对象'," +
                "    log_property     varchar(1000) null comment '对象属性'," +
                "    before_operation varchar(2000) null comment '操作前的值'," +
                "    after_operation  varchar(2000) null comment '操作后的值'," +
                "    remark           varchar(1000) null comment '备注'" +
                ")" +
                "    comment 'LogPlus日志项' engine = InnoDB" +
                "                            collate = utf8mb4_bin;";
    }

    private boolean tableExists(Connection conn, String tableName) {
        try {
            DatabaseMetaData metaData = conn.getMetaData();
            ResultSet rs = metaData.getTables(null, null, tableName, new String[]{"TABLE"});
            boolean exists = rs.next();
            rs.close();
            CP.printOk("[LogPlus]: " + tableName + "表存在");
            return exists;
        } catch (Exception e) {
            return false;
        }
    }

    private void banner() {
        System.out.println("---------------------------------------------------------------------------");
        System.out.println("");
        System.out.println(" ___       ________  ________  ________  ___       ___  ___  ________      ");
        System.out.println("|\\  \\     |\\   __  \\|\\   ____\\|\\   __  \\|\\  \\     |\\  \\|\\  \\|\\   ____\\     ");
        System.out.println("\\ \\  \\    \\ \\  \\|\\  \\ \\  \\___|\\ \\  \\|\\  \\ \\  \\    \\ \\  \\\\\\  \\ \\  \\___|_    ");
        System.out.println(" \\ \\  \\    \\ \\  \\\\\\  \\ \\  \\  __\\ \\   ____\\ \\  \\    \\ \\  \\\\\\  \\ \\_____  \\   ");
        System.out.println("  \\ \\  \\____\\ \\  \\\\\\  \\ \\  \\|\\  \\ \\  \\___|\\ \\  \\____\\ \\  \\\\\\  \\|____|\\  \\  ");
        System.out.println("   \\ \\_______\\ \\_______\\ \\_______\\ \\__\\    \\ \\_______\\ \\_______\\____\\_\\  \\ ");
        System.out.println("    \\|_______|\\|_______|\\|_______|\\|__|     \\|_______|\\|_______|\\_________\\");
        System.out.println("                                                               \\|_________|");
        System.out.println("");
        System.out.println("- - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -");
        System.out.println("         https://www.cikian.cn                Powered by Cikian");
        System.out.println("---------------------------------------------------------------------------");
    }


}
