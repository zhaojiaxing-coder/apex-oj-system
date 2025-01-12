package com.apexcode.gateway.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.List;

@Configuration
@RefreshScope
@ConfigurationProperties(prefix = "security.ignore")
public class IgnoreWhiteProperties {

    /**
     * 放行白名单配置，网关不校验此处的白名单
     */
    private List<String> whites = new ArrayList<>();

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
