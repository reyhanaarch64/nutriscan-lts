package com.nutriscan.beta.db;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "database_main.db";
    private static final int DB_VERSION = 1;

    public static final String TABLE_API_KEYS = "api_keys";
    public static final String COL_ID = "_id";
    public static final String COL_PROVIDER = "provider";
    public static final String COL_API_KEY = "api_key";
    public static final String COL_MODEL_NAME = "model_name";
    public static final String COL_ACTIVE = "active";
    public static final String COL_CREATED_AT = "created_at";

    public static final String TABLE_SCANNED_FOODS = "scanned_foods";
    public static final String COL_FOOD_ID = "_id";
    public static final String COL_DISPLAY_NAME = "display_name";
    public static final String COL_IMAGE_PATH = "image_path";
    public static final String COL_RESULT_JSON = "result_json";
    public static final String COL_TOTAL_CALORIES = "total_calories";
    public static final String COL_TIMESTAMP = "timestamp";

    private static DatabaseHelper instance;

    public static synchronized DatabaseHelper getInstance(Context context) {
        if (instance == null) {
            instance = new DatabaseHelper(context.getApplicationContext());
        }
        return instance;
    }

    private DatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE_API_KEYS + " (" +
                COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_PROVIDER + " TEXT NOT NULL, " +
                COL_API_KEY + " TEXT NOT NULL, " +
                COL_MODEL_NAME + " TEXT, " +
                COL_ACTIVE + " INTEGER NOT NULL DEFAULT 1, " +
                COL_CREATED_AT + " INTEGER NOT NULL" +
                ")");

        db.execSQL("CREATE TABLE " + TABLE_SCANNED_FOODS + " (" +
                COL_FOOD_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_DISPLAY_NAME + " TEXT, " +
                COL_IMAGE_PATH + " TEXT, " +
                COL_RESULT_JSON + " TEXT, " +
                COL_TOTAL_CALORIES + " INTEGER DEFAULT 0, " +
                COL_TIMESTAMP + " INTEGER NOT NULL" +
                ")");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // belum ada migrasi, versi 1 masih yg pertama
    }
}
