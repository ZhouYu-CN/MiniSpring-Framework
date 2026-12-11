package edu.whu.minispring.aop;

/**
 * 目标对象初始化完成后，决定容器向调用方提供哪个对象。
 */
@FunctionalInterface
public interface ProxyFactory {
    /**
     * 需要监控时返回接口代理，否则返回原始目标对象。
     */
    Object createProxyIfNecessary(Object target);
}
