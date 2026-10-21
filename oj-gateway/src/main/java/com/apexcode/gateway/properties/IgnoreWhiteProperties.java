package com.apexcode.gateway.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Configuration
@RefreshScope
@ConfigurationProperties(prefix = "security.ignore")
public class IgnoreWhiteProperties {

    /**
     * 放行白名单配置，网关不校验此处的白名单。
     * 默认值保证登录链路可用，Nacos 中 security.ignore.whites 可覆盖。
     */
    private List<String> whites = new ArrayList<>(Arrays.asList(
            "/system/sysUser/login",
            "/friend/user/sendCode",
            "/friend/user/code/login",
            "/friend/exam/semiLogin/**"
    ));

    /**
     * 获取白名单列表
     *
     * @return 白名单列表
     */
    public List<String> getWhites() {
        return whites;
    }

    /**
     * 设置白名单列表
     *
     * @param whites 白名单列表
     */
    public void setWhites(List<String> whites) {
        this.whites = whites;
    }
}
