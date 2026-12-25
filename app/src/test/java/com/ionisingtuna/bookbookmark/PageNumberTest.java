package com.ionisingtuna.bookbookmark;

import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

public class PageNumberTest {
    @Test public void blankAndZeroMeanNotStarted() {
        assertEquals(0, PageNumber.parse("  "));
        assertEquals(0, PageNumber.parse("0"));
    }
    @Test public void acceptsWholePagesWithWhitespaceOrLeadingZeroes() {
        assertEquals(120, PageNumber.parse(" 0120 "));
        assertEquals(42, PageNumber.parse("٤٢"));
        assertEquals(Integer.MAX_VALUE, PageNumber.parse("2147483647"));
    }
    @Test public void rejectsNegativeDecimalAndOverflow() {
        for (String invalid : new String[]{"-1", "1.5", "+2", "page 7", "2147483648"}) {
            assertThrows(NumberFormatException.class, () -> PageNumber.parse(invalid));
        }
    }
}
