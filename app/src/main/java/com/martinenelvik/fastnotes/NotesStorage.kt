package com.martinenelvik.fastnotes

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "fastnotes")

object NotesStorage {
    private val NOTES_KEY = stringPreferencesKey("notes_json")

    fun notesJsonFlow(context: Context): Flow<String> =
        context.dataStore.data.map { prefs -> prefs[NOTES_KEY] ?: "[]" }

    suspend fun saveNotesJson(context: Context, json: String) {
        context.dataStore.edit { prefs ->
            prefs[NOTES_KEY] = json
        }
    }
}
