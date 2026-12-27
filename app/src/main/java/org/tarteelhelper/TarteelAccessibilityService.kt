package org.tarteelhelper
import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.graphics.Rect
import android.media.AudioAttributes
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityManager
import android.view.accessibility.AccessibilityNodeInfo
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Unlabeled clickables (TalkBack: unspecified element) get a Persian guessed
// label from bounds position + screen context, announced via TTS on
// accessibility focus, click and hover-enter.
class TarteelAccessibilityService : AccessibilityService(), TextToSpeech.OnInitListener {
  private var tts: TextToSpeech? = null
  private var ready = false
  private var pending: String? = null
  private var last = ""; private var lastAt = 0L; private var lastScan = 0L; private var seq = 0
  private var lastContext = ""
  override fun onServiceConnected() { Log.i("TarteelHelper", "service connected"); tts = TextToSpeech(this, this); announce("دستیار فارسی ترتیل فعال شد", true) }
  override fun onInit(status: Int) {
    if (status != TextToSpeech.SUCCESS) { Log.e("TarteelHelper", "TTS init failed $status"); saveStatus("خطا در راه‌اندازی صدا"); return }
    var result = TextToSpeech.LANG_NOT_SUPPORTED; var lang = ""
    for (l in listOf(Locale("fa", "IR"), Locale("fa"), Locale("ar"), Locale.getDefault(), Locale.ENGLISH)) { result = tts?.setLanguage(l) ?: -2; Log.i("TarteelHelper", "TTS setLanguage $l -> $result"); if (result >= TextToSpeech.LANG_AVAILABLE) { lang = l.toString(); break } }
    if (result < TextToSpeech.LANG_AVAILABLE) { Log.e("TarteelHelper", "TTS no language"); saveStatus("هیچ زبان صدایی یافت نشد"); return }
    tts?.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
      override fun onStart(id: String?) { Log.i("TarteelHelper", "TTS utterance started $id") }
      override fun onDone(id: String?) { Log.i("TarteelHelper", "TTS utterance done $id") }
      override fun onError(id: String?) { Log.e("TarteelHelper", "TTS utterance error $id") }
    })
    ready = true; saveStatus("صدا آماده است؛ زبان: $lang"); Log.i("TarteelHelper", "TTS ready lang=$lang")
    pending?.let { pending = null; speakNow(it) }
  }
  override fun onInterrupt() {}
  override fun onDestroy() { tts?.stop(); tts?.shutdown(); super.onDestroy() }
  override fun onAccessibilityEvent(event: AccessibilityEvent?) {
    if (event == null || event.packageName?.toString() != "com.mmmoussa.iqra") return
    Log.i("TarteelHelper", "event type=${event.eventType} class=${event.className}")
    when (event.eventType) {
      AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED, AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED -> scan()
      AccessibilityEvent.TYPE_VIEW_ACCESSIBILITY_FOCUSED, AccessibilityEvent.TYPE_VIEW_FOCUSED,
      AccessibilityEvent.TYPE_VIEW_CLICKED, AccessibilityEvent.TYPE_VIEW_LONG_CLICKED,
      AccessibilityEvent.TYPE_VIEW_SELECTED, AccessibilityEvent.TYPE_VIEW_HOVER_ENTER,
      AccessibilityEvent.TYPE_ANNOUNCEMENT, AccessibilityEvent.TYPE_NOTIFICATION_STATE_CHANGED -> {
        val node = event.source; if (event.eventType == AccessibilityEvent.TYPE_VIEW_HOVER_ENTER) { val ok = node?.performAction(AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS); Log.i("TarteelHelper", "request accessibility focus on hover result=$ok") }
        var raw = label(node)
        if (raw.isBlank() && event.text.isNotEmpty() && event.text[0] != null) raw = event.text[0].toString()
        if (raw.isBlank()) raw = event.contentDescription?.toString() ?: ""
        var fa = translate(raw)
        if (fa.isBlank() && UnlabeledGuess.isUnlabeled(raw)) {
          val ctx = screenContext()
          val w = resources.displayMetrics.widthPixels
          val h = resources.displayMetrics.heightPixels
          fa = UnlabeledGuess.guess(node, w, h, ctx)
          val r = Rect(); node?.getBoundsInScreen(r)
          Log.i("TarteelHelper", "ANNOUNCE_GUESS eventType=${event.eventType} bounds=$r screen=${w}x$h context=$ctx label=$fa")
        }
        if (fa.isBlank()) fa = raw.trim()
        if (node?.isCheckable == true) fa += if (node.isChecked) "، انتخاب شده" else "، انتخاب نشده"
        if (node?.isEnabled == false) fa += "، غیرفعال"
        announce(fa, false)
      }
    }
  }
  private fun label(node: AccessibilityNodeInfo?): String {
    if (node == null) return ""
    val values = listOf(node.contentDescription, node.text, if (Build.VERSION.SDK_INT >= 30) node.stateDescription else null, if (Build.VERSION.SDK_INT >= 26) node.hintText else null)
    for (v in values) if (!v.isNullOrBlank()) return v.toString().trim()
    for (i in 0 until node.childCount) { val s = label(node.getChild(i)); if (s.isNotBlank()) return s }
    return "" // a raw view-id is not a spoken label; guessing handles it
  }
  private fun translate(raw: String): String {
    val s = raw.trim().lowercase(); if (s.isBlank()) return ""
    val map = mapOf("home" to "خانه", "learn" to "یادگیری", "review" to "مرور", "memorize" to "حفظ", "recite" to "تلاوت", "practice" to "تمرین", "settings" to "تنظیمات", "search" to "جستجو", "back" to "بازگشت", "close" to "بستن", "next" to "بعدی", "previous" to "قبلی", "continue" to "ادامه", "start" to "شروع", "pause" to "توقف", "resume" to "ادامه", "record" to "ضبط", "microphone" to "میکروفون", "listen" to "گوش دادن", "play" to "پخش", "hide" to "پنهان کردن", "show" to "نمایش", "goal" to "هدف", "streak" to "روزهای پیاپی", "profile" to "حساب کاربری", "progress" to "پیشرفت", "mistakes" to "اشتباه‌ها", "score" to "امتیاز", "accuracy" to "دقت", "surah" to "سوره", "ayah" to "آیه", "verse" to "آیه", "juz" to "جزء", "page" to "صفحه", "bookmark" to "نشانک", "more" to "گزینه‌های بیشتر", "menu" to "منو", "done" to "انجام شد", "cancel" to "لغو", "save" to "ذخیره", "delete" to "حذف", "share" to "اشتراک‌گذاری", "download" to "دانلود", "sign in" to "ورود", "log in" to "ورود", "get started" to "شروع کنید")
    map[s]?.let { return it }
    for ((k, v) in map) if (s.contains(k)) return v
    return ""
  }
  private fun screenContext(): String {
    try {
      val texts = mutableListOf<String>(); collect(rootInActiveWindow, texts, 0)
      if (texts.isNotEmpty()) lastContext = texts.joinToString(" ")
    } catch (e: Exception) { Log.w("TarteelHelper", "screenContext failed", e) }
    return lastContext
  }
  private fun scan() {
    val now = System.currentTimeMillis(); if (now - lastScan < 1500) return; lastScan = now
    val texts = mutableListOf<String>(); collect(rootInActiveWindow, texts, 0)
    if (texts.isNotEmpty()) lastContext = texts.joinToString(" ")
    val found = linkedSetOf<String>()
    for (t in texts) { val fa = translate(t); if (fa.isNotBlank()) found.add(fa); if (found.size >= 3) break }
    if (found.isNotEmpty()) announce("صفحه ترتیل: " + found.joinToString("، "), false)
  }
  private fun collect(node: AccessibilityNodeInfo?, out: MutableList<String>, depth: Int) {
    if (node == null || depth > 12 || out.size > 80) return
    val c = node.contentDescription ?: node.text
    if (!c.isNullOrBlank() && c.length < 80 && !out.contains(c.toString().trim())) out.add(c.toString().trim())
    for (i in 0 until node.childCount) collect(node.getChild(i), out, depth + 1)
  }
  private fun announce(text: String, force: Boolean) {
    val s = text.trim(); if (s.isBlank()) return
    val now = System.currentTimeMillis(); if (!force && s == last && now - lastAt < 1200) return
    last = s; lastAt = now; Log.i("TarteelHelper", "ANNOUNCE $s"); saveLog(s)
    try {
      val am = getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
      if (am.isEnabled) { val ev = AccessibilityEvent.obtain(AccessibilityEvent.TYPE_ANNOUNCEMENT); ev.packageName = packageName; ev.className = javaClass.name; ev.text.add(s); am.sendAccessibilityEvent(ev); Log.i("TarteelHelper", "announcement event sent") }
    } catch (e: Exception) { Log.e("TarteelHelper", "announcement event failed", e) }
    if (ready) speakNow(s) else { pending = s; Log.i("TarteelHelper", "TTS not ready, queued: $s") }
  }
  private fun speakNow(s: String) { val b = Bundle(); b.putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1f); val r = tts?.speak(s, TextToSpeech.QUEUE_FLUSH, b, "tarteel-${++seq}"); Log.i("TarteelHelper", "TTS speak result=$r text=$s") }
  private fun saveStatus(s: String) { getSharedPreferences("log", MODE_PRIVATE).edit().putString("status", s).apply() }
  private fun saveLog(s: String) { val p = getSharedPreferences("log", MODE_PRIVATE); val time = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date()); var items = "$time $s\n" + (p.getString("items", "") ?: ""); if (items.length > 4000) items = items.substring(0, 4000); p.edit().putString("items", items).putString("last", s).apply() }
}
