package edu.whu.minispring.aop;

import java.lang.reflect.Method;

/** 保存一次代理调用的目标对象、参数及当前在拦截器链中的位置。 */
public interface MethodInvocation {
    /** 返回代理所包装的原始目标对象。 */
    Object getTarget();

    /**
     * 返回与本次调用的接口方法对应的实现类方法。
     */
    Method getMethod();

    /** 返回本次调用传入的实参数组。 */
    Object[] getArguments();

    /**
     * 调用下一个拦截器，到达链尾时调用目标方法。
     */
    Object proceed() throws Throwable;
}
