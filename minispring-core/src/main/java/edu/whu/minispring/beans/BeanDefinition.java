package edu.whu.minispring.beans;

import edu.whu.minispring.scope.ScopeType;

/** Metadata for creating and managing a registered bean. */
public record BeanDefinition(String name, Class<?> implClass, ScopeType scope) {
}
