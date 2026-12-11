package edu.whu.minispring.beans;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import edu.whu.minispring.exception.BeanException;

/** 按注册顺序保存 Bean 定义。 */
public final class BeanDefinitionRegistry {
    private final Map<String, BeanDefinition> definitions = new LinkedHashMap<>();

    public void register(BeanDefinition definition) {
        String name = definition.name();
        if (definitions.putIfAbsent(name, definition) != null) {
            throw new BeanException("A bean named '" + name + "' is already registered");
        }
    }

    public BeanDefinition getByName(String name) {
        BeanDefinition definition = definitions.get(name);
        if (definition == null) {
            throw new BeanException("No bean named '" + name + "' is registered");
        }
        return definition;
    }

    public List<BeanDefinition> findAssignableTo(Class<?> requiredType) {
        return definitions.values().stream()
                .filter(definition -> requiredType.isAssignableFrom(definition.implClass()))
                .toList();
    }

    void clear() {
        definitions.clear();
    }
}
