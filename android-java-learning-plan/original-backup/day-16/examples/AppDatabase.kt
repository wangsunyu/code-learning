package com.example.day16

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Room 数据库示例：包含 Article 普通表和 ArticleFts 全文搜索虚拟表。
 */
@Database(entities = [Article::class, ArticleFts::class], version = 2)
abstract class AppDatabase : RoomDatabase() {
    abstract fun articleDao(): ArticleDao
}

/**
 * 从 v1（仅 Article 表）升级到 v2（增加 ArticleFts 表）的 Migration。
 */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE VIRTUAL TABLE IF NOT EXISTS article_fts USING fts4(" +
                    "title TEXT, content TEXT, content_entity='articles'" +
                    ")"
        )
    }
}
