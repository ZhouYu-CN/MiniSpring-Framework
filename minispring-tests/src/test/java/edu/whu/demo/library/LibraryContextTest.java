package edu.whu.demo.library;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import edu.whu.minispring.aop.JdkProxyFactory;
import edu.whu.minispring.context.MiniApplicationContext;
import edu.whu.minispring.exception.BeanException;

import static edu.whu.demo.library.BorrowerType.STUDENT;
import static edu.whu.demo.library.BorrowerType.TEACHER;
import static edu.whu.minispring.scope.ScopeType.SINGLETON;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LibraryContextTest {
    private static final List<String> MONITORED_TRACE =
            List.of("log-enter", "timer-start", "timer-end", "log-exit");

    @Test
    void t18AndL06L07SmsConfigurationRunsMonitoredBorrowThroughTheContainer() {
        List<String> trace = new ArrayList<>();
        try (var context = new MiniApplicationContext(new JdkProxyFactory(trace::add))) {
            registerCommonBeans(context);
            context.register("legacySmsClient", LegacySmsClient.class, SINGLETON);
            context.register("noticeSender", SmsNoticeAdapter.class, SINGLETON);
            context.start();

            BorrowEventPublisher publisher = context.getBean(BorrowEventPublisher.class);
            NoticeListener noticeListener = context.getBean(NoticeListener.class);
            AuditListener auditListener = context.getBean(AuditListener.class);
            publisher.addListener(noticeListener);
            publisher.addListener(auditListener);

            BookStore bookStore = context.getBean(BookStore.class);
            bookStore.add(new Book("B-001", "数据结构", BookState.AVAILABLE));
            bookStore.add(new Book("B-002", "算法导论", BookState.AVAILABLE));

            LibraryOperations library = context.getBean(LibraryOperations.class);
            assertTrue(Proxy.isProxyClass(library.getClass()));
            assertSame(library, context.getBean(LibraryOperations.class));
            assertSame(library, context.getBean("libraryService"));

            BorrowRecordStore records = context.getBean(BorrowRecordStore.class);
            LegacySmsClient smsClient = context.getBean(LegacySmsClient.class);
            // 先取齐核对结果需要的组件，单独观察借阅和拒借是否改变容器访问统计。
            var lookupsBeforeBorrow = context.getBeanAccessStats();
            trace.clear();
            BorrowRecord student = library.borrow(new BorrowRequest("S-01", STUDENT, "B-001"));

            assertEquals(new BorrowRecord("S-01", "B-001", 14), student);
            assertEquals(MONITORED_TRACE, trace);
            assertSame(BookState.BORROWED, bookStore.get("B-001").getState());
            assertEquals(List.of(student), records.getRecords());
            var studentEvent = new BorrowSucceededEvent(student);
            assertEquals(List.of(studentEvent), noticeListener.getReceivedEvents());
            assertEquals(List.of(student), auditListener.getAuditedRecords());
            var studentText = new LegacySmsClient.PushedText("S-01", "借阅成功:B-001:14天");
            assertEquals(List.of(studentText), smsClient.getPushedTexts());
            assertEquals(lookupsBeforeBorrow, context.getBeanAccessStats());

            // 重借经过同一代理，异常退出仍然收尾，不能再写记录、发布事件或发送短信。
            trace.clear();
            IllegalStateException duplicate = assertThrows(IllegalStateException.class,
                    () -> library.borrow(new BorrowRequest("S-02", STUDENT, "B-001")));
            assertTrue(duplicate.getMessage().contains("BORROWED"), duplicate::getMessage);
            assertEquals(MONITORED_TRACE, trace);
            assertSame(BookState.BORROWED, bookStore.get("B-001").getState());
            assertEquals(List.of(student), records.getRecords());
            assertEquals(List.of(studentEvent), noticeListener.getReceivedEvents());
            assertEquals(List.of(student), auditListener.getAuditedRecords());
            assertEquals(List.of(studentText), smsClient.getPushedTexts());
            assertEquals(lookupsBeforeBorrow, context.getBeanAccessStats());

            trace.clear();
            BorrowRecord teacher = library.borrow(new BorrowRequest("T-01", TEACHER, "B-002"));

            assertEquals(new BorrowRecord("T-01", "B-002", 30), teacher);
            assertEquals(MONITORED_TRACE, trace);
            assertSame(BookState.BORROWED, bookStore.get("B-002").getState());
            assertEquals(2, smsClient.getPushCount());
            assertEquals(new LegacySmsClient.PushedText("T-01", "借阅成功:B-002:30天"),
                    smsClient.getPushedTexts().get(1));
            assertEquals(2, noticeListener.getReceivedCount());
            assertEquals(2, auditListener.getAuditCount());
            assertEquals(List.of(student, teacher), records.getRecords());
            assertEquals(lookupsBeforeBorrow, context.getBeanAccessStats());
        }
    }

    @Test
    void emailConfigurationUsesSameWorkflowAndListenersAndKeepsProxySemantics() {
        List<String> trace = new ArrayList<>();
        try (var context = new MiniApplicationContext(new JdkProxyFactory(trace::add))) {
            registerCommonBeans(context);
            context.register("noticeSender", EmailNoticeSender.class, SINGLETON);
            context.start();

            BorrowEventPublisher publisher = context.getBean(BorrowEventPublisher.class);
            NoticeListener noticeListener = context.getBean(NoticeListener.class);
            AuditListener auditListener = context.getBean(AuditListener.class);
            publisher.addListener(noticeListener);
            publisher.addListener(auditListener);

            BookStore bookStore = context.getBean(BookStore.class);
            bookStore.add(new Book("B-001", "数据结构", BookState.AVAILABLE));
            bookStore.add(new Book("B-002", "算法导论", BookState.AVAILABLE));

            LibraryOperations library = context.getBean(LibraryOperations.class);
            assertTrue(Proxy.isProxyClass(library.getClass()));

            trace.clear();
            BorrowRecord student = library.borrow(new BorrowRequest("S-01", STUDENT, "B-001"));
            assertEquals(new BorrowRecord("S-01", "B-001", 14), student);
            assertEquals(MONITORED_TRACE, trace);
            assertSame(BookState.BORROWED, bookStore.get("B-001").getState());
            assertEquals(List.of(student), context.getBean(BorrowRecordStore.class).getRecords());
            assertEquals(1, noticeListener.getReceivedCount());
            assertEquals(1, auditListener.getAuditCount());
            assertEquals(1, context.getBean(EmailNoticeSender.class).getSendCount());

            trace.clear();
            BorrowRecord teacher = library.borrow(new BorrowRequest("T-01", TEACHER, "B-002"));
            assertEquals(new BorrowRecord("T-01", "B-002", 30), teacher);
            assertEquals(MONITORED_TRACE, trace);
            assertEquals(List.of(
                    new EmailNoticeSender.SentNotice("S-01", "借阅成功:B-001:14天"),
                    new EmailNoticeSender.SentNotice("T-01", "借阅成功:B-002:30天")),
                    context.getBean(EmailNoticeSender.class).getSentNotices());
            assertEquals(2, noticeListener.getReceivedCount());
            assertEquals(2, auditListener.getAuditCount());
            assertEquals(List.of(student, teacher), context.getBean(BorrowRecordStore.class).getRecords());

            // 按实现类请求已代理 Bean 得到清晰的类型错误，随后仍能取得同一代理。
            BeanException typeFailure = assertThrows(BeanException.class,
                    () -> context.getBean(LibraryService.class));
            assertTrue(typeFailure.getMessage().contains("LibraryService"), typeFailure::getMessage);
            assertTrue(typeFailure.getMessage().contains("LibraryOperations"), typeFailure::getMessage);
            assertSame(library, context.getBean(LibraryOperations.class));

            // 归还方法未标注 @Monitored：执行状态转换但不产生拦截轨迹，也不新增记录或通知。
            trace.clear();
            library.returnBook("B-001");
            assertSame(BookState.AVAILABLE, bookStore.get("B-001").getState());
            assertTrue(trace.isEmpty());
            assertEquals(2, context.getBean(BorrowRecordStore.class).count());
            assertEquals(2, context.getBean(EmailNoticeSender.class).getSendCount());
            assertEquals(2, auditListener.getAuditCount());
        }
    }

    @Test
    void rejectedBorrowThroughProxyPropagatesExceptionAndStillRunsExitInterceptors() {
        List<String> trace = new ArrayList<>();
        try (var context = new MiniApplicationContext(new JdkProxyFactory(trace::add))) {
            registerCommonBeans(context);
            context.register("noticeSender", EmailNoticeSender.class, SINGLETON);
            context.start();

            BorrowEventPublisher publisher = context.getBean(BorrowEventPublisher.class);
            NoticeListener noticeListener = context.getBean(NoticeListener.class);
            AuditListener auditListener = context.getBean(AuditListener.class);
            publisher.addListener(noticeListener);
            publisher.addListener(auditListener);

            BookStore bookStore = context.getBean(BookStore.class);
            bookStore.add(new Book("B-001", "数据结构", BookState.AVAILABLE));
            bookStore.add(new Book("B-003", "操作系统", BookState.MAINTENANCE));
            EmailNoticeSender email = context.getBean(EmailNoticeSender.class);
            LibraryOperations library = context.getBean(LibraryOperations.class);

            BorrowRecord first = library.borrow(new BorrowRequest("S-01", STUDENT, "B-001"));

            trace.clear();
            IllegalStateException duplicate = assertThrows(IllegalStateException.class,
                    () -> library.borrow(new BorrowRequest("S-02", STUDENT, "B-001")));
            assertTrue(duplicate.getMessage().contains("B-001"), duplicate::getMessage);
            assertTrue(duplicate.getMessage().contains("BORROWED"), duplicate::getMessage);
            assertTrue(duplicate.getMessage().contains("借阅"), duplicate::getMessage);
            assertEquals(MONITORED_TRACE, trace);
            assertSame(BookState.BORROWED, bookStore.get("B-001").getState());

            trace.clear();
            IllegalStateException maintenance = assertThrows(IllegalStateException.class,
                    () -> library.borrow(new BorrowRequest("T-01", TEACHER, "B-003")));
            assertTrue(maintenance.getMessage().contains("B-003"), maintenance::getMessage);
            assertTrue(maintenance.getMessage().contains("MAINTENANCE"), maintenance::getMessage);
            assertTrue(maintenance.getMessage().contains("借阅"), maintenance::getMessage);
            assertEquals(MONITORED_TRACE, trace);
            assertSame(BookState.MAINTENANCE, bookStore.get("B-003").getState());

            assertEquals(List.of(first), context.getBean(BorrowRecordStore.class).getRecords());
            assertEquals(1, noticeListener.getReceivedCount());
            assertEquals(1, auditListener.getAuditCount());
            assertEquals(1, email.getSendCount());
        }
    }

    private static void registerCommonBeans(MiniApplicationContext context) {
        context.register("bookStore", BookStore.class, SINGLETON);
        context.register("borrowRecordStore", BorrowRecordStore.class, SINGLETON);
        context.register("studentPolicy", StudentPolicy.class, SINGLETON);
        context.register("teacherPolicy", TeacherPolicy.class, SINGLETON);
        context.register("policyRouter", BorrowPolicyRouter.class, SINGLETON);
        context.register("eventPublisher", BorrowEventPublisher.class, SINGLETON);
        context.register("noticeListener", NoticeListener.class, SINGLETON);
        context.register("auditListener", AuditListener.class, SINGLETON);
        context.register("borrowWorkflow", CampusBorrowWorkflow.class, SINGLETON);
        context.register("libraryService", LibraryService.class, SINGLETON);
    }
}
