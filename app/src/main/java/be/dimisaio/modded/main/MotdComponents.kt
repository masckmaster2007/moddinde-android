package be.dimisaio.modded.main

import android.util.Log
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.core.os.ConfigurationCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.coroutines.executeAsync
import java.io.IOException
import java.util.concurrent.TimeUnit

private const val TAG = "MotdIndicator"
private const val MOTD_URL = "https://dogcheck.dimisaio.be/news.php"
private const val DEFAULT_MOTD_LANGUAGE = "en"

private val motdHttpClient by lazy {
    OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()
}

private suspend fun fetchMotd(language: String): String? = withContext(Dispatchers.IO) {
    val request = Request.Builder()
        .url("$MOTD_URL?language=$language")
        .build()

    try {
        motdHttpClient.newCall(request).executeAsync().use { response ->
            if (response.code != 200) {
                Log.w(TAG, "unexpected response ${response.code} fetching MOTD ($language)")
                return@withContext null
            }

            response.body.string().trim().takeIf { it.isNotEmpty() }
        }
    } catch (e: IOException) {
        Log.w(TAG, "failed to fetch MOTD ($language)", e)
        null
    }
}

/**
 * Shows the current message-of-the-day from dogcheck.dimisaio.be, in the
 * device's language when available, falling back to English. Renders
 * nothing if there's no MOTD to show or the request fails.
 */
@Composable
fun MotdIndicator(modifier: Modifier = Modifier) {
    val configuration = LocalConfiguration.current
    val language = remember(configuration) {
        val locale = ConfigurationCompat.getLocales(configuration)[0]
        locale?.language?.ifBlank { null } ?: DEFAULT_MOTD_LANGUAGE
    }

    var motd by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(language) {
        motd = fetchMotd(language)
            ?: if (language != DEFAULT_MOTD_LANGUAGE) fetchMotd(DEFAULT_MOTD_LANGUAGE) else null
    }

    val currentMotd = motd
    if (!currentMotd.isNullOrBlank()) {
        ElevatedCard(modifier) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(currentMotd)
            }
        }
    }
}