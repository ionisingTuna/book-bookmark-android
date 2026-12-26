package com.ionisingtuna.bookbookmark;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

/** A small device-local reading list. Writes replace the list as a single preference. */
final class BookStore {
    private final SharedPreferences prefs;

    static final class Book {
        final String id;
        final String title;
        final int page;
        final int totalPages;

        Book(String id, String title, int page, int totalPages) {
            this.id = id;
            this.title = title;
            this.page = page;
            this.totalPages = totalPages;
        }
    }

    BookStore(Context context) {
        prefs = context.getSharedPreferences("reading_list", Context.MODE_PRIVATE);
    }

    List<Book> read() throws JSONException {
        JSONArray saved = new JSONArray(prefs.getString("books_v1", "[]"));
        List<Book> books = new ArrayList<>(saved.length());
        for (int i = 0; i < saved.length(); i++) {
            JSONObject item = saved.getJSONObject(i);
            books.add(new Book(item.getString("id"), item.getString("title"), item.getInt("page"), item.optInt("totalPages", 0)));
        }
        return books;
    }

    boolean write(List<Book> books) {
        JSONArray saved = new JSONArray();
        try {
            for (Book book : books) {
                saved.put(new JSONObject().put("id", book.id).put("title", book.title).put("page", book.page)
                        .put("totalPages", book.totalPages));
            }
        } catch (JSONException e) {
            return false;
        }
        return prefs.edit().putString("books_v1", saved.toString()).commit();
    }
}
