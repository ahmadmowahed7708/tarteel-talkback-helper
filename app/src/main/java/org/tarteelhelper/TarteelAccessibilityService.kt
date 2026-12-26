package org.tarteelhelper

import android.accessibilityservice.AccessibilityService
import android.graphics.Rect
import android.speech.tts.TextToSpeech
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import java.util.Locale

class TarteelAccessibilityService : AccessibilityService(), TextToSpeech.OnInitListener {
 private var tts: TextToSpeech? = null
 private var lastScreen = ""
 private var lastSpoken = ""
 private var lastTime = 0L
 override fun onServiceConnected() { tts = TextToSpeech(this, this); speak("دستیار ترتیل روشن شد") }
 override fun onInit(status: Int) { if (status == TextToSpeech.SUCCESS) { val r = tts?.setLanguage(Locale("fa", "IR")); if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) tts?.setLanguage(Locale.getDefault()) } }
 override fun onInterrupt() {}
 override fun onDestroy() { tts?.stop(); tts?.shutdown(); super.onDestroy() }
 override fun onAccessibilityEvent(event: AccessibilityEvent?) {
  if (event == null || event.packageName?.toString() != "com.mmmoussa.iqra") return
  when (event.eventType) {
   AccessibilityEvent.TYPE_VIEW_ACCESSIBILITY_FOCUSED, AccessibilityEvent.TYPE_VIEW_CLICKED -> {
    val node = event.source ?: return
    if (node.text.isNullOrBlank() && node.contentDescription.isNullOrBlank()) speak(labelFor(node))
   }
   AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED, AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED -> announceScreen()
  }
 }
 private fun speak(text: String) {
  val now = System.currentTimeMillis()
  if (text == lastSpoken && now - lastTime < 2500) return
  lastSpoken = text; lastTime = now
  tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "tarteel-helper")
 }
 private fun labelFor(node: AccessibilityNodeInfo): String {
  val id = (node.viewIdResourceName ?: "").lowercase()
  val map = listOf("back" to "بازگشت", "close" to "بستن", "search" to "جستجو", "setting" to "تنظیمات", "play" to "پخش", "pause" to "توقف", "next" to "بعدی", "prev" to "قبلی", "mic" to "میکروفون، شروع تلاوت", "record" to "شروع تلاوت", "hide" to "پنهان کردن آیه", "show" to "نمایش آیه", "exam" to "آزمون", "test" to "آزمون", "goal" to "هدف‌ها", "audio" to "پخش صوت", "reciter" to "قاری", "speed" to "سرعت پخش", "repeat" to "تکرار", "bookmark" to "نشانه‌گذاری", "share" to "اشتراک‌گذاری", "home" to "خانه", "more" to "بیشتر", "menu" to "منو", "favorite" to "علاقه‌مندی", "download" to "دانلود")
  for ((k, v) in map) if (id.contains(k)) return v
  val r = Rect(); node.getBoundsInScreen(r)
  val w = resources.displayMetrics.widthPixels; val h = resources.displayMetrics.heightPixels
  return when {
   r.top < h / 8 && r.left < w / 5 -> "بازگشت یا منو"
   r.top < h / 8 && r.right > w * 4 / 5 -> "گزینه‌های بیشتر"
   r.bottom > h * 7 / 8 -> "گزینهٔ نوار پایین"
   node.className?.toString()?.contains("Button") == true -> "دکمهٔ بدون برچسب"
   else -> "گزینهٔ بدون برچسب"
  }
 }
 private fun collect(node: AccessibilityNodeInfo?, out: MutableList<String>, depth: Int) {
  if (node == null || depth > 12 || out.size > 80) return
  node.text?.toString()?.takeIf { it.isNotBlank() }?.let { out.add(it.lowercase()) }
  node.contentDescription?.toString()?.takeIf { it.isNotBlank() }?.let { out.add(it.lowercase()) }
  for (i in 0 until node.childCount) collect(node.getChild(i), out, depth + 1)
 }
 private fun announceScreen() {
  val texts = mutableListOf<String>(); collect(rootInActiveWindow, texts, 0)
  val joined = texts.joinToString(" ")
  val screen = when {
   listOf("hide", "hidden", "پنهان").any { joined.contains(it) } -> "صفحهٔ پنهان کردن آیه"
   listOf("exam", "test", "آزمون").any { joined.contains(it) } -> "صفحهٔ آزمون حفظ"
   listOf("goal", "streak", "هدف").any { joined.contains(it) } -> "صفحهٔ هدف‌ها و پیشرفت"
   listOf("search", "جستجو").any { joined.contains(it) } -> "صفحهٔ جستجو"
   listOf("setting", "تنظیمات").any { joined.contains(it) } -> "صفحهٔ تنظیمات"
   listOf("recite", "تلاوت", "mistake").any { joined.contains(it) } -> "صفحهٔ تلاوت و بررسی خطا"
   listOf("surah", "ayah", "سورة", "آیه").any { joined.contains(it) } -> "قرآن‌خوان ترتیل"
   else -> "ترتیل"
  }
  if (screen != lastScreen) { lastScreen = screen; speak(screen) }
 }
}
