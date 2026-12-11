package edu.whu.minispring.metrics;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import edu.whu.minispring.beans.BeanFactory;
import edu.whu.minispring.exception.BeanException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MetricsBeanFactoryTest {
    private final RecordingBeanFactory delegate = new RecordingBeanFactory();
    private final MetricsBeanFactory metrics = new MetricsBeanFactory(delegate);

    @Test
    void t12CountsEachExternalLookupOnceAndPreservesEarlierSnapshots() {
        assertEquals(new BeanAccessStats(0, 0, 0), metrics.getBeanAccessStats());
        assertSame(delegate.bean, metrics.getBean(StringBuilder.class));
        assertSame(delegate.bean, metrics.getBean("message"));
        BeanAccessStats beforeFailure = metrics.getBeanAccessStats();

        BeanException thrown = assertThrows(BeanException.class, () -> metrics.getBean("missing"));
        assertSame(delegate.failure, thrown);
        assertEquals(List.of(StringBuilder.class, "message", "missing"), delegate.requests);
        assertEquals(new BeanAccessStats(2, 2, 0), beforeFailure);
        BeanAccessStats afterFailure = metrics.getBeanAccessStats();
        assertEquals(new BeanAccessStats(3, 2, 1), afterFailure);
        assertEquals(afterFailure, metrics.getBeanAccessStats());
    }

    @Test
    void countsFailedTypeLookupOnlyInTheReceivingDecorator() {
        MetricsBeanFactory other = new MetricsBeanFactory(delegate);
        BeanException thrown = assertThrows(BeanException.class, () -> metrics.getBean(Integer.class));

        assertSame(delegate.failure, thrown);
        assertEquals(List.of(Integer.class), delegate.requests);
        assertEquals(new BeanAccessStats(1, 0, 1), metrics.getBeanAccessStats());
        assertEquals(new BeanAccessStats(0, 0, 0), other.getBeanAccessStats());
    }

    /** 记录收到的查询条件，便于核对两种获取方式各自的委托次数。 */
    private static final class RecordingBeanFactory implements BeanFactory {
        private final List<Object> requests = new ArrayList<>();
        private final StringBuilder bean = new StringBuilder();
        private final BeanException failure = new BeanException("找不到指定的 Bean");

        @Override
        public Object getBean(String name) {
            requests.add(name);
            if (!"message".equals(name)) {
                throw failure;
            }
            return bean;
        }

        @Override
        public <T> T getBean(Class<T> requiredType) {
            requests.add(requiredType);
            if (!requiredType.isInstance(bean)) {
                throw failure;
            }
            return requiredType.cast(bean);
        }
    }
}
