package edu.whu.minispring.scope;

import edu.whu.minispring.beans.BeanInstance;

import java.util.function.Supplier;

/** 每次获取都创建新实例。 */
public final class PrototypeScope implements Scope {
    @Override
    public BeanInstance get(String name, Supplier<BeanInstance> creator) {
        return creator.get();
    }
}
