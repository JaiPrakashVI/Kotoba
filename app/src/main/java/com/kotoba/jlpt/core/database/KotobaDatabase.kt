package com.kotoba.jlpt.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        KanjiEntity::class,
        VocabularyEntity::class,
        StrokeEntity::class,
        DeckEntity::class,
        DeckCardEntity::class,
        ReviewStateEntity::class,
        ReviewHistoryEntity::class,
        DailyProgressEntity::class,
        FavoriteEntity::class,
        WidgetConfigurationEntity::class,
        WritingProgressEntity::class,
        StudyGoalEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class KotobaDatabase : RoomDatabase() {
    abstract fun kanjiDao(): KanjiDao
    abstract fun vocabularyDao(): VocabularyDao
    abstract fun strokeDao(): StrokeDao
    abstract fun deckDao(): DeckDao
    abstract fun reviewDao(): ReviewDao
    abstract fun progressDao(): ProgressDao
    abstract fun favoriteDao(): FavoriteDao
    abstract fun widgetConfigDao(): WidgetConfigDao
    abstract fun studyGoalDao(): StudyGoalDao

    companion object {
        const val DB_NAME = "kotoba_local.db"

        @Volatile
        private var instance: KotobaDatabase? = null

        fun getInstance(context: Context): KotobaDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    KotobaDatabase::class.java,
                    DB_NAME,
                ).build().also { instance = it }
            }
    }
}
