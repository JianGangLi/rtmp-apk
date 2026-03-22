package com.owncast.streamer

import android.os.Bundle
import android.view.MenuItem
import android.widget.*
import androidx.appcompat.app.AppCompatActivity

class SettingsActivity : AppCompatActivity() {

    private lateinit var etUrl: EditText
    private lateinit var spinnerRes: Spinner
    private lateinit var spinnerVideo: Spinner
    private lateinit var spinnerFps: Spinner
    private lateinit var spinnerAudio: Spinner
    private lateinit var switchCamera: Switch
    private lateinit var rowCameraFace: LinearLayout
    private lateinit var rgCameraFace: RadioGroup
    private lateinit var rbFront: RadioButton
    private lateinit var rbBack: RadioButton
    private lateinit var btnSave: Button
    private lateinit var tvPreview: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        supportActionBar?.apply {
            title = "推流设置"
            setDisplayHomeAsUpEnabled(true)
        }

        etUrl        = findViewById(R.id.etUrl)
        spinnerRes   = findViewById(R.id.spinnerRes)
        spinnerVideo = findViewById(R.id.spinnerVideo)
        spinnerFps   = findViewById(R.id.spinnerFps)
        spinnerAudio = findViewById(R.id.spinnerAudio)
        switchCamera = findViewById(R.id.switchCamera)
        rowCameraFace= findViewById(R.id.rowCameraFace)
        rgCameraFace = findViewById(R.id.rgCameraFace)
        rbFront      = findViewById(R.id.rbFront)
        rbBack       = findViewById(R.id.rbBack)
        btnSave      = findViewById(R.id.btnSave)
        tvPreview    = findViewById(R.id.tvPreview)

        setupSpinners()
        loadCurrentValues()

        // 摄像头开关 → 控制前后摄像头行的显示
        switchCamera.setOnCheckedChangeListener { _, checked ->
            rowCameraFace.visibility = if (checked) android.view.View.VISIBLE else android.view.View.GONE
            updatePreview()
        }

        val anyChange = spinnerListener { updatePreview() }
        spinnerRes.onItemSelectedListener   = anyChange
        spinnerVideo.onItemSelectedListener = anyChange
        spinnerFps.onItemSelectedListener   = anyChange
        spinnerAudio.onItemSelectedListener = anyChange
        rgCameraFace.setOnCheckedChangeListener { _, _ -> updatePreview() }

        etUrl.addTextChangedListener(object : android.text.TextWatcher {
            override fun afterTextChanged(s: android.text.Editable?) = updatePreview()
            override fun beforeTextChanged(s: CharSequence?, st: Int, c: Int, af: Int) {}
            override fun onTextChanged(s: CharSequence?, st: Int, b: Int, c: Int) {}
        })

