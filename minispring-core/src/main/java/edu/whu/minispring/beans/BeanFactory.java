package edu.whu.minispring.beans;

/** Provides lookup of a registered bean's exposed instance. */
public interface BeanFactory {
    Object getBean(String name);

    <T> T getBean(Class<T> requiredType);
}
