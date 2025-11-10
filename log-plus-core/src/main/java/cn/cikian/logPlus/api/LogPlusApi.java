package cn.cikian.logPlus.api;


import cn.cikian.logPlus.entity.dto.LogModel;

import java.util.List;

/**
 * @author Cikian
 * @version 1.0
 * @implNote
 * @see <a href="https://www.cikian.cn">https://www.cikian.cn</a>
 * @since 2025-10-21 14:36
 */
public interface LogPlusApi {
    /**
     * 根据日志ID查询日志详情
     * @param logId 日志唯一ID
     * @return 日志内容
     */
    LogModel getLogById(String logId);

    /**
     * 根据对象ID查询日志列表
     * @param objId 对象Id
     * @return 日志内容
     */
    List<LogModel> getLogList(String objId);
}
