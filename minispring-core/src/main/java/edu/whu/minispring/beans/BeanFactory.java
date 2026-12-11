package edu.whu.minispring.beans;

/** 按名称或类型查找已注册的 Bean，返回容器对外提供的实例。 */
public interface BeanFactory {
    Object getBean(String name);

    <T> T getBean(Class<T> requiredType);
}
