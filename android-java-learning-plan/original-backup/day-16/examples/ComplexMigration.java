package com.example.day16;

import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

public class ComplexMigration {

    public static final Migration MIGRATION_1_2 = new Migration(1, 2) {
        @Override
        public void migrate(SupportSQLiteDatabase db) {
            db.beginTransaction();
            try {
                // 1. 创建 phone_numbers 表
                db.execSQL("CREATE TABLE IF NOT EXISTS phone_numbers (" +
                        "user_id INTEGER NOT NULL, " +
                        "phone TEXT, " +
                        "type TEXT DEFAULT 'mobile' NOT NULL, " +
                        "PRIMARY KEY(user_id, phone), " +
                        "FOREIGN KEY(user_id) REFERENCES user(id) ON DELETE CASCADE)");

                // 2. 迁移旧数据
                db.execSQL("INSERT INTO phone_numbers (user_id, phone, type) " +
                        "SELECT id, phone, 'mobile' FROM user WHERE phone IS NOT NULL");

                // 3. 重建 user 表（去掉 phone 列）
                db.execSQL("CREATE TABLE user_new (id INTEGER PRIMARY KEY NOT NULL, name TEXT, email TEXT)");
                db.execSQL("INSERT INTO user_new (id, name, email) SELECT id, name, email FROM user");
                db.execSQL("DROP TABLE user");
                db.execSQL("ALTER TABLE user_new RENAME TO user");

                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }
        }
    };
}
