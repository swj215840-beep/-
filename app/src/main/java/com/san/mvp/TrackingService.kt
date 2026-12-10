package com.san.mvp

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class TrackingService : Service(), LocationListener {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()
    private lateinit var locations: LocationManager
    private var hikeId: Long? = null

    override fun onCreate() {
        super.onCreate()
        locations = getSystemService(LocationManager::class.java)
        getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel("tracking", "산행 기록", NotificationManager.IMPORTANCE_LOW))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == STOP) {
            locations.removeUpdates(this)
            scope.launch {
                mutex.withLock {
                    val dao = SanDatabase.get(this@TrackingService).hikes()
                    (hikeId ?: dao.active()?.id)?.let { dao.finish(it, System.currentTimeMillis()) }
                    hikeId = null
                }
                stopSelf()
            }
            return START_NOT_STICKY
        }
        val pending = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        startForeground(1, NotificationCompat.Builder(this, "tracking").setSmallIcon(android.R.drawable.ic_menu_mylocation).setContentTitle("SAN 산행 기록 중").setContentText("위치를 기록하고 있어요").setContentIntent(pending).setOngoing(true).build())
        scope.launch {
            mutex.withLock {
                val dao = SanDatabase.get(this@TrackingService).hikes()
                if (hikeId == null) hikeId = dao.active()?.id ?: dao.insertHike(Hike(startedAt = System.currentTimeMillis()))
            }
            if (ContextCompat.checkSelfPermission(this@TrackingService, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED || ContextCompat.checkSelfPermission(this@TrackingService, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                launch(Dispatchers.Main) {
                    try {
                        locations.removeUpdates(this@TrackingService)
                        val provider = if (locations.isProviderEnabled(LocationManager.GPS_PROVIDER) && ContextCompat.checkSelfPermission(this@TrackingService, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) LocationManager.GPS_PROVIDER else LocationManager.NETWORK_PROVIDER
                        locations.requestLocationUpdates(provider, 5000L, 5f, this@TrackingService)
                    } catch (_: SecurityException) { stopSelf() } catch (_: IllegalArgumentException) { stopSelf() }
                }
            } else stopSelf()
        }
        return START_STICKY
    }

    override fun onLocationChanged(location: Location) {
        scope.launch {
            mutex.withLock {
                hikeId?.let { SanDatabase.get(this@TrackingService).hikes().insertPoint(TrackPoint(hikeId = it, time = location.time, latitude = location.latitude, longitude = location.longitude, altitude = if (location.hasAltitude()) location.altitude else null, accuracy = location.accuracy)) }
            }
        }
    }
    override fun onDestroy() { locations.removeUpdates(this); scope.cancel(); super.onDestroy() }
    override fun onBind(intent: Intent?): IBinder? = null
    companion object { const val STOP = "com.san.mvp.STOP" }
}
