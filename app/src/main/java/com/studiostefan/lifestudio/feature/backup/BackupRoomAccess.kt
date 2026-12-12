package com.studiostefan.lifestudio.feature.backup

import androidx.room.withTransaction
import com.studiostefan.lifestudio.core.data.AppDatabase

internal suspend fun AppDatabase.exportSnapshot(): RoomBackupSnapshot = withTransaction {
    val dao = calendarDao()
    RoomBackupSnapshot(
        dao.allFamilies(), dao.allCategories(), dao.allValues(), dao.allRecents(), dao.allEvents(),
        dao.allRecurrenceRules(), dao.allOccurrenceExceptions(), dao.allNotesSnapshot(), dao.noteImages(),
        dao.allDailyReviews(), dao.allDailyReviewConfig(), dao.allAutomaticLocations(), dao.consolidatedWeather()
    )
}

internal suspend fun AppDatabase.replaceWith(snapshot: RoomBackupSnapshot) = withTransaction {
    val dao = calendarDao()
    dao.deleteAllExceptions(); dao.deleteAllRules(); dao.deleteAllEvents()
    dao.deleteAllWeather(); dao.deleteAllAutomaticLocations()
    dao.deleteAllReviewConfigs(); dao.deleteAllReviews(); dao.deleteAllNotes(); dao.deleteAllImages()
    dao.deleteAllRecents(); dao.deleteAllValues(); dao.deleteAllCategories(); dao.deleteAllFamilies()
    dao.insertFamilies(snapshot.families)
    dao.insertCategories(snapshot.categories)
    dao.insertValues(snapshot.values)
    dao.insertRecents(snapshot.recents)
    dao.insertEvents(snapshot.events)
    dao.insertRules(snapshot.rules)
    dao.insertExceptions(snapshot.exceptions)
    dao.insertNotes(snapshot.notes)
    dao.insertImages(snapshot.images.map { it.copy(isCommitted = true) })
    dao.insertReviews(snapshot.reviews)
    dao.insertReviewConfigs(snapshot.reviewConfiguration)
    dao.insertAutomaticLocations(snapshot.automaticLocations)
    dao.insertDailyWeather(snapshot.consolidatedWeather)
}
