package com.owncast.streamer

import android.content.Context

object StreamConfig {

    private const val PREF_NAME = "stream_config"
    private const val KEY_URL         = "rtmp_url"
    private const val KEY_VIDEO_KBPS  = "video_kbps"
    private const val KEY_FPS         = "fps"
    private const val KEY_AUDIO_KBPS  = "audio_kbps"
    private const val KEY_RES_W       = "res_w"
    private const val KEY_RES_H       = "res_h"
    private const val KEY_CAMERA_ON   = "camera_on"
    private const val KEY_CAMERA_FRONT= "camera_front"

    // ---- 默认值 ----
    const val DEFAULT_URL        = "rtmp://192.168.100.1:1935/live/abc123"
    const val DEFAULT_VIDEO_KBPS = 2500
    const val DEFAULT_FPS        = 30
    const val DEFAULT_AUDIO_KBPS = 128
    const val DEFAULT_RES_W      = 1280
    const val DEFAULT_RES_H      = 720
    const val DEFAULT_CAMERA_ON  = false
    const val DEFAULT_CAMERA_FRONT = true

    // ---- 分辨率选项 (width, height, label) ----
    val RESOLUTION_OPTIONS = listOf(
        Triple(854,  480,  "480p   (854×480)   推荐码率 ≥ 800 kbps"),
        Triple(1280, 720,  "720p   (1280×720)  推荐码率 ≥ 2000 kbps"),
        Triple(1920, 1080, "1080p  (1920×1080) 推荐码率 ≥ 4000 kbps"),
        Triple(2560, 1440, "1440p  (2560×1440) 推荐码率 ≥ 8000 kbps")
    )

    // ---- 视频码率选项 ----
    val VIDEO_KBPS_OPTIONS = listOf(
        500   to "500 kbps   (极低，适合 480p 省流)",
        800   to "800 kbps   (低，480p 基础)",
        1200  to "1200 kbps  (中低，480p 流畅)",
        2000  to "2000 kbps  (中，720p 基础)",
        2500  to "2500 kbps  (中高，720p 推荐)",
        3500  to "3500 kbps  (高，720p 高质量/1080p 基础)",
        5000  to "5000 kbps  (很高，1080p 推荐)",
        8000  to "8000 kbps  (极高，1080p 高质量/1440p 基础)"
    )

    // ---- 帧率选项 ----
    val FPS_OPTIONS = listOf(
        15 to "15 fps  (省电 / 低负载)",
        24 to "24 fps  (电影风格)",
        25 to "25 fps  (PAL 标准)",
        30 to "30 fps  (标准，推荐)",
        60 to "60 fps  (流畅，高负载)"
    )

    // ---- 音频码率选项 ----
    val AUDIO_KBPS_OPTIONS = listOf(
        64  to "64 kbps   (省流量)",
        96  to "96 kbps   (中等)",
        128 to "128 kbps  (标准，推荐)",
        192 to "192 kbps  (高质量)"
    )

    // ---- 读取 ----
    fun getRtmpUrl(ctx: Context)     = prefs(ctx).getString(KEY_URL, DEFAULT_URL) ?: DEFAULT_URL
    fun getVideoKbps(ctx: Context)   = prefs(ctx).getInt(KEY_VIDEO_KBPS, DEFAULT_VIDEO_KBPS)
    fun getFps(ctx: Context)         = prefs(ctx).getInt(KEY_FPS, DEFAULT_FPS)
    fun getAudioKbps(ctx: Context)   = prefs(ctx).getInt(KEY_AUDIO_KBPS, DEFAULT_AUDIO_KBPS)
    fun getResWidth(ctx: Context)    = prefs(ctx).getInt(KEY_RES_W, DEFAULT_RES_W)
    fun getResHeight(ctx: Context)   = prefs(ctx).getInt(KEY_RES_H, DEFAULT_RES_H)
    fun getCameraOn(ctx: Context)    = prefs(ctx).getBoolean(KEY_CAMERA_ON, DEFAULT_CAMERA_ON)
    fun getCameraFront(ctx: Context) = prefs(ctx).getBoolean(KEY_CAMERA_FRONT, DEFAULT_CAMERA_FRONT)

    // ---- 写入 ----
    fun save(
        ctx: Context,
        url: String,
        videoKbps: Int,
        fps: Int,
        audioKbps: Int,
        resW: Int,
        resH: Int,
        cameraOn: Boolean,
        cameraFront: Boolean
    ) {
        prefs(ctx).edit()
            .putString(KEY_URL,          url)
            .putInt(KEY_VIDEO_KBPS,      videoKbps)
            .putInt(KEY_FPS,             fps)
            .putInt(KEY_AUDIO_KBPS,      audioKbps)
            .putInt(KEY_RES_W,           resW)
            .putInt(KEY_RES_H,           resH)
            .putBoolean(KEY_CAMERA_ON,   cameraOn)
            .putBoolean(KEY_CAMERA_FRONT,cameraFront)
            .apply()
    }

    private fun prefs(ctx: Context) =
        ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
}
