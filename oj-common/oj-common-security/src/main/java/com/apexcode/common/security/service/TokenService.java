package com.apexcode.common.security.service;


import cn.hutool.core.lang.UUID;

import com.apexcode.common.core.constants.CacheConstants;
import com.apexcode.common.core.constants.JwtConstants;
import com.apexcode.common.core.utils.JwtUtils;
import com.apexcode.common.redis.service.RedisService;
import com.apexcode.common.core.domain.LoginUser;
import io.jsonwebtoken.Claims;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * token验证处理
 */
@Component
@Slf4j
public class TokenService {

    @Autowired
    private RedisService redisService;

    protected static final long MILLIS_SECOND = 1000;

    protected static final long MILLIS_MINUTE = 60 * MILLIS_SECOND;

    private final static long expireTime = CacheConstants.EXPIRATION;

    private final static String ACCESS_TOKEN = CacheConstants.LOGIN_TOKEN_KEY;

//    private final static Long MILLIS_MINUTE_TEN = CacheConstants.REFRESH_TIME * MILLIS_MINUTE;

    /**
     * 创建令牌
     */
    public String createToken(Long userId, String secret, Integer identity) {
        Map<String, Object> claims = new HashMap<>();
        String userKey = UUID.fastUUID().toString();
        claims.put(JwtConstants.LOGIN_USER_ID, userId);
        claims.put(JwtConstants.LOGIN_USER_KEY, userKey);
        String token = JwtUtils.createToken(claims, secret);

        // 身份认证具体还要存储那些信息 redis 表明用户身份字段 identity 1 表示普通用户 2 表示管理员用户
        // key 必须保证唯一
        // 使用什么样的数据结构 String key value
        String key = getTokenKey(userKey);
        LoginUser loginUser = new LoginUser();
        loginUser.setIdentity(identity);
        redisService.setCacheObject(key, loginUser, CacheConstants.EXPIRATION, TimeUnit.MINUTES);

        return token;
    }

    public void extendToken(String token, String secret) {
        Claims claims;
        try {
            claims = JwtUtils.parseToken(token, secret); // 获取令牌中的信息，解析payload中的信息，存储着用户唯一标识信息
            if (claims == null) {
                log.error("解析token: {}, 出现异常", token);
                return;
            }
        } catch (Exception e) {
            log.error("解析token: {}, 出现异常", token, e);
            return;
        }
        String userKey = JwtUtils.getUserKey(claims); // 获取jwt中的key
        String tokenkey = getTokenKey(userKey);

//        延长过期时间
        Long expire = redisService.getExpire(tokenkey, TimeUnit.MINUTES);
        if (expire != null && expire < CacheConstants.REFRESH_TIME){
            redisService.expire(tokenkey,CacheConstants.EXPIRATION,TimeUnit.MINUTES);
        }

    }

//    /**
//     * 获取用户身份信息
//     *
//     * @return 用户信息
//     */
//    public LoginUser getLoginUser() {
//        return getLoginUser(ServletUtils.getRequest());
//    }
//
//    /**
//     * 获取用户身份信息
//     *
//     * @return 用户信息
//     */
//    public LoginUser getLoginUser(HttpServletRequest request) {
//        // 获取请求携带的令牌
//        String token = SecurityUtils.getToken(request);
//        return getLoginUser(token);
//    }
//
//    /**
//     * 获取用户身份信息
//     *
//     * @return 用户信息
//     */
//    public LoginUser getLoginUser(String token) {
//        try {
//            if (StringUtils.isNotEmpty(token)) {
//                String userKey = JwtUtils.getUserKey(token);
//                return redisService.getCacheObject(getTokenKey(userKey), LoginUser.class);
//            }
//        } catch (Exception e) {
//            log.error("获取用户信息异常'{}'", e.getMessage());
//        }
//        return null;
//    }
//
//    /**
//     * 设置用户身份信息
//     */
//    public void setLoginUser(LoginUser loginUser) {
//        if (StringUtils.isNotNull(loginUser) && StringUtils.isNotEmpty(loginUser.getToken())) {
//            refreshToken(loginUser);
//        }
//    }
//
//    /**
//     * 删除用户缓存信息
//     */
//    public void delLoginUser(String token) {
//        if (StringUtils.isNotEmpty(token)) {
//            String userkey = JwtUtils.getUserKey(token);
//            redisService.deleteObject(getTokenKey(userkey));
//        }
//    }
//
//    /**
//     * 验证令牌有效期，相差不足120分钟，自动刷新缓存
//     *
//     * @param loginUser
//     */
//    public void verifyToken(LoginUser loginUser) {
//        long expireTime = loginUser.getExpireTime();
//        long currentTime = System.currentTimeMillis();
//        if (expireTime - currentTime <= MILLIS_MINUTE_TEN) {
//            refreshToken(loginUser);
//        }
//    }
//
//    /**
//     * 刷新令牌有效期
//     *
//     * @param loginUser 登录信息
//     */
//    public void refreshToken(LoginUser loginUser) {
//        loginUser.setLoginTime(System.currentTimeMillis());
//        loginUser.setExpireTime(loginUser.getLoginTime() + expireTime * MILLIS_MINUTE);
//        // 根据uuid将loginUser缓存
//        String userKey = getTokenKey(loginUser.getToken());
//        redisService.setCacheObject(userKey, loginUser, expireTime, TimeUnit.MINUTES);
//    }
//
//    public boolean refreshLoginUser(LoginUser loginUser) {
//        String userKey = getTokenKey(loginUser.getToken());
//        redisService.setCacheObject(userKey, loginUser);
//        return true;
//    }

    private String getTokenKey(String token) {
        return ACCESS_TOKEN + token;
    }

//    public static void main(String[] args) {
//        System.out.println(UUID.fastUUID().toString());
//    }
}