package com.dhlee.mindpath.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [MeditationSessionEntity::class, TouchRecordEntity::class], version = 3)
abstract class AppDatabase : RoomDatabase() {
    abstract fun meditationDao(): MeditationDao

    companion object {
        // v1 -> v2 (앱 1.1.0): 세션에 자유 모드 여부 컬럼 추가
        // 이게 없으면 기존 사용자가 업데이트하는 순간 Room 스키마 불일치로 앱이 바로 종료됨
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE meditation_sessions ADD COLUMN isFreeMode INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        // v2 -> v3 (7일 가이드): 세션이 가이드 몇 일차였는지 기록하는 컬럼 추가
        // 기존 기록은 모두 일반 세션이므로 NULL로 둠 (Entity의 Int? = null, defaultValue 없음과 일치)
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE meditation_sessions ADD COLUMN guideDay INTEGER"
                )
            }
        }

        @Volatile
        private var INSTANCE: AppDatabase? = null

        @Synchronized
        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "mindpath-database"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}