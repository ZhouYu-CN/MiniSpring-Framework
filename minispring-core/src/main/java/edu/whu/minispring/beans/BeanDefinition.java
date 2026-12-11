package edu.whu.minispring.beans;

import edu.whu.minispring.scope.ScopeType;

/** 记录 Bean 的注册名称、实现类和作用域，供容器创建和管理实例。 */
public record BeanDefinition(String name, Class<?> implClass, ScopeType scope) {
}
