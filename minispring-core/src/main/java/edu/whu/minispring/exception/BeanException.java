package edu.whu.minispring.exception;

/** 表示容器操作失败，可保留引发错误的原始异常。 */
public class BeanException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public BeanException(String message) {
        super(message);
    }

    public BeanException(String message, Throwable cause) {
        super(message, cause);
    }
}
