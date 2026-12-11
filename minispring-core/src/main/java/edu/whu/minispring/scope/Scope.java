package edu.whu.minispring.scope;

import edu.whu.minispring.beans.BeanInstance;

import java.util.function.Supplier;

/** 根据作用域规则获取 Bean 实例。 */
public interface Scope {
    BeanInstance get(String name, Supplier<BeanInstance> creator);
}
