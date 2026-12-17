package edu.whu.demo.library;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static edu.whu.demo.library.BorrowerType.STUDENT;
import static edu.whu.demo.library.BorrowerType.TEACHER;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LibraryBorrowTest {
    private BookStore books;
    private BorrowRecordStore records;
    private BorrowEventPublisher publisher;
    private EmailNoticeSender email;
    private NoticeListener notice;
    private AuditListener audit;
    private LibraryOperations library;

    @BeforeEach
    void setUp() {
        books = new BookStore();
        records = new BorrowRecordStore();
        publisher = new BorrowEventPublisher();
        email = new EmailNoticeSender();
        notice = new NoticeListener(email);
        audit = new AuditListener();
        publisher.addListener(notice);
        publisher.addListener(audit);

        BorrowPolicyRouter router = new BorrowPolicyRouter(new StudentPolicy(), new TeacherPolicy());
        AbstractBorrowWorkflow workflow = new CampusBorrowWorkflow(books, records, router, publisher);
        library = new LibraryService(workflow, books);

        books.add(new Book("B-001", "数据结构", BookState.AVAILABLE));
        books.add(new Book("B-002", "算法导论", BookState.AVAILABLE));
        books.add(new Book("B-003", "操作系统", BookState.MAINTENANCE));
    }

    @Test
    void t15AndL01L02StudentAndTeacherPoliciesComputeLoanDaysAndUpdateState() {
        BorrowRecord studentRecord = library.borrow(new BorrowRequest("S-01", STUDENT, "B-001"));

        assertEquals(new BorrowRecord("S-01", "B-001", 14), studentRecord);
        assertSame(BookState.BORROWED, books.get("B-001").getState());
        assertEquals(List.of(studentRecord), records.getRecords());
        assertEquals(List.of(new EmailNoticeSender.SentNotice("S-01", "借阅成功:B-001:14天")),
                email.getSentNotices());

        BorrowRecord teacherRecord = library.borrow(new BorrowRequest("T-01", TEACHER, "B-002"));

        assertEquals(new BorrowRecord("T-01", "B-002", 30), teacherRecord);
        assertSame(BookState.BORROWED, books.get("B-002").getState());
        assertEquals(List.of(studentRecord, teacherRecord), records.getRecords());
        assertEquals(List.of(
                new EmailNoticeSender.SentNotice("S-01", "借阅成功:B-001:14天"),
                new EmailNoticeSender.SentNotice("T-01", "借阅成功:B-002:30天")), email.getSentNotices());
        assertEquals(2, notice.getReceivedCount());
        assertEquals(2, audit.getAuditCount());
        assertEquals(List.of(studentRecord, teacherRecord), audit.getAuditedRecords());
    }

    @Test
    void t15AndL03L04RejectedBorrowsLeaveStateRecordsEventsAndNoticesUnchanged() {
        BorrowRecord first = library.borrow(new BorrowRequest("S-01", STUDENT, "B-001"));

        IllegalStateException duplicate = assertThrows(IllegalStateException.class,
                () -> library.borrow(new BorrowRequest("S-02", STUDENT, "B-001")));
        assertTrue(duplicate.getMessage().contains("B-001"), duplicate::getMessage);
        assertTrue(duplicate.getMessage().contains("BORROWED"), duplicate::getMessage);
        assertTrue(duplicate.getMessage().contains("借阅"), duplicate::getMessage);
        assertSame(BookState.BORROWED, books.get("B-001").getState());

        IllegalStateException maintenance = assertThrows(IllegalStateException.class,
                () -> library.borrow(new BorrowRequest("T-01", TEACHER, "B-003")));
        assertTrue(maintenance.getMessage().contains("B-003"), maintenance::getMessage);
        assertTrue(maintenance.getMessage().contains("MAINTENANCE"), maintenance::getMessage);
        assertTrue(maintenance.getMessage().contains("借阅"), maintenance::getMessage);
        assertSame(BookState.MAINTENANCE, books.get("B-003").getState());

        assertEquals(List.of(first), records.getRecords());
        assertEquals(1, notice.getReceivedCount());
        assertEquals(1, audit.getAuditCount());
        assertEquals(List.of(new EmailNoticeSender.SentNotice("S-01", "借阅成功:B-001:14天")),
                email.getSentNotices());
    }

    @Test
    void l05ReturnRestoresAvailableAndAllowsBorrowAgainWhileInvalidReturnsAreRejected() {
        BorrowRecord first = library.borrow(new BorrowRequest("S-01", STUDENT, "B-001"));

        library.returnBook("B-001");
        assertSame(BookState.AVAILABLE, books.get("B-001").getState());
        assertEquals(List.of(first), records.getRecords());
        assertEquals(1, notice.getReceivedCount());
        assertEquals(1, audit.getAuditCount());
        assertEquals(1, email.getSendCount());

        BorrowRecord second = library.borrow(new BorrowRequest("T-01", TEACHER, "B-001"));
        assertEquals(new BorrowRecord("T-01", "B-001", 30), second);
        assertSame(BookState.BORROWED, books.get("B-001").getState());
        assertEquals(2, records.count());
        assertEquals(2, notice.getReceivedCount());
        assertEquals(2, audit.getAuditCount());
        assertEquals(2, email.getSendCount());

        library.returnBook("B-001");
        IllegalStateException availableReturn = assertThrows(IllegalStateException.class,
                () -> library.returnBook("B-001"));
        assertTrue(availableReturn.getMessage().contains("B-001"), availableReturn::getMessage);
        assertTrue(availableReturn.getMessage().contains("AVAILABLE"), availableReturn::getMessage);
        assertTrue(availableReturn.getMessage().contains("归还"), availableReturn::getMessage);
        assertSame(BookState.AVAILABLE, books.get("B-001").getState());

        IllegalStateException maintenanceReturn = assertThrows(IllegalStateException.class,
                () -> library.returnBook("B-003"));
        assertTrue(maintenanceReturn.getMessage().contains("B-003"), maintenanceReturn::getMessage);
        assertTrue(maintenanceReturn.getMessage().contains("MAINTENANCE"), maintenanceReturn::getMessage);
        assertTrue(maintenanceReturn.getMessage().contains("归还"), maintenanceReturn::getMessage);
        assertSame(BookState.MAINTENANCE, books.get("B-003").getState());

        assertEquals(2, records.count());
        assertEquals(2, notice.getReceivedCount());
        assertEquals(2, audit.getAuditCount());
    }

    @Test
    void t16PublishesOneEventPerSuccessfulBorrowToNoticeAndAuditAndNoneOnFailure() {
        BorrowRecord record = library.borrow(new BorrowRequest("S-01", STUDENT, "B-001"));

        assertEquals(List.of(new BorrowSucceededEvent(record)), notice.getReceivedEvents());
        assertEquals(1, notice.getReceivedCount());
        assertEquals(1, audit.getAuditCount());
        assertEquals(List.of(record), audit.getAuditedRecords());
        assertEquals(List.of(new EmailNoticeSender.SentNotice("S-01", "借阅成功:B-001:14天")),
                email.getSentNotices());

        assertThrows(IllegalStateException.class,
                () -> library.borrow(new BorrowRequest("S-02", STUDENT, "B-001")));

        assertEquals(1, notice.getReceivedCount());
        assertEquals(1, audit.getAuditCount());
        assertEquals(1, email.getSendCount());
        assertEquals(List.of(record), records.getRecords());
    }

    @Test
    void policyRouterSelectsStudentOrTeacherPolicyForEachRequest() {
        BorrowPolicyRouter router = new BorrowPolicyRouter(new StudentPolicy(), new TeacherPolicy());

        assertInstanceOf(StudentPolicy.class, router.select(STUDENT));
        assertInstanceOf(TeacherPolicy.class, router.select(TEACHER));
        assertEquals(14, router.select(STUDENT).loanDays());
        assertEquals(30, router.select(TEACHER).loanDays());
        assertThrows(IllegalArgumentException.class, () -> router.select(null));
    }

    @Test
    void publisherDeliversSynchronouslyInSubscriptionOrderAndRejectsDuplicates() {
        List<String> deliveries = new ArrayList<>();
        BorrowRecord record = new BorrowRecord("S-01", "B-001", 14);
        BorrowEventPublisher local = new BorrowEventPublisher();
        BorrowListener first = event -> deliveries.add("first:" + event.record().bookId());
        BorrowListener second = event -> deliveries.add("second:" + event.record().borrowerId());
        local.addListener(first);
        local.addListener(second);

        local.publish(new BorrowSucceededEvent(record));

        assertEquals(List.of("first:B-001", "second:S-01"), deliveries);
        assertEquals(2, local.getListenerCount());
        assertThrows(IllegalArgumentException.class, () -> local.addListener(first));
        assertEquals(2, local.getListenerCount());
    }

    @Test
    void missingBookIsRejectedBeforeAnyStateChangeOrEvent() {
        assertThrows(IllegalArgumentException.class,
                () -> library.borrow(new BorrowRequest("S-01", STUDENT, "B-404")));
        assertThrows(IllegalArgumentException.class, () -> library.returnBook("B-404"));

        assertEquals(0, records.count());
        assertEquals(0, notice.getReceivedCount());
        assertEquals(0, audit.getAuditCount());
        assertEquals(0, email.getSendCount());
    }
}
