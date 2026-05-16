package io.github.mobdev.session

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "credentials")

data class StoredCredentials(
    val username: String,
    val password: String,
)

/**
 * сохраняет логин и пароль на устройстве (DataStore).
 * при следующем запуске можно пропустить экран входа и снова вызвать POST /login.
 */
class CredentialsStore(private val context: Context) {

    val credentials: Flow<StoredCredentials?> = context.dataStore.data.map { prefs ->
        val name = prefs[KEY_USERNAME]
        val pwd = prefs[KEY_PASSWORD]
        if (!name.isNullOrBlank() && !pwd.isNullOrBlank()) {
            StoredCredentials(name, pwd)
        } else {
            null
        }
    }

    // сохранить логин и пароль после успешного входа
    suspend fun save(username: String, password: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_USERNAME] = username
            prefs[KEY_PASSWORD] = password
        }
    }

    companion object {
        private val KEY_USERNAME = stringPreferencesKey("username")
        private val KEY_PASSWORD = stringPreferencesKey("password")
    }
}
