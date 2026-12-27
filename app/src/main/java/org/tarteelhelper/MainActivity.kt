package org.tarteelhelper
import android.app.Activity
import android.content.Intent
import android.media.AudioAttributes
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.util.Locale
class MainActivity : Activity(), TextToSpeech.OnInitListener {
 private lateinit var col: LinearLayout
 private var tts: TextToSpeech? = null; private var ready = false; private var pending: String? = null; private var lang = ""
 override fun onCreate(savedInstanceState: Bundle?) {
  super.onCreate(savedInstanceState); window.decorView.layoutDirection = View.LAYOUT_DIRECTION_RTL
  tts = TextToSpeech(this, this)
  col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(48,48,48,48) }
  setContentView(ScrollView(this).apply { addView(col) }); build()
  if (intent?.getBooleanExtra("self_test", false) == true) Handler(Looper.getMainLooper()).postDelayed({ speak("آزمایش اعلام دستیار ترتیل") }, 1200)
 }
 override fun onResume() { super.onResume(); if (::col.isInitialized) build() }
 override fun onDestroy() { tts?.stop(); tts?.shutdown(); super.onDestroy() }
 override fun onInit(status: Int) {
  if (status != TextToSpeech.SUCCESS) { Log.e("TarteelHelper", "Main TTS init failed $status"); return }
  var result = TextToSpeech.LANG_NOT_SUPPORTED
  for (l in listOf(Locale("fa","IR"), Locale("fa"), Locale("ar"), Locale.getDefault(), Locale.ENGLISH)) { result = tts?.setLanguage(l) ?: -2; if (result >= TextToSpeech.LANG_AVAILABLE) { lang = l.toString(); break } }
  if (result < TextToSpeech.LANG_AVAILABLE) { Log.e("TarteelHelper", "Main TTS no language"); return }
  tts?.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
  tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() { override fun onStart(id: String?) { Log.i("TarteelHelper", "Main TTS utterance started $id") }; override fun onDone(id: String?) { Log.i("TarteelHelper", "Main TTS utterance done $id") }; override fun onError(id: String?) { Log.e("TarteelHelper", "Main TTS utterance error $id") } })
  ready = true; Log.i("TarteelHelper", "Main TTS ready lang=$lang"); pending?.let { pending = null; speakNow(it) }; build()
 }
 private fun speak(s: String) { col.announceForAccessibility(s); Log.i("TarteelHelper", "announceForAccessibility sent: $s"); if (ready) speakNow(s) else { pending = s; Log.i("TarteelHelper", "Main TTS not ready, queued") }; Toast.makeText(this, s, Toast.LENGTH_LONG).show() }
 private fun speakNow(s: String) { val r = tts?.speak(s, TextToSpeech.QUEUE_FLUSH, null, "main-test"); Log.i("TarteelHelper", "Main TTS speak result=$r") }
 private fun enabled(): Boolean { val s = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES); return s != null && s.contains(packageName) }
 private fun build() {
  col.removeAllViews()
  fun title(t: String) = TextView(this).apply { text = t; textSize = 26f; gravity = Gravity.CENTER; setPadding(0,24,0,24) }
  fun body(t: String) = TextView(this).apply { text = t; textSize = 18f; setPadding(0,12,0,12) }
  fun button(t: String, action: () -> Unit) = Button(this).apply { text = t; textSize = 20f; minHeight = 160; contentDescription = t; setOnClickListener { action() } }
  col.addView(title("دستیار فارسی ترتیل"))
  col.addView(body(if (enabled()) "وضعیت سرویس: فعال است" else "وضعیت سرویس: غیرفعال است"))
  col.addView(body("وضعیت صدا: " + if (ready) "آماده است؛ زبان $lang" else "در حال آماده شدن؛ اگر فارسی نباشد زبان جایگزین استفاده می شود"))
  val log = getSharedPreferences("log", MODE_PRIVATE)
  log.getString("status", "")?.takeIf { it.isNotBlank() }?.let { col.addView(body("آخرین وضعیت سرویس: $it")) }
  col.addView(body("فعال سازی: تنظیمات، دسترس پذیری، برنامه های نصب شده، دستیار ترتیل، روشن. اگر اندروید اجازه نداد، در اطلاعات برنامه از منوی سه نقطه اجازه تنظیمات محدود را بزنید."))
  col.addView(button("باز کردن تنظیمات دسترس پذیری") { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) })
  col.addView(button("آزمایش صدا و اعلام TalkBack") { speak("آزمایش موفق است؛ دستیار فارسی ترتیل کار می کند") })
  col.addView(button("باز کردن ترتیل") { val i = packageManager.getLaunchIntentForPackage("com.mmmoussa.iqra"); if (i != null) startActivity(i) else speak("ترتیل روی این گوشی یافت نشد") })
  col.addView(button("باز کردن تنظیمات صدای گوشی") { try { startActivity(Intent("com.android.settings.TTS_SETTINGS")) } catch (e: Exception) { startActivity(Intent(Settings.ACTION_SETTINGS)) } })
  col.addView(body("آخرین اعلام ها"))
  col.addView(body(log.getString("items", "هنوز اعلامی ثبت نشده است") ?: ""))
  col.addView(button("به روزرسانی وضعیت و گزارش") { build() })
 }
}
