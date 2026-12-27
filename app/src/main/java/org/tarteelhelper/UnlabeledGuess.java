package org.tarteelhelper;

import android.graphics.Rect;
import android.view.accessibility.AccessibilityNodeInfo;
import java.util.Locale;

/** Exact position mapping for Tarteel 5.84.0 (Ahmad's screenshots).
 *  Name only when screen context AND bounds match; else neutral fallback. */
public final class UnlabeledGuess {
  private UnlabeledGuess() {}
  public static boolean isUnlabeled(String raw) {
    if (raw == null) return true;
    String s = raw.trim().toLowerCase(Locale.ROOT);
    if (s.isEmpty()) return true;
    if (s.contains("unlabeled") || s.contains("unlabelled") || s.contains("unspecified")
        || s.contains("بدون برچسب") || s.contains("قابل انتخاب") || s.equals("button")
        || s.equals("image") || s.equals("view") || s.equals("icon")) return true;
    return s.matches("[a-z0-9_./:-]+") && (s.contains("_") || s.contains("/") || s.matches(".*[0-9].*"));
  }
  private static boolean has(String c, String... keys) {
    for (String k : keys) if (c.contains(k)) return true;
    return false;
  }
  private static String fallback(double cx, double cy) {
    String side = cx < 0.40 ? "سمت چپ" : (cx > 0.60 ? "سمت راست" : "وسط");
    String vert = cy >= 0.60 ? "پایین صفحه" : (cy <= 0.25 ? "بالای صفحه" : "صفحه");
    return "دکمه بدون برچسب، " + side + " " + vert;
  }
  public static String guess(AccessibilityNodeInfo n, int screenW, int screenH, String context) {
    Rect r = new Rect();
    if (n != null) n.getBoundsInScreen(r);
    int w = screenW > 0 ? screenW : Math.max(r.right, 1);
    int h = screenH > 0 ? screenH : Math.max(r.bottom, 1);
    if (r.width() <= 0 || r.height() <= 0) return "دکمه بدون برچسب";
    double cx = (r.left + r.right) / 2.0 / w;
    double cy = (r.top + r.bottom) / 2.0 / h;
    double bw = r.width() / (double) w;
    double bh = r.height() / (double) h;
    boolean icon = bw <= 0.24 && bh <= 0.13;
    String c = context == null ? "" : context.toLowerCase(Locale.ROOT);
    boolean exam = has(c, "exam", "اختبار", "امتحان", "آزمون");
    boolean session = has(c, "mistake", "streak", "أخطاء", "اشتباه")
        || (has(c, "hidden", "مخفية", "پنهان") && has(c, "ayah", "آية", "آیه"));
    boolean examHome = exam && !session
        && has(c, "start", "create", "custom", "range", "ابدأ", "شروع", "إنشاء", "مخصص");
    boolean reader = !exam && has(c, "surah", "سورة", "سوره")
        && has(c, "juz", "page", "ayah", "verse", "جزء", "صفحة", "آية", "صفحه", "آیه");
    String name = null;
    if (session) name = examSession(cx, cy, bw, bh, icon);
    else if (examHome) name = examHome(cx, cy, bw, bh, icon);
    else if (reader) name = reader(cx, cy, bw, bh, icon);
    return name != null ? name : fallback(cx, cy);
  }
  private static String reader(double cx, double cy, double bw, double bh, boolean icon) {
    if (icon && cy <= 0.11) {
      if (cx <= 0.13) return "تنظیمات";
      if (cx <= 0.27) return "جستجو";
      if (cx >= 0.87) return "منوی اصلی";
      return null;
    }
    if (icon && cy > 0.11 && cy <= 0.23 && cx >= 0.82) return "نشانک، بوکمارک";
    if (cy >= 0.82 && cx >= 0.66 && bw >= 0.17 && bh >= 0.04) return "پخش، شروع تلاوت";
    if (icon && cy >= 0.82 && cx <= 0.40) {
      if (cx <= 0.12) return "باز کردن گزینه‌های بیشتر";
      if (cx <= 0.24) return "حالت مطالعه";
      return "پنهان کردن آیه‌ها";
    }
    return null;
  }
  private static String examHome(double cx, double cy, double bw, double bh, boolean icon) {
    if (cy >= 0.84 && bw >= 0.45) return "شروع آزمون";
    if (icon && cy <= 0.11) {
      if (cx <= 0.13) return "تاریخچه آزمون‌ها";
      if (cx >= 0.87) return "منوی اصلی";
      if (cx >= 0.73) return "تنظیمات";
      return null;
    }
    if (icon && cx >= 0.82 && cy > 0.11 && cy <= 0.30) return "تنظیمات آزمون";
    if (bw >= 0.55 && bh >= 0.06 && cy > 0.18 && cy < 0.80) return "شروع این آزمون";
    if (icon && cx >= 0.82 && cy > 0.30 && cy <= 0.62) return "ایجاد بازه سفارشی";
    if (icon && cx >= 0.82 && cy > 0.62 && cy < 0.84) return "ویرایش بازه فعلی";
    return null;
  }
  private static String examSession(double cx, double cy, double bw, double bh, boolean icon) {
    if (cy >= 0.84 && bw >= 0.45) return "شروع یا ادامه آزمون";
    if (icon && cy <= 0.16) {
      if (cx <= 0.34) return "شعله تداوم";
      if (cx <= 0.67) return "درصد پیشرفت";
      return "تعداد اشتباه‌ها";
    }
    if (cy >= 0.66 && cy < 0.86) {
      if (cx >= 0.38 && cx <= 0.62 && bw <= 0.30) return "توقف";
      if (!icon) return null;
      if (cx < 0.16) return "سؤال قبلی";
      if (cx < 0.32) return "قبلی";
      if (cx < 0.80) return "نمایش موقت آیه‌های پنهان";
      return "رد کردن، سؤال بعدی";
    }
    return null;
  }
}
