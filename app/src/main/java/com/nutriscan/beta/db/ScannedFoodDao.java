package com.nutriscan.beta.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.nutriscan.beta.model.ScannedFoodModel;

import java.util.ArrayList;
import java.util.List;

// khusus baca/tulis tabel scanned_foods (histori hasil scan yg udah disimpen ke hp)
public class ScannedFoodDao {

    private final DatabaseHelper helper;

    public ScannedFoodDao(Context context) {
        this.helper = DatabaseHelper.getInstance(context);
    }

    public long insert(String displayName, String imagePath, String resultJson, int totalCalories) {
        SQLiteDatabase db = helper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(DatabaseHelper.COL_DISPLAY_NAME, displayName);
        cv.put(DatabaseHelper.COL_IMAGE_PATH, imagePath);
        cv.put(DatabaseHelper.COL_RESULT_JSON, resultJson);
        cv.put(DatabaseHelper.COL_TOTAL_CALORIES, totalCalories);
        cv.put(DatabaseHelper.COL_TIMESTAMP, System.currentTimeMillis());
        return db.insert(DatabaseHelper.TABLE_SCANNED_FOODS, null, cv);
    }

    public void delete(long id) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.delete(DatabaseHelper.TABLE_SCANNED_FOODS, DatabaseHelper.COL_FOOD_ID + "=?",
                new String[]{String.valueOf(id)});
    }

    public List<ScannedFoodModel> getRecent(int limit) {
        List<ScannedFoodModel> result = new ArrayList<ScannedFoodModel>();
        SQLiteDatabase db = helper.getReadableDatabase();
        Cursor c = db.query(DatabaseHelper.TABLE_SCANNED_FOODS, null, null, null, null, null,
                DatabaseHelper.COL_TIMESTAMP + " DESC", String.valueOf(limit));
        try {
            while (c.moveToNext()) {
                result.add(fromCursor(c));
            }
        } finally {
            c.close();
        }
        return result;
    }

    public ScannedFoodModel getById(long id) {
        SQLiteDatabase db = helper.getReadableDatabase();
        Cursor c = db.query(DatabaseHelper.TABLE_SCANNED_FOODS, null, DatabaseHelper.COL_FOOD_ID + "=?",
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

    private ScannedFoodModel fromCursor(Cursor c) {
        ScannedFoodModel model = new ScannedFoodModel();
        model.setId(c.getLong(c.getColumnIndexOrThrow(DatabaseHelper.COL_FOOD_ID)));
        model.setDisplayName(c.getString(c.getColumnIndexOrThrow(DatabaseHelper.COL_DISPLAY_NAME)));
        model.setImagePath(c.getString(c.getColumnIndexOrThrow(DatabaseHelper.COL_IMAGE_PATH)));
        model.setResultJson(c.getString(c.getColumnIndexOrThrow(DatabaseHelper.COL_RESULT_JSON)));
        model.setTotalCalories(c.getInt(c.getColumnIndexOrThrow(DatabaseHelper.COL_TOTAL_CALORIES)));
        model.setTimestamp(c.getLong(c.getColumnIndexOrThrow(DatabaseHelper.COL_TIMESTAMP)));
        return model;
    }
}
