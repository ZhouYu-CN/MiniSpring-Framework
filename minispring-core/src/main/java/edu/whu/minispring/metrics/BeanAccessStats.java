package edu.whu.minispring.metrics;

/**
 * 容器对外提供的 {@code getBean} 请求统计快照。快照不可变，统计范围仅包括外部请求，
 * 不含容器内部解析依赖时的查找。
 */
public record BeanAccessStats(
        long totalRequests,
        long successfulRequests,
        long failedRequests) {
}
