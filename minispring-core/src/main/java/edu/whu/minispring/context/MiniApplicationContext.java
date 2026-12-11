package edu.whu.minispring.context;

import edu.whu.minispring.aop.JdkProxyFactory;
import edu.whu.minispring.aop.ProxyFactory;
import edu.whu.minispring.beans.BeanDefinitionRegistry;
import edu.whu.minispring.beans.DefaultBeanFactory;
import edu.whu.minispring.metrics.BeanAccessStats;
import edu.whu.minispring.metrics.MetricsBeanFactory;
import edu.whu.minispring.scope.ScopeType;

/** 对外提供 Bean 注册、获取、容器生命周期和访问统计。 */
public final class MiniApplicationContext implements AutoCloseable {
    private final DefaultBeanFactory beanFactory;
    private final MetricsBeanFactory metricsBeanFactory;

    public MiniApplicationContext() {
        this(new JdkProxyFactory());
    }

    public MiniApplicationContext(ProxyFactory proxyFactory) {
        beanFactory = new DefaultBeanFactory(new BeanDefinitionRegistry(), proxyFactory);
        metricsBeanFactory = new MetricsBeanFactory(beanFactory);
    }

    public void register(String name, Class<?> implClass, ScopeType scope) {
        beanFactory.register(name, implClass, scope);
    }

    public void start() {
        beanFactory.start();
    }

    public Object getBean(String name) {
        return metricsBeanFactory.getBean(name);
    }

    public <T> T getBean(Class<T> requiredType) {
        return metricsBeanFactory.getBean(requiredType);
    }

    public BeanAccessStats getBeanAccessStats() {
        return metricsBeanFactory.getBeanAccessStats();
    }

    @Override
    public void close() {
        beanFactory.close();
    }
}
