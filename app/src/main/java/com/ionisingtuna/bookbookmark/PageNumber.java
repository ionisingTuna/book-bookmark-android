package com.ionisingtuna.bookbookmark;

/** Validates input independently of the Android UI. */
final class PageNumber {
    private PageNumber() {}

    static int parse(String input) {
        String value = input.trim();
        if (value.isEmpty()) return 0;
        for (int i = 0; i < value.length(); i++) {
            if (!Character.isDigit(value.charAt(i))) {
                throw new NumberFormatException("Page must be a nonnegative whole number");
            }
        }
        return Integer.parseInt(value);
    }
}
