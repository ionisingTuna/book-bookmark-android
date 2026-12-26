package com.ionisingtuna.bookbookmark;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.InputFilter;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONException;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class MainActivity extends Activity {
    private static final int PAPER = 0xfff7f5ee;
    private static final int INK = 0xff222822;
    private static final int MUTED = 0xff4a574e;
    private static final int GREEN = 0xff244a3e;
    private static final int CARD = 0xfffffdfa;
    private static final int LINE = 0xffdeded2;
    private static final int MATCH = LinearLayout.LayoutParams.MATCH_PARENT;
    private static final int WRAP = LinearLayout.LayoutParams.WRAP_CONTENT;

    private BookStore store;
    private List<BookStore.Book> books;
    private ScrollView readingScroll;
    private LinearLayout rows;
    private Button add;
    private AlertDialog editor;
    private EditText titleInput;
    private EditText pageInput;
    private EditText totalInput;
    private String editingId;

    @Override protected void onCreate(Bundle savedState) {
        super.onCreate(savedState);
        store = new BookStore(this);
        try {
            books = store.read();
        } catch (JSONException | ClassCastException e) {
            // Leave existing storage intact if it cannot be read.
            books = null;
        }
        setContentView(screen());
        renderBooks();
        if (savedState != null) {
            readingScroll.post(() -> readingScroll.scrollTo(0, savedState.getInt("scroll")));
            if (books != null && savedState.getBoolean("editing")) {
                String id = savedState.getString("book_id");
                BookStore.Book book = findBook(id);
                if (id == null || book != null) showEditor(book, savedState);
            }
        }
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putInt("scroll", readingScroll.getScrollY());
        if (editor != null && editor.isShowing()) {
            state.putBoolean("editing", true);
            state.putString("book_id", editingId);
            state.putString("draft_title", titleInput.getText().toString());
            state.putString("draft_page", pageInput.getText().toString());
            state.putString("draft_total", totalInput.getText().toString());
            state.putBoolean("page_focused", pageInput.hasFocus());
            state.putBoolean("total_focused", totalInput.hasFocus());
        }
    }

    private View screen() {
        LinearLayout root = column();
        root.setBackgroundColor(PAPER);
        if (Build.VERSION.SDK_INT >= 35) {
            root.setOnApplyWindowInsetsListener((view, insets) -> {
                Insets safe = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                view.setPadding(safe.left, safe.top, safe.right, safe.bottom);
                return insets;
            });
        }
        readingScroll = new ScrollView(this);
        readingScroll.setFillViewport(true);
        root.addView(readingScroll, new LinearLayout.LayoutParams(MATCH, MATCH));

        LinearLayout content = column();
        content.setPadding(dp(20), dp(24), dp(20), dp(24));
        readingScroll.addView(content, new ScrollView.LayoutParams(MATCH, WRAP));

        TextView kicker = text(getText(R.string.eyebrow), 12, GREEN, Typeface.BOLD);
        kicker.setLetterSpacing(.12f);
        content.addView(kicker);
        TextView heading = text(getText(R.string.screen_title), 34, INK, Typeface.BOLD);
        heading.setTypeface(Typeface.create("serif", Typeface.BOLD));
        if (Build.VERSION.SDK_INT >= 28) heading.setAccessibilityHeading(true);
        content.addView(heading, spaced(4));
        content.addView(text(getText(R.string.screen_subtitle), 16, MUTED, Typeface.NORMAL), spaced(4));

        add = button(R.string.add, true);
        add.setOnClickListener(v -> showEditor(null, null));
        content.addView(add, spaced(18));

        rows = column();
        content.addView(rows, spaced(18));
        return root;
    }

    private void renderBooks() {
        rows.removeAllViews();
        add.setEnabled(books != null);
        if (books == null || books.isEmpty()) {
            LinearLayout empty = card();
            if (books == null) {
                empty.addView(text(getText(R.string.read_error), 16, INK, Typeface.NORMAL));
            } else {
                empty.addView(text(getText(R.string.empty_title), 20, INK, Typeface.BOLD));
                empty.addView(text(getText(R.string.empty_body), 16, MUTED, Typeface.NORMAL), spaced(4));
            }
            rows.addView(empty);
            return;
        }

        NumberFormat pageFormat = NumberFormat.getIntegerInstance();
        pageFormat.setGroupingUsed(false);
        NumberFormat percent = NumberFormat.getPercentInstance();
        for (BookStore.Book book : books) {
            LinearLayout row = card();
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout words = column();
            words.addView(text(book.title, 19, INK, Typeface.BOLD));
            CharSequence page = book.page == 0 ? getText(R.string.not_started)
                    : getString(R.string.on_page, pageFormat.format(book.page));
            if (book.totalPages > 0) {
                double progress = Math.max(0, Math.min(1, book.page / (double) book.totalPages));
                page = getString(R.string.progress, pageFormat.format(book.page),
                        pageFormat.format(book.totalPages), percent.format(progress));
                words.addView(text(page, 15, GREEN, Typeface.NORMAL), spaced(3));
                ProgressBar meter = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
                meter.setProgress((int) Math.round(progress * 100));
                meter.setProgressTintList(android.content.res.ColorStateList.valueOf(GREEN));
                meter.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
                words.addView(meter, spaced(5));
            } else {
                words.addView(text(page, 15, GREEN, Typeface.NORMAL), spaced(3));
            }
            row.addView(words, new LinearLayout.LayoutParams(0, WRAP, 1));
            Button edit = button(R.string.edit, false);
            edit.setContentDescription(getString(R.string.edit_named, book.title));
            edit.setOnClickListener(v -> showEditor(book, null));
            LinearLayout.LayoutParams editLayout = new LinearLayout.LayoutParams(WRAP, WRAP);
            editLayout.setMarginStart(dp(8));
            row.addView(edit, editLayout);
            rows.addView(row, spaced(rows.getChildCount() == 0 ? 0 : 10));
        }
    }

    private void showEditor(BookStore.Book book, Bundle draft) {
        editingId = book == null ? null : book.id;
        LinearLayout fields = column();
        fields.setPadding(dp(22), dp(8), dp(22), dp(4));
        titleInput = new EditText(this);
        titleInput.setId(View.generateViewId());
        titleInput.setSingleLine(true);
        titleInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        titleInput.setImeOptions(EditorInfo.IME_ACTION_NEXT);
        titleInput.setFilters(new InputFilter[]{new InputFilter.LengthFilter(240)});
        pageInput = new EditText(this);
        pageInput.setId(View.generateViewId());
        pageInput.setSingleLine(true);
        pageInput.setInputType(InputType.TYPE_CLASS_NUMBER);
        pageInput.setImeOptions(EditorInfo.IME_ACTION_NEXT);
        pageInput.setHint(R.string.page_hint);
        titleInput.setNextFocusForwardId(pageInput.getId());
        addField(fields, R.string.title_label, titleInput, 0);
        addField(fields, R.string.page_label, pageInput, 12);
        totalInput = new EditText(this);
        totalInput.setId(View.generateViewId());
        totalInput.setSingleLine(true);
        totalInput.setInputType(InputType.TYPE_CLASS_NUMBER);
        totalInput.setImeOptions(EditorInfo.IME_ACTION_DONE);
        pageInput.setNextFocusForwardId(totalInput.getId());
        addField(fields, R.string.total_label, totalInput, 12);

        if (draft != null) {
            titleInput.setText(draft.getString("draft_title"));
            pageInput.setText(draft.getString("draft_page"));
            totalInput.setText(draft.getString("draft_total"));
        } else if (book != null) {
            titleInput.setText(book.title);
            pageInput.setText(Integer.toString(book.page));
            if (book.totalPages > 0) totalInput.setText(Integer.toString(book.totalPages));
        }

        ScrollView fieldScroll = new ScrollView(this);
        fieldScroll.addView(fields);
        AlertDialog.Builder builder = new AlertDialog.Builder(this)
                .setTitle(book == null ? R.string.add : R.string.edit_book)
                .setView(fieldScroll)
                .setPositiveButton(R.string.save, null)
                .setNegativeButton(android.R.string.cancel, null);
        if (book != null) builder.setNeutralButton(R.string.remove, null);
        AlertDialog dialog = builder.create();
        editor = dialog;
        dialog.setOnDismissListener(ignored -> {
            if (editor == dialog) editor = null;
        });
        EditText focus = draft != null && draft.getBoolean("total_focused") ? totalInput : ((draft == null && book != null) || (draft != null && draft.getBoolean("page_focused")))
                ? pageInput : titleInput;
        dialog.setOnShowListener(ignored -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> saveBook(book, dialog));
            if (book != null) {
                dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> confirmRemoval(book, dialog));
            }
            focus.requestFocus();
            if (focus != titleInput) focus.selectAll();
            else focus.setSelection(focus.length());
        });
        totalInput.setOnEditorActionListener((v, action, event) -> {
            if (action != EditorInfo.IME_ACTION_DONE) return false;
            saveBook(book, dialog);
            return true;
        });
        if (dialog.getWindow() != null) {
            dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE
                    | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
        dialog.show();
    }

    private void addField(LinearLayout fields, int name, EditText input, int space) {
        TextView label = text(getText(name), 14, INK, Typeface.BOLD);
        label.setLabelFor(input.getId());
        fields.addView(label, spaced(space));
        fields.addView(input, new LinearLayout.LayoutParams(MATCH, WRAP));
    }

    private void saveBook(BookStore.Book old, AlertDialog dialog) {
        String title = titleInput.getText().toString().trim();
        if (title.isEmpty()) {
            titleInput.setError(getText(R.string.title_error));
            titleInput.requestFocus();
            return;
        }
        final int page;
        try {
            page = PageNumber.parse(pageInput.getText().toString());
        } catch (NumberFormatException e) {
            pageInput.setError(getText(R.string.page_error));
            pageInput.requestFocus();
            return;
        }
        final int total;
        try {
            total = PageNumber.parse(totalInput.getText().toString());
        } catch (NumberFormatException e) {
            totalInput.setError(getText(R.string.total_error));
            totalInput.requestFocus();
            return;
        }
        if (total > 0 && page > total) {
            pageInput.setError(getText(R.string.progress_error));
            pageInput.requestFocus();
            return;
        }
        List<BookStore.Book> updated = new ArrayList<>(books);
        if (old != null) updated.remove(old);
        updated.add(0, new BookStore.Book(old == null ? UUID.randomUUID().toString() : old.id, title, page, total));
        if (persist(updated)) {
            dialog.dismiss();
            readingScroll.smoothScrollTo(0, 0);
        }
    }

    private void confirmRemoval(BookStore.Book book, AlertDialog dialog) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.remove_book)
                .setMessage(getString(R.string.remove_message, book.title))
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.remove, (confirmation, button) -> {
                    List<BookStore.Book> updated = new ArrayList<>(books);
                    updated.remove(book);
                    if (persist(updated)) dialog.dismiss();
                })
                .show();
    }

    private boolean persist(List<BookStore.Book> updated) {
        if (!store.write(updated)) {
            Toast.makeText(this, R.string.write_error, Toast.LENGTH_LONG).show();
            return false;
        }
        books = updated;
        renderBooks();
        return true;
    }

    private BookStore.Book findBook(String id) {
        if (id == null) return null;
        for (BookStore.Book book : books) if (book.id.equals(id)) return book;
        return null;
    }

    private LinearLayout column() {
        LinearLayout result = new LinearLayout(this);
        result.setOrientation(LinearLayout.VERTICAL);
        return result;
    }

    private LinearLayout card() {
        LinearLayout result = column();
        result.setBackground(shape(CARD, LINE));
        result.setPadding(dp(14), dp(12), dp(14), dp(12));
        return result;
    }

    private Button button(int label, boolean primary) {
        Button result = new Button(this);
        result.setText(label);
        result.setAllCaps(false);
        result.setTextSize(16);
        result.setMinHeight(dp(48));
        if (primary) {
            result.setBackgroundTintList(android.content.res.ColorStateList.valueOf(GREEN));
            result.setTextColor(0xffffffff);
        }
        return result;
    }

    private TextView text(CharSequence contents, float size, int color, int weight) {
        TextView result = new TextView(this);
        result.setText(contents);
        result.setTextColor(color);
        result.setTextSize(size);
        result.setTypeface(Typeface.DEFAULT, weight);
        return result;
    }

    private GradientDrawable shape(int fill, int stroke) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(fill);
        shape.setCornerRadius(dp(14));
        shape.setStroke(dp(1), stroke);
        return shape;
    }

    private LinearLayout.LayoutParams spaced(int top) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(MATCH, WRAP);
        params.topMargin = dp(top);
        return params;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
