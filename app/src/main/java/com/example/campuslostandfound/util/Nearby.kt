package com.example.campuslostandfound.util

import android.Manifest
import android.annotation.SuppressLint
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.location.*
import android.os.*
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.campuslostandfound.MainActivity
import com.example.campuslostandfound.data.*
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.*
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.*

@Serializable
data class NearbyRow(val id: Long, val title: String, val content: String, @SerialName("student_id") val studentId: String,
    @SerialName("is_read") val isRead: Boolean = false, @SerialName("created_at") val createdAt: String = "")

object Nearby {
    private var started = false
    private var listening = false
    private var last: Location? = null
    private val listener = LocationListener { last = it }

    @SuppressLint("MissingPermission")
    fun start(context: Context) {
        if (started) return
        started = true
        val app = context.applicationContext
        val manager = app.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val notifier = app.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) notifier.createNotificationChannel(
            NotificationChannel("nearby", "Nearby posts", NotificationManager.IMPORTANCE_HIGH))
        CoroutineScope(Dispatchers.IO).launch {
            while (true) {
                try {
                    if (!listening && ContextCompat.checkSelfPermission(app, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                        manager.getProviders(true).forEach { manager.requestLocationUpdates(it, 10000L, 0f, listener, Looper.getMainLooper()) }
                        listening = true
                    }
                    val me = UserRepositoryInstance.currentUser.value?.studentId
                    if (me != null) {
                        last?.let { l ->
                            if (l.accuracy <= 50) SupabaseClient.client.postgrest.rpc("update_location",
                                buildJsonObject { put("sid", me); put("lat", l.latitude); put("lng", l.longitude) })
                        }
                        val rows = SupabaseClient.client.from("notification")
                            .select { filter { eq("student_id", me); eq("delivered", false) } }.decodeList<NearbyRow>()
                        rows.forEach { row ->
                            val open = PendingIntent.getActivity(app, 0, Intent(app, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
                            notifier.notify(row.id.toInt(), NotificationCompat.Builder(app, "nearby")
                                .setSmallIcon(app.applicationInfo.icon).setContentTitle(row.title).setContentText(row.content)
                                .setStyle(NotificationCompat.BigTextStyle().bigText(row.content))
                                .setContentIntent(open).setAutoCancel(true).build())
                            SupabaseClient.client.from("notification").update({ set("delivered", true) }) { filter { eq("id", row.id) } }
                        }
                    }
                } catch (e: Exception) {
                    Log.e("Nearby", "${e.message}")
                }
                delay(10000L)
            }
        }
    }
}

@Composable
fun NearbyPermissions() {
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {}
    LaunchedEffect(Unit) {
        val wanted = mutableListOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
        if (Build.VERSION.SDK_INT >= 33) wanted.add(Manifest.permission.POST_NOTIFICATIONS)
        launcher.launch(wanted.toTypedArray())
    }
}
