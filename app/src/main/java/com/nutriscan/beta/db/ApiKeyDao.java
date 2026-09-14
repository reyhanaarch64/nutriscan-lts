package com.nutriscan.beta.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.nutriscan.beta.model.ApiKeyModel;

import java.util.ArrayList;
import java.util.List;

// khusus baca/tulis tabel api_keys, gak nyampur sama urusan makanan
public class ApiKeyDao {

    private final DatabaseHelper helper;

    public ApiKeyDao(Context context) {
        this.helper = DatabaseHelper.getInstance(context);
    }

    public long insert(String provider, String apiKey, String modelName) {
        SQLiteDatabase db = helper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(DatabaseHelper.COL_PROVIDER, provider);
        cv.put(DatabaseHelper.COL_API_KEY, apiKey);
        cv.put(DatabaseHelper.COL_MODEL_NAME, modelName);
        cv.put(DatabaseHelper.COL_ACTIVE, 1);
        cv.put(DatabaseHelper.COL_CREATED_AT, System.currentTimeMillis());
        return db.insert(DatabaseHelper.TABLE_API_KEYS, null, cv);
    }

    public void updateActive(long id, boolean active) {
        SQLiteDatabase db = helper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(DatabaseHelper.COL_ACTIVE, active ? 1 : 0);
        db.update(DatabaseHelper.TABLE_API_KEYS, cv, DatabaseHelper.COL_ID + "=?",
                new String[]{String.valueOf(id)});
    }

    public void updateModelName(long id, String modelName) {
        SQLiteDatabase db = helper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(DatabaseHelper.COL_MODEL_NAME, modelName);
        db.update(DatabaseHelper.TABLE_API_KEYS, cv, DatabaseHelper.COL_ID + "=?",
                new String[]{String.valueOf(id)});
    }

    public void updateApiKey(long id, String apiKey) {
        SQLiteDatabase db = helper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(DatabaseHelper.COL_API_KEY, apiKey);
        db.update(DatabaseHelper.TABLE_API_KEYS, cv, DatabaseHelper.COL_ID + "=?",
                new String[]{String.valueOf(id)});
    }

    public ApiKeyModel getById(long id) {
        SQLiteDatabase db = helper.getReadableDatabase();
        Cursor c = db.query(DatabaseHelper.TABLE_API_KEYS, null, DatabaseHelper.COL_ID + "=?",
                new String[]{String.valueOf(id)}, null, null, null);
        try {
            if (c.moveToFirst()) {
                return fromCursor(c);
            }
            return null;
        } finally {
            c.close();
        }
    }

    public void delete(long id) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.delete(DatabaseHelper.TABLE_API_KEYS, DatabaseHelper.COL_ID + "=?",
                new String[]{String.valueOf(id)});
    }

    public List<ApiKeyModel> getAll() {
        List<ApiKeyModel> result = new ArrayList<ApiKeyModel>();
        SQLiteDatabase db = helper.getReadableDatabase();
        Cursor c = db.query(DatabaseHelper.TABLE_API_KEYS, null, null, null, null, null,
                DatabaseHelper.COL_CREATED_AT + " ASC");
        try {
            while (c.moveToNext()) {
                result.add(fromCursor(c));
            }
        } finally {
            c.close();
        }
        return result;
    }

    // dipanggil AiProviderManager buat ambil semua apikey yg statusnya aktif,
    // dari provider manapun, biar bisa dirotasi kalau salah satu limit
    public List<ApiKeyModel> getAllActive() {
        List<ApiKeyModel> result = new ArrayList<ApiKeyModel>();
        SQLiteDatabase db = helper.getReadableDatabase();
        Cursor c = db.query(DatabaseHelper.TABLE_API_KEYS, null, DatabaseHelper.COL_ACTIVE + "=1",
                null, null, null, DatabaseHelper.COL_CREATED_AT + " ASC");
        try {
            while (c.moveToNext()) {
                result.add(fromCursor(c));
            }
        } finally {
            c.close();
        }
        return result;
    }

    private ApiKeyModel fromCursor(Cursor c) {
        ApiKeyModel model = new ApiKeyModel();
        model.setId(c.getLong(c.getColumnIndexOrThrow(DatabaseHelper.COL_ID)));
        model.setProvider(c.getString(c.getColumnIndexOrThrow(DatabaseHelper.COL_PROVIDER)));
        model.setApiKey(c.getString(c.getColumnIndexOrThrow(DatabaseHelper.COL_API_KEY)));
        model.setModelName(c.getString(c.getColumnIndexOrThrow(DatabaseHelper.COL_MODEL_NAME)));
        model.setActive(c.getInt(c.getColumnIndexOrThrow(DatabaseHelper.COL_ACTIVE)) == 1);
        model.setCreatedAt(c.getLong(c.getColumnIndexOrThrow(DatabaseHelper.COL_CREATED_AT)));
        return model;
    }
}
