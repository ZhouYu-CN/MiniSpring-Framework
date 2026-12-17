package edu.whu.demo.library;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BookStateTest {
    @Test
    void availableAllowsBorrowAndRejectsReturn() {
        assertEquals("AVAILABLE", BookState.AVAILABLE.name());
        assertSame(BookState.BORROWED, BookState.AVAILABLE.borrow("B-001"));

        IllegalStateException rejected = assertThrows(IllegalStateException.class,
                () -> BookState.AVAILABLE.returnBook("B-001"));
        assertTrue(rejected.getMessage().contains("B-001"), rejected::getMessage);
        assertTrue(rejected.getMessage().contains("AVAILABLE"), rejected::getMessage);
        assertTrue(rejected.getMessage().contains("归还"), rejected::getMessage);
    }

    @Test
    void borrowedAllowsReturnAndRejectsBorrow() {
        assertEquals("BORROWED", BookState.BORROWED.name());
        assertSame(BookState.AVAILABLE, BookState.BORROWED.returnBook("B-001"));

        IllegalStateException rejected = assertThrows(IllegalStateException.class,
                () -> BookState.BORROWED.borrow("B-001"));
        assertTrue(rejected.getMessage().contains("B-001"), rejected::getMessage);
        assertTrue(rejected.getMessage().contains("BORROWED"), rejected::getMessage);
        assertTrue(rejected.getMessage().contains("借阅"), rejected::getMessage);
    }

    @Test
    void maintenanceRejectsBothBorrowAndReturn() {
        assertEquals("MAINTENANCE", BookState.MAINTENANCE.name());

        IllegalStateException borrowRejected = assertThrows(IllegalStateException.class,
                () -> BookState.MAINTENANCE.borrow("B-003"));
        assertTrue(borrowRejected.getMessage().contains("B-003"), borrowRejected::getMessage);
        assertTrue(borrowRejected.getMessage().contains("MAINTENANCE"), borrowRejected::getMessage);
        assertTrue(borrowRejected.getMessage().contains("借阅"), borrowRejected::getMessage);

        IllegalStateException returnRejected = assertThrows(IllegalStateException.class,
                () -> BookState.MAINTENANCE.returnBook("B-003"));
        assertTrue(returnRejected.getMessage().contains("B-003"), returnRejected::getMessage);
        assertTrue(returnRejected.getMessage().contains("MAINTENANCE"), returnRejected::getMessage);
        assertTrue(returnRejected.getMessage().contains("归还"), returnRejected::getMessage);
    }

    @Test
    void bookDelegatesReturnToItsCurrentStateAndKeepsStateWhenRejected() {
        Book available = new Book("B-001", "数据结构", BookState.AVAILABLE);
        assertThrows(IllegalStateException.class, available::returnBook);
        assertSame(BookState.AVAILABLE, available.getState());

        Book borrowed = new Book("B-002", "算法导论", BookState.BORROWED);
        borrowed.returnBook();
        assertSame(BookState.AVAILABLE, borrowed.getState());
    }
}
