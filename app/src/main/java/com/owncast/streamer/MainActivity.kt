package com.owncast.streamer

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private lateinit var btnStream: Button
    private lateinit var tvStatus: TextView
    private lateinit var tvInfo: TextView
    private lateinit var btnSettings: Button

    private val handler = Handler(Looper.getMainLooper())

    private val statusReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context, intent: Intent) {
            tvStatus.text = intent.getStringExtra(KEY_STATUS) ?: return
            syncButton()
        }
    }

    private val screenLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK && result.data != null)
            launchService(result.resultCode, result.data!!)
        else
            tvStatus.text = "⚠️ 用户拒绝了屏幕录制授权"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        btnStream   = findViewById(R.id.btnStream)
        tvStatus    = findViewById(R.id.tvStatus)
        tvInfo      = findViewById(R.id.tvInfo)
        btnSettings = findViewById(R.id.btnSettings)

        btnStream.setOnClickListener {
            if (StreamService.isStreaming) stopStream() else checkPermissionsAndStart()
        }
        btnSettings.setOnClickListener {
            if (StreamService.isStreaming)
                Toast.makeText(this, "推流中无法修改设置，请先停止推流", Toast.LENGTH_SHORT).show()
            else
                startActivity(Intent(this, SettingsActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        updateInfoText()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
            registerReceiver(statusReceiver, IntentFilter(ACTION_STATUS), RECEIVER_NOT_EXPORTED)
        else
            @Suppress("UnspecifiedRegisterReceiverFlag")
            registerReceiver(statusReceiver, IntentFilter(ACTION_STATUS))
        handler.post(pollRunnable)
    }

    override fun onPause() {
        super.onPause()
        unregisterReceiver(statusReceiver)
        handler.removeCallbacks(pollRunnable)
    }

    private fun updateInfoText() {
        val url     = StreamConfig.getRtmpUrl(this)
        val kbps    = StreamConfig.getVideoKbps(this)
        val fps     = StreamConfig.getFps(this)
        val audio   = StreamConfig.getAudioKbps(this)
        val resW    = StreamConfig.getResWidth(this)
        val resH    = StreamConfig.getResHeight(this)
        val camOn   = StreamConfig.getCameraOn(this)
        val camFace = if (StreamConfig.getCameraFront(this)) "前置" else "后置"
        val shortUrl = if (url.length > 46) url.take(43) + "…" else url
        val camLabel = if (camOn) " · ${camFace}摄像头" else ""
        tvInfo.text = "$shortUrl\n${resW}×${resH} · ${kbps}kbps · ${fps}fps · 音频${audio}kbps$camLabel"
    }

    private val pollRunnable = object : Runnable {
        override fun run() {
            syncButton()
            tvStatus.text = StreamService.statusText
            handler.postDelayed(this, 1000)
        }
    }

    private fun syncButton() {
        val on = StreamService.isStreaming
        btnStream.text = if (on) "⏹  停止推流" else "▶  开始推流"
        btnStream.backgroundTintList = android.content.res.ColorStateList.valueOf(
            if (on) getColor(R.color.color_stop) else getColor(R.color.color_start)
        )
        btnSettings.isEnabled = !on
        btnSettings.alpha = if (on) 0.4f else 1.0f
    }

    private fun checkPermissionsAndStart() {
        val needed = buildList {
            add(Manifest.permission.RECORD_AUDIO)
            if (StreamConfig.getCameraOn(this@MainActivity)) add(Manifest.permission.CAMERA)
        }
        val missing = needed.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isEmpty()) requestScreenCapture()
        else ActivityCompat.requestPermissions(this, missing.toTypedArray(), REQ_PERM)
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQ_PERM && grantResults.all { it == PackageManager.PERMISSION_GRANTED })
            requestScreenCapture()
        else
            tvStatus.text = "⚠️ 缺少必要权限"
    }

    private fun requestScreenCapture() {
        val mgr = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        screenLauncher.launch(mgr.createScreenCaptureIntent())
    }

    private fun launchService(resultCode: Int, data: Intent) {
        val intent = Intent(this, StreamService::class.java).apply {
            action = StreamService.ACTION_START
            putExtra(StreamService.EXTRA_RESULT_CODE, resultCode)
            putExtra(StreamService.EXTRA_DATA, data)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(intent)
        else startService(intent)
        tvStatus.text = "⏳ 正在连接…"
        syncButton()
    }

    private fun stopStream() {
        startService(Intent(this, StreamService::class.java).apply { action = StreamService.ACTION_STOP })
        tvStatus.text = "⚫ 停止中…"
        syncButton()
    }

    companion object { private const val REQ_PERM = 200 }
}
