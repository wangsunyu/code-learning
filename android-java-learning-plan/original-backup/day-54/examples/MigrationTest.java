package com.example.day54;

import androidx.room.testing.MigrationTestHelper;
import androidx.sqlite.db.SupportSQLiteDatabase;
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.IOException;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * Room 迁移测试示例：验证从版本 1 到 2 的 schema 变更不会丢失数据。
 */
@RunWith(AndroidJUnit4.class)
public class MigrationTest {

    private static final String TEST_DB = "migration-test";

    @Rule
    public MigrationTestHelper helper = new MigrationTestHelper(
            InstrumentationRegistry.getInstrumentation(),
            AppDatabase.class.getCanonicalName(),
            new FrameworkSQLiteOpenHelperFactory()
    );

    @Test
    public void migrate1To2() throws IOException {
        // 创建版本 1 的数据库并插入测试数据
        SupportSQLiteDatabase db = helper.createDatabase(TEST_DB, 1);
        db.execSQL("INSERT INTO article (id, title) VALUES (1, 'News Title')");
        db.close();

        // 运行迁移并验证 schema
        db = helper.runMigrationsAndValidate(TEST_DB, 2, true, AppDatabase.MIGRATION_1_2);
        android.database.Cursor cursor = db.query("SELECT * FROM article WHERE id = 1");
        assertTrue(cursor.moveToFirst());
        assertEquals("News Title", cursor.getString(cursor.getColumnIndexOrThrow("title")));
        assertEquals("", cursor.getString(cursor.getColumnIndexOrThrow("source")));
        cursor.close();
    }
}
