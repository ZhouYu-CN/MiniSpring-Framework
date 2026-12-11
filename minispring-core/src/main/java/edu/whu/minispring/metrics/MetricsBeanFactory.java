package edu.whu.minispring.metrics;

import java.util.Objects;
import java.util.function.Supplier;

import edu.whu.minispring.beans.BeanFactory;

/**
 * 每个上下文创建一个装饰器，供两种对外查找共用。内部解析依赖时仍使用原工厂。
 * 
 * <pre>{@code
 * MetricsBeanFactory external = new MetricsBeanFactory(defaultBeanFactory);
 * Object service = external.getBean("venueService");
 * BeanAccessStats stats = external.getBeanAccessStats();
 * }</pre>
 */
public final class MetricsBeanFactory implements BeanFactory {
    private final BeanFactory delegate;
    private long successfulRequests;
    private long failedRequests;

    public MetricsBeanFactory(BeanFactory delegate) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
    }

    @Override
    public Object getBean(String name) {
        return recordRequest(() -> delegate.getBean(name));
    }

    @Override
    public <T> T getBean(Class<T> requiredType) {
        return recordRequest(() -> delegate.getBean(requiredType));
    }

    private <T> T recordRequest(Supplier<T> lookup) {
        try {
            T result = lookup.get();
            successfulRequests++;
            return result;
        } catch (RuntimeException | Error failure) {
            failedRequests++;
            throw failure;
        }
    }

    public BeanAccessStats getBeanAccessStats() {
        return new BeanAccessStats(successfulRequests + failedRequests, successfulRequests, failedRequests);
    }
}
