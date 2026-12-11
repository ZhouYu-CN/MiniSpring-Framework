package edu.whu.minispring.scope;

import edu.whu.minispring.beans.BeanInstance;

import java.util.LinkedHashMap;
import java.util.SequencedMap;
import java.util.function.Supplier;

/** 按名称复用已成功创建的单例。 */
public final class SingletonScope implements Scope {
    private SequencedMap<String, BeanInstance> instances = new LinkedHashMap<>();

    @Override
    public BeanInstance get(String name, Supplier<BeanInstance> creator) {
        BeanInstance instance = instances.get(name);
        if (instance == null) {
            // 创建器可能先创建其他单例，当前单例完成后才写入缓存。
            instance = creator.get();
            instances.put(name, instance);
        }
        return instance;
    }

    /** 按创建完成顺序移出全部缓存项。 */
    public SequencedMap<String, BeanInstance> drain() {
        SequencedMap<String, BeanInstance> drained = instances;
        instances = new LinkedHashMap<>();
        return drained;
    }
}
