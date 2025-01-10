package com.apexcode.gateway;

import cn.hutool.core.util.StrUtil;

import com.alibaba.fastjson2.JSON;
import com.apexcode.common.core.constants.CacheConstants;
import com.apexcode.common.core.constants.HttpConstants;
import com.apexcode.common.core.domain.R;
import com.apexcode.common.core.enums.ResultCode;
import com.apexcode.common.core.enums.UserIdentity;
import com.apexcode.common.redis.service.RedisService;
import com.apexcode.common.security.domain.LoginUser;
import com.apexcode.common.security.utils.JwtUtils;
import io.jsonwebtoken.Claims;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.List;

@Slf4j
@Component
public class AuthFilter implements GlobalFilter, Ordered {

    // 排除过滤的 URI 白名单地址，在 nacos 自行添加
    @Autowired
    private IgnoreWhiteProperties ignoreWhite;

    @Value("${jwt.secret}")
    private String secret;

    @Autowired
    private RedisService redisService;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String url = request.getURI().getPath();

        // 跳过不需要验证的路径
        if (matches(url, ignoreWhite.getWhites())) {
            return chain.filter(exchange);
        }

        // 从 http 请求头中获取 token
        String token = getToken(request);
        if (StrUtil.isEmpty(token)) {
            return unauthorizedResponse(exchange, "令牌不能为空");
        }

        Claims claims;
        try {
            // 获取令牌中信息，解析 payload 中信息
            claims = JwtUtils.parseToken(token, secret);
            if (claims == null) {
                return unauthorizedResponse(exchange, "令牌已过期或验证不正确！");
            }
        } catch (Exception e) {
            return unauthorizedResponse(exchange, "令牌已过期或验证不正确！");
        }

        // 从 JWT 中获取 userKey
        String userKey = JwtUtils.getUserKey(claims);

        // 判断 Redis 中是否存在对应的登录状态
        boolean isLogin = redisService.hasKey(getTokenKey(userKey));
        if (!isLogin) {
            return unauthorizedResponse(exchange, "登录状态已过期");
        }

        // 判断 JWT 中的信息是否完整
        String userid = JwtUtils.getUserId(claims);
        if (StrUtil.isEmpty(userid)) {
            return unauthorizedResponse(exchange, "令牌验证失败");
        }

        // 获取 Redis 中存储的用户信息
        LoginUser user = redisService.getCacheObject(getTokenKey(userKey), LoginUser.class);

        // 校验路径权限
        if (url.contains(HttpConstants.SYSTEM_URL_PREFIX) &&
            !UserIdentity.ADMIN.getValue().equals(user.getIdentity())) {
            return unauthorizedResponse(exchange, "令牌验证失败");
        }
        if (url.contains(HttpConstants.FRIEND_URL_PREFIX) &&
            !UserIdentity.ORDINARY.getValue().equals(user.getIdentity())) {
            return unauthorizedResponse(exchange, "令牌验证失败");
        }

        // 正常请求，继续执行过滤链
        return chain.filter(exchange);
    }

    /**
     * 查找指定 url 是否匹配指定匹配规则链表中的任意一个字符串
     *
     * @param url         指定 url
     * @param patternList 需要检查的匹配规则链表
     * @return 是否匹配
     */
    private boolean matches(String url, List<String> patternList) {
        if (StrUtil.isEmpty(url) || CollectionUtils.isEmpty(patternList)) {
            return false;
        }
        for (String pattern : patternList) {
            if (isMatch(pattern, url)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 判断 url 是否与规则匹配
     * 匹配规则中：
     * - ? 表示单个字符;
     * - * 表示一层路径内的任意字符串，不可跨层级;
     * - ** 表示任意层路径;
     *
     * @param pattern 匹配规则
     * @param url     需要匹配的 url
     * @return 是否匹配
     */
    private boolean isMatch(String pattern, String url) {
        AntPathMatcher matcher = new AntPathMatcher();
        return matcher.match(pattern, url);
    }

    /**
     * 获取缓存 key
     *
     * @param token 用户 key
     * @return 拼接后的缓存 key
     */
    private String getTokenKey(String token) {
        return CacheConstants.LOGIN_TOKEN_KEY + token;
    }

    /**
     * 从请求头中获取请求 token
     *
     * @param request HTTP 请求
     * @return Token 字符串
     */
    private String getToken(ServerHttpRequest request) {
        String token = request.getHeaders().getFirst(HttpConstants.AUTHENTICATION);
        // 如果前端设置了令牌前缀，则裁剪掉前缀
        if (StrUtil.isNotEmpty(token) && token.startsWith(HttpConstants.PREFIX)) {
            token = token.replaceFirst(HttpConstants.PREFIX, StrUtil.EMPTY);
        }
        return token;
    }

    /**
     * 返回未授权的响应
     *
     * @param exchange ServerWebExchange
     * @param msg      错误信息
     * @return Mono<Void>
     */
    private Mono<Void> unauthorizedResponse(ServerWebExchange exchange, String msg) {
        log.error("[鉴权异常处理]请求路径: {}", exchange.getRequest().getPath());
        return webFluxResponseWriter(exchange.getResponse(), msg, ResultCode.FAILED_UNAUTHORIZED.getCode());
    }

    /**
     * 拼装 WebFlux 模型响应
     *
     * @param response ServerHttpResponse
     * @param msg      响应消息
     * @param code     响应状态码
     * @return Mono<Void>
     */
    private Mono<Void> webFluxResponseWriter(ServerHttpResponse response, String msg, int code) {
        response.setStatusCode(HttpStatus.OK);
        response.getHeaders().add(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE);
        R<?> result = R.fail(code, msg);
        DataBuffer dataBuffer = response.bufferFactory().wrap(JSON.toJSONString(result).getBytes());
        return response.writeWith(Mono.just(dataBuffer));
    }

    @Override
    public int getOrder() {
        return -200; // 值越小 越先被执行
    }

    public static void main(String[] args) {
        AuthFilter authFilter = new AuthFilter();
        // 测试匹配规则

        // 测试 `?`
        String pattern = "/sys/?bc";
        System.out.println(authFilter.isMatch(pattern, "/sys/abc"));  // true
        System.out.println(authFilter.isMatch(pattern, "/sys/cbc"));  // true
        System.out.println(authFilter.isMatch(pattern, "/sys/acbc")); // false
        System.out.println(authFilter.isMatch(pattern, "/sdsa/abc")); // false
        System.out.println(authFilter.isMatch(pattern, "/sys/abcw")); // false

        // 测试 `*`
        pattern = "/sys/*/bc";
        System.out.println(authFilter.isMatch(pattern, "/sys/a/bc"));       // true
        System.out.println(authFilter.isMatch(pattern, "/sys/sdasd/bc"));  // false
        System.out.println(authFilter.isMatch(pattern, "/sys/a/b/bc"));    // false

        // 测试 `**`
        pattern = "/sys/**/bc";
        System.out.println(authFilter.isMatch(pattern, "/sys/a/bc"));                // true
        System.out.println(authFilter.isMatch(pattern, "/sys/sdasd/bc"));           // true
        System.out.println(authFilter.isMatch(pattern, "/sys/a/b/bc"));             // true
        System.out.println(authFilter.isMatch(pattern, "/sys/a/b/s/23/bc"));        // true
        System.out.println(authFilter.isMatch(pattern, "/a/b/s/23/432/fdsf/bc"));   // false
    }
}
