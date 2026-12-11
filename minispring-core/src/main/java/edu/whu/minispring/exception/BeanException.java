package edu.whu.minispring.exception;

/** Reports a container error and can retain its original cause. */
public class BeanException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public BeanException(String message) {
        super(message);
    }

    public BeanException(String message, Throwable cause) {
        super(message, cause);
    }
}
