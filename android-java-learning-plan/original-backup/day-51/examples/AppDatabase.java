package com.example.day51;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

import com.example.core.db.entity.FeedItemEntity;
import com.example.core.db.entity.SearchHistoryEntity;

/**
 * 应用数据库，版本号为 2，包含 FeedItem 和 SearchHistory 两张表。
 */
@Database(entities = {FeedItemEntity.class, SearchHistoryEntity.class}, version = 2, exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {

    public abstract CollectionDao collectionDao();

    /**
     * 从版本 1 升级到 2：为 feed_item 表新增 source 列（String，默认空字符串）。
     */
    public static final Migration MIGRATION_1_2 = new Migration(1, 2) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE feed_item ADD COLUMN source TEXT NOT NULL DEFAULT ''");
        }
    };
}