        btnSave.setOnClickListener { save() }
    }

    private fun setupSpinners() {
        fun makeAdapter(items: List<String>) = ArrayAdapter(
            this, android.R.layout.simple_spinner_item, items
        ).also { it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }

        spinnerRes.adapter   = makeAdapter(StreamConfig.RESOLUTION_OPTIONS.map { it.third })
        spinnerVideo.adapter = makeAdapter(StreamConfig.VIDEO_KBPS_OPTIONS.map { it.second })
        spinnerFps.adapter   = makeAdapter(StreamConfig.FPS_OPTIONS.map { it.second })
        spinnerAudio.adapter = makeAdapter(StreamConfig.AUDIO_KBPS_OPTIONS.map { it.second })
    }

    private fun loadCurrentValues() {
        etUrl.setText(StreamConfig.getRtmpUrl(this))

        // 分辨率
        val curW = StreamConfig.getResWidth(this)
        val curH = StreamConfig.getResHeight(this)
        val resIdx = StreamConfig.RESOLUTION_OPTIONS.indexOfFirst { it.first == curW && it.second == curH }
        spinnerRes.setSelection(if (resIdx >= 0) resIdx else 1) // 默认 720p

        // 视频码率
        val curVideo = StreamConfig.getVideoKbps(this)
        val videoIdx = StreamConfig.VIDEO_KBPS_OPTIONS.indexOfFirst { it.first == curVideo }
        spinnerVideo.setSelection(if (videoIdx >= 0) videoIdx else 4) // 默认 2500

        // 帧率
        val curFps = StreamConfig.getFps(this)
        val fpsIdx = StreamConfig.FPS_OPTIONS.indexOfFirst { it.first == curFps }
        spinnerFps.setSelection(if (fpsIdx >= 0) fpsIdx else 3) // 默认 30

        // 音频码率
        val curAudio = StreamConfig.getAudioKbps(this)
        val audioIdx = StreamConfig.AUDIO_KBPS_OPTIONS.indexOfFirst { it.first == curAudio }
        spinnerAudio.setSelection(if (audioIdx >= 0) audioIdx else 2) // 默认 128

        // 摄像头
        val cameraOn = StreamConfig.getCameraOn(this)
        switchCamera.isChecked = cameraOn
        rowCameraFace.visibility = if (cameraOn) android.view.View.VISIBLE else android.view.View.GONE
        if (StreamConfig.getCameraFront(this)) rbFront.isChecked = true
        else rbBack.isChecked = true

        updatePreview()
    }

    private fun updatePreview() {
        val res   = StreamConfig.RESOLUTION_OPTIONS.getOrNull(spinnerRes.selectedItemPosition)
        val video = StreamConfig.VIDEO_KBPS_OPTIONS.getOrNull(spinnerVideo.selectedItemPosition)?.first ?: 2500
        val fps   = StreamConfig.FPS_OPTIONS.getOrNull(spinnerFps.selectedItemPosition)?.first ?: 30
        val audio = StreamConfig.AUDIO_KBPS_OPTIONS.getOrNull(spinnerAudio.selectedItemPosition)?.first ?: 128
        val total = video + audio

        val resLabel  = res?.let { "${it.first}×${it.second}" } ?: "-"
        val camLabel  = if (switchCamera.isChecked)
            if (rbFront.isChecked) "前置摄像头叠加" else "后置摄像头叠加"
        else "纯屏幕（无摄像头）"

        // 码率与分辨率匹配提示
        val hint = when {
            res == null -> ""
            res.first >= 2560 && video < 8000 -> "⚠️ 1440p 建议码率 ≥ 8000 kbps"
            res.first >= 1920 && video < 4000 -> "⚠️ 1080p 建议码率 ≥ 4000 kbps"
            res.first >= 1280 && video < 2000 -> "⚠️ 720p 建议码率 ≥ 2000 kbps"
            res.first <= 854  && video > 3000 -> "ℹ️ 480p 用这么高的码率有点浪费"
            else -> "✅ 码率与分辨率匹配良好"
        }

        tvPreview.text = "分辨率：$resLabel   帧率：${fps} fps\n" +
                "总带宽：$total kbps ≈ ${total / 8} KB/s\n" +
                "摄像头：$camLabel\n$hint"
    }

    private fun save() {
        val url   = etUrl.text.toString().trim()
        val res   = StreamConfig.RESOLUTION_OPTIONS.getOrNull(spinnerRes.selectedItemPosition)
        val video = StreamConfig.VIDEO_KBPS_OPTIONS.getOrNull(spinnerVideo.selectedItemPosition)?.first ?: 2500
        val fps   = StreamConfig.FPS_OPTIONS.getOrNull(spinnerFps.selectedItemPosition)?.first ?: 30
        val audio = StreamConfig.AUDIO_KBPS_OPTIONS.getOrNull(spinnerAudio.selectedItemPosition)?.first ?: 128

        if (url.isEmpty()) {
            Toast.makeText(this, "⚠️ 请填写推流地址", Toast.LENGTH_SHORT).show(); return
        }
        if (!url.startsWith("rtmp://") && !url.startsWith("rtmps://")) {
            Toast.makeText(this, "⚠️ 地址应以 rtmp:// 或 rtmps:// 开头", Toast.LENGTH_SHORT).show(); return
        }

        StreamConfig.save(
            ctx         = this,
            url         = url,
            videoKbps   = video,
            fps         = fps,
            audioKbps   = audio,
            resW        = res?.first  ?: 1280,
            resH        = res?.second ?: 720,
            cameraOn    = switchCamera.isChecked,
            cameraFront = rbFront.isChecked
        )
        Toast.makeText(this, "✅ 设置已保存", Toast.LENGTH_SHORT).show()
        finish()
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) { finish(); return true }
        return super.onOptionsItemSelected(item)
    }

    private fun spinnerListener(onChange: () -> Unit) =
        object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: android.view.View?, pos: Int, id: Long) = onChange()
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }
}
