package edu.whu.minispring.beans;

/** 同时保存生命周期回调使用的原始目标与调用方取得的对外引用。 */
public record BeanInstance(Object target, Object exposed) {
}
