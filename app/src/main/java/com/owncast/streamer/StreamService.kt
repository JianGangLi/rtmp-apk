package com.owncast.streamer

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.hardware.camera2.CameraCharacteristics
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.pedro.rtmp.utils.ConnectCheckerRtmp
import com.pedro.rtplibrary.rtmp.RtmpDisplay
import com.pedro.rtplibrary.view.OpenGlView

class StreamService : Service(), ConnectCheckerRtmp {

    companion object {
        const val ACTION_START      = "ACTION_START"
        const val ACTION_STOP       = "ACTION_STOP"
        const val EXTRA_RESULT_CODE = "resultCode"
        const val EXTRA_DATA        = "data"

        @Volatile var isStreaming = false
        @Volatile var statusText  = "未推流"
        @Volatile var bitrateKbps = 0L
    }

    private val CHANNEL_ID      = "owncast_stream_ch"
    private val NOTIFICATION_ID = 101
    private var rtmpDisplay: RtmpDisplay? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        // 传 true = 开启音频（包含系统声音 + 麦克风混音）
        rtmpDisplay = RtmpDisplay(this, true, this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> handleStart(intent)
            ACTION_STOP  -> handleStop()
        }
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        rtmpDisplay?.stopStream()
        rtmpDisplay?.stopPreview()
        isStreaming = false
    }

    private fun handleStart(intent: Intent) {
        val resultCode  = intent.getIntExtra(EXTRA_RESULT_CODE, -1)
        val data        = intent.getParcelableExtra<Intent>(EXTRA_DATA) ?: return

        // 读取最新设置
        val url         = StreamConfig.getRtmpUrl(this)
        val videoKbps   = StreamConfig.getVideoKbps(this)
        val fps         = StreamConfig.getFps(this)
        val audioKbps   = StreamConfig.getAudioKbps(this)
        val resW        = StreamConfig.getResWidth(this)
        val resH        = StreamConfig.getResHeight(this)
        val cameraOn    = StreamConfig.getCameraOn(this)
        val cameraFront = StreamConfig.getCameraFront(this)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_ID, buildNotification("⏳ 正在连接…"),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        } else {
            startForeground(NOTIFICATION_ID, buildNotification("⏳ 正在连接…"))
        }

        rtmpDisplay?.setIntentResult(resultCode, data)

        val audioOk = rtmpDisplay?.prepareAudio(
            audioKbps * 1024, 44100, true, false, false
        ) ?: false

        val videoOk = rtmpDisplay?.prepareVideo(
            resW, resH, fps, videoKbps * 1024,
            0,   // rotation
            320  // dpi
        ) ?: false

        if (audioOk && videoOk) {
            // 如果开启了摄像头叠加
            if (cameraOn) {
                try {
                    val facing = if (cameraFront)
                        CameraCharacteristics.LENS_FACING_FRONT
                    else
                        CameraCharacteristics.LENS_FACING_BACK
                    // RtmpDisplay 在 Android 上无法直接叠加摄像头画面（需要 SurfaceView）
                    // 此处通过 startPreview 以 OpenGl 混合方式启用摄像头
                    rtmpDisplay?.startPreview(facing)
                } catch (e: Exception) {
                    // 摄像头启动失败不影响屏幕推流，继续
                }
            }
            rtmpDisplay?.startStream(url)
            isStreaming = true
            statusText  = "⏳ 连接中…"
            updateNotification(statusText)
        } else {
            statusText = "❌ 编码器初始化失败"
            broadcast(statusText)
            stopSelf()
        }
    }

    private fun handleStop() {
        rtmpDisplay?.stopStream()
        rtmpDisplay?.stopPreview()
        isStreaming  = false
        bitrateKbps  = 0L
        statusText   = "⚫ 已停止"
        broadcast(statusText)
        stopForeground(true)
        stopSelf()
    }

    // ---- ConnectCheckerRtmp ----

    override fun onConnectionSuccessRtmp() {
        isStreaming = true
        statusText  = "🟢 推流中"
        broadcast(statusText); updateNotification(statusText)
    }

    override fun onConnectionFailedRtmp(reason: String) {
        isStreaming = false
        statusText  = "❌ 连接失败: $reason"
        broadcast(statusText)
        stopForeground(true); stopSelf()
    }

    override fun onNewBitrateRtmp(bitrate: Long) {
        bitrateKbps = bitrate / 1000
        statusText  = "🟢 推流中  $bitrateKbps kbps"
        broadcast(statusText); updateNotification(statusText)
    }

    override fun onDisconnectRtmp() {
        isStreaming = false; bitrateKbps = 0L
        statusText  = "🔴 连接断开"
        broadcast(statusText)
        stopForeground(true); stopSelf()
    }

    override fun onAuthErrorRtmp()   {}
    override fun onAuthSuccessRtmp() {}

    // ---- 工具 ----

    private fun broadcast(status: String) =
        sendBroadcast(Intent(ACTION_STATUS).putExtra(KEY_STATUS, status))

    private fun updateNotification(text: String) =
        getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, buildNotification(text))

    private fun buildNotification(status: String): Notification {
        val stopPi = PendingIntent.getService(this, 0,
            Intent(this, StreamService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val openPi = PendingIntent.getActivity(this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Owncast 推流")
            .setContentText(status)
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .setContentIntent(openPi)
            .addAction(android.R.drawable.ic_delete, "停止推流", stopPi)
            .setOngoing(true).build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(CHANNEL_ID, "直播推流状态",
                NotificationManager.IMPORTANCE_LOW).apply { description = "显示推流运行状态" }
            getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
        }
    }
}

const val ACTION_STATUS = "com.owncast.streamer.STATUS"
const val KEY_STATUS    = "status"
