package pl.trailtracker.data.db

import androidx.room.TypeConverter

/** Enumy zapisujemy jako tekst (nazwa stałej, np. PHOTO). */
class Converters {
    @TypeConverter fun difficultyToString(value: Difficulty): String = value.name
    @TypeConverter fun stringToDifficulty(value: String): Difficulty = Difficulty.valueOf(value)
    @TypeConverter fun memoryTypeToString(value: MemoryType): String = value.name
    @TypeConverter fun stringToMemoryType(value: String): MemoryType = MemoryType.valueOf(value)
}
