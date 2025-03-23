package com.apexcode.common.core.constants;

/**
 * 缓存常量，用于管理缓存有效期、刷新时间和键前缀。
 */
public class CacheConstants {
    //-------------------------------------------------------------------------
    // 通用缓存设置
    //-------------------------------------------------------------------------
    /**
     * 默认缓存有效期，单位分钟（720分钟 = 12小时）。
     */
    public final static long EXPIRATION = 720;

    /**
     * 默认缓存刷新间隔，单位分钟（120分钟 = 2小时）。
     */
    public final static long REFRESH_TIME = 120;

    /**
     * 列表操作的默认起始索引（基于0）。
     */
    public final static long DEFAULT_START = 0;

    /**
     * 列表操作的默认结束索引（-1表示最后一个元素）。
     */
    public final static long DEFAULT_END = -1;

    //-------------------------------------------------------------------------
    // 认证缓存 (前缀: login_tokens:)
    //-------------------------------------------------------------------------
    /**
     * 登录令牌缓存键前缀，用于存储认证令牌。
     */
    public final static String LOGIN_TOKEN_KEY = "login_tokens:";

    //-------------------------------------------------------------------------
    // 竞赛相关缓存 (前缀: e:)
    //-------------------------------------------------------------------------
    /**
     * 竞赛详情缓存键（例如，特定竞赛的元数据）。
     */
    public final static String EXAM_DETAIL = "e:d";

    /**
     * 未开始竞赛列表的缓存键。
     */
    public final static String EXAM_NOT_STARTED_LIST = "e:t:l";

    /**
     * 历史（已完成）竞赛列表的缓存键。
     */
    public final static String EXAM_HISTORY_LIST = "e:h:l";

    /**
     * 用户关联的竞赛列表前缀。
     */
    public final static String EXAM_USER_LIST = "e:u:l:";

    /**
     * 特定竞赛下题目列表的前缀。
     */
    public final static String EXAM_QUESTION_LIST = "e:q:l:";

    /**
     * 特定竞赛中用户排名列表的前缀。
     */
    public final static String EXAM_RANK_LIST = "e:r:l:";

    /**
     * 未完成竞赛列表的缓存键。
     */
    public final static String EXAM_UNFINISHED_LIST = "e:t:l";

    //-------------------------------------------------------------------------
    // 题目相关缓存 (前缀: q:)
    //-------------------------------------------------------------------------
    /**
     * 题目详情缓存键（例如，特定题目的元数据）。
     */
    public final static String QUESTION_DETAIL = "q:d";

    /**
     * 按创建时间排序的题目列表缓存键。
     */
    public final static String QUESTION_TIME_LIST = "q:t:l";

    /**
     * 按难度级别映射的题目列表前缀。
     */
    public final static String QUESTION_DIFF_LIST = "q:d:l:";

    /**
     * 热门或趋势题目列表的缓存键。
     */
    public final static String QUESTION_HOT_LIST = "q:h:l";

    /**
     * 通用题目列表的缓存键。
     čš

     public static final String QUESTION_LIST = "q:l";

     /**
     * 热门题目列表的缓存键（与 QUESTION_HOT_LIST 重复，建议合并）。
     */
    public static final String QUESTION_HOST_LIST = "q:h:l";

    //-------------------------------------------------------------------------
    // 用户相关缓存 (前缀: u:)
    //-------------------------------------------------------------------------
    /**
     * 用户详情缓存键（例如，用户个人资料信息）。
     */
    public final static String USER_KEY = "u:d";

    /**
     * 用户详细信息的前缀（与 USER_KEY 类似，建议合并）。
     */
    public final static String USER_DETAIL = "u:d:";

    /**
     * 特定用户关联的竞赛列表前缀。
     */
    public final static String USER_EXAM_LIST = "u:e:l:";

    /**
     * 特定用户关联的消息列表前缀。
     */
    public final static String USER_MESSAGE_LIST = "u:m:l:";

    /**
     * 用户文件上传次数的缓存键。
     */
    public static final String USER_UPLOAD_TIMES_KEY = "u:u:t";

    /**
     * 用户消息读取状态的缓存键。
     */
    public final static String USER_MESSAGE_READ_STATUS = "u:m:r:t";

    /**
     * 用户相关缓存的过期时间，单位分钟（10分钟）。
     */
    public final static long USER_EXP = 10;

    //-------------------------------------------------------------------------
    // 消息相关缓存 (前缀: m:)
    //-------------------------------------------------------------------------
    /**
     * 消息详情缓存键（例如，特定消息的内容）。
     */
    public final static String MESSAGE_DETAIL = "m:d";

    //-------------------------------------------------------------------------
    // 手机验证码相关缓存 (前缀: p:, t:, c:)
    //-------------------------------------------------------------------------
    /**
     * 手机验证码缓存前缀（例如，存储实际验证码）。
     */
    public static final String PHONE_CODE_KEY = "p:c:";

    /**
     * 验证码生成时间戳的前缀。
     */
    public final static String CODE_TIME_KEY = "c:t:";

    /**
     * 短信验证码发送次数的前缀。
     */
    public static final String PHONE_CODE_TIMES_KEY = "t:l:";

    /**
     * 需要发送短信验证码的电话号码集合的缓存键。
     */
    public static final String PHONE_CODE_USER_SET_KET = "t:p:a";
}