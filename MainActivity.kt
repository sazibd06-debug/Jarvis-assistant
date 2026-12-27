package com.my.jarvis

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.BatteryManager
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.widget.*
import java.util.Locale

class MainActivity : Activity() {
    private lateinit var out: TextView
    private lateinit var tts: TextToSpeech

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this) { if (it == TextToSpeech.SUCCESS) tts.language = Locale("bn", "BD") }
        val title = TextView(this).apply {
            text = "◉ JARVIS"; textSize = 36f
            setTextColor(Color.CYAN); gravity = Gravity.CENTER
        }
        out = TextView(this).apply {
            text = "বলুন: টর্চ জ্বালাও, ব্যাটারি, ইউটিউব খোলো"
            textSize = 18f; setTextColor(Color.WHITE)
            gravity = Gravity.CENTER; setPadding(0, 60, 0, 60)
        }
        val input = EditText(this).apply { hint = "কমান্ড লিখুন"; setTextColor(Color.WHITE); setHintTextColor(Color.GRAY) }
        val send = Button(this).apply { text = "পাঠান"; setOnClickListener { run(input.text.toString()) } }
        val mic = Button(this).apply { text = "🎤 বলুন"; setOnClickListener { listen() } }
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(48, 48, 48, 48)
            setBackgroundColor(Color.rgb(4, 11, 24))
            listOf(title, out, input, send, mic).forEach { addView(it) }
        })
    }

    private fun listen() {
        val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD")
        try { startActivityForResult(i, 1) } catch (e: Exception) { say("ভয়েস সার্ভিস পাওয়া যায়নি") }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let { run(it) }
    }

    private fun say(s: String) {
        out.text = s
        tts.speak(s, TextToSpeech.QUEUE_FLUSH, null, "j")
    }

    private fun run(cmd: String) {
        val c = cmd.lowercase()
        when {
            listOf("টর্চ", "ফ্ল্যাশ", "torch", "flash").any { it in c } ->
                torch(!("বন্ধ" in c || "off" in c))
            "ব্যাটারি" in c || "battery" in c -> {
                val b = getSystemService(Context.BATTERY_SERVICE) as BatteryManager
                say("ব্যাটারি ${b.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)} শতাংশ")
            }
            listOf("খোলো", "খুলো", "খুলুন", "open").any { it in c } -> openApp(c)
            else -> say("এই কমান্ড এখনো শিখিনি")
        }
    }

    private fun torch(on: Boolean) {
        try {
            val m = getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val id = m.cameraIdList.first {
                m.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
            m.setTorchMode(id, on)
            say(if (on) "টর্চ জ্বালালাম" else "টর্চ বন্ধ করলাম")
        } catch (e: Exception) { say("টর্চ চালানো গেল না") }
    }

    private fun openApp(c: String) {
        var name = c
        listOf("খোলো", "খুলো", "খুলুন", "open").forEach { name = name.replace(it, "") }
        mapOf("ইউটিউব" to "youtube", "ফেসবুক" to "facebook", "হোয়াটসঅ্যাপ" to "whatsapp", "ক্যামেরা" to "camera")
            .forEach { (bn, en) -> name = name.replace(bn, en) }
        name = name.trim()
        val q = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val app = packageManager.queryIntentActivities(q, 0)
            .firstOrNull { name.isNotEmpty() && name in it.loadLabel(packageManager).toString().lowercase() }
        val launch = app?.let { packageManager.getLaunchIntentForPackage(it.activityInfo.packageName) }
        if (launch != null) { say("খুলছি"); startActivity(launch) } else say("অ্যাপটি পাইনি")
    }

    override fun onDestroy() { tts.shutdown(); super.onDestroy() }
}
