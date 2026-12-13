package com.apexcode.judge.sandbox.config;

import java.net.URI;

/** 防止把未加密 Docker Remote API 指向公网或内网任意地址。 */
public final class DockerHostPolicy {

    private DockerHostPolicy() {
    }

    public static void validate(String dockerHost) {
        if (dockerHost == null || dockerHost.isBlank()) {
            throw new IllegalArgumentException("sandbox.docker.host 不能为空");
        }
        if (dockerHost.startsWith("unix://")) {
            return;
        }
        URI uri = URI.create(dockerHost);
        if (!"tcp".equalsIgnoreCase(uri.getScheme())) {
            throw new IllegalArgumentException("只支持 unix:// 或受限的 tcp:// Docker 地址");
        }
        String host = uri.getHost();
        if (!("localhost".equalsIgnoreCase(host) || "127.0.0.1".equals(host) || "::1".equals(host))) {
            throw new IllegalArgumentException("Docker Remote API 必须绑定本机回环地址或使用 unix socket");
        }
    }
}
