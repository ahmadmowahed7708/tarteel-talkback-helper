package org.tarteelhelper;

import android.graphics.Rect;
import android.view.accessibility.AccessibilityNodeInfo;
import java.util.Locale;

/** Persian guessed label for an unlabeled clickable, from bounds + screen context. */
public final class UnlabeledGuess {
  private UnlabeledGuess() {}
  public static boolean isUnlabeled(String raw) {
    if (raw == null) return true;
    String s = raw.trim().toLowerCase(Locale.ROOT);
    if (s.isEmpty()) return true;
    if (s.contains("unlabeled") || s.contains("unspecified") || s.contains("بدون برچسب") || s.contains("قابل انتخاب")
        || s.equals("button") || s.equals("image") || s.equals("view") || s.equals("icon")) return true;
    return s.matches("[a-z0-9_./:-]+") && (s.contains("_") || s.contains("/") || s.matches(".*[0-9].*"));
  }
  private static String fromId(String id) {
    if (id == null) return null;
    String s = id.toLowerCase(Locale.ROOT);
    if (s.contains("home")) return "خانه";
    if (s.contains("quran") || s.contains("mushaf") || s.contains("read")) return "قرآن و مصحف";
    if (s.contains("mic") || s.contains("record") || s.contains("recite")) return "تلاوت و ضبط صدا";
    if (s.contains("memor") || s.contains("hifz") || s.contains("practice")) return "حفظ و تمرین";
    if (s.contains("profile") || s.contains("account")) return "حساب کاربری";
    if (s.contains("setting")) return "تنظیمات";
    if (s.contains("search")) return "جستجو";
    if (s.contains("back")) return "بازگشت";
    if (s.contains("play")) return "پخش";
    if (s.contains("pause")) return "توقف پخش";
    if (s.contains("next")) return "بعدی";
    if (s.contains("prev")) return "قبلی";
    if (s.contains("bottom") || s.contains("nav") || s.contains("tab")) return "گزینه نوار پایین صفحه";
    return null;
  }
  public static String guess(AccessibilityNodeInfo n, int screenW, int screenH, String context) {
    Rect r = new Rect(); if (n != null) n.getBoundsInScreen(r);
    int w = screenW > 0 ? screenW : Math.max(r.right, 1);
    int h = screenH > 0 ? screenH : Math.max(r.bottom, 1);
    double cx = (r.left + r.right) / 2.0 / w;
    double cy = (r.top + r.bottom) / 2.0 / h;
    String ctx = context == null ? "" : context.toLowerCase(Locale.ROOT);
    String idGuess = n == null ? null : fromId(n.getViewIdResourceName());
    boolean rtl = ctx.contains("خانه") || ctx.contains("قرآن") || ctx.contains("تنظیمات");
    boolean bottomBar = cy >= 0.84 || (r.bottom >= 0.93 * h && r.height() <= 0.20 * h && cy >= 0.75);
    if (bottomBar) {
      int[] slot = siblingSlot(n, r);
      int index = slot[0], count = slot[1];
      if (index < 0) { count = 5; index = Math.min(4, Math.max(0, (int) (cx * 5))); }
      int logical = rtl ? (count - 1 - index) : index;
      String name = idGuess;
      if (name == null || name.startsWith("گزینه")) name = bottomName(logical, count, ctx);
      return "احتمالاً " + name + "، گزینه " + (index + 1) + " از " + count + " نوار پایین صفحه";
    }
    if (idGuess != null) return "احتمالاً " + idGuess + "، " + zone(cx, cy);
    if (cy <= 0.13) {
      if (cx < 0.22) return "احتمالاً بازگشت یا منو، بالای صفحه سمت چپ";
      if (cx > 0.78) return "احتمالاً تنظیمات، جستجو یا حساب کاربری، بالای صفحه سمت راست";
      return "احتمالاً عنوان یا گزینه نوار بالا، بالای صفحه";
    }
    if (cy >= 0.66 && (cx > 0.76 || cx < 0.24)) return "احتمالاً دکمه شناور تلاوت یا میکروفون، " + zone(cx, cy);
    if (ctx.contains("recite") || ctx.contains("تلاوت") || ctx.contains("microphone")) return "احتمالاً شروع یا توقف تلاوت، " + zone(cx, cy);
    if (ctx.contains("surah") || ctx.contains("ayah") || ctx.contains("سوره") || ctx.contains("آیه")) return "احتمالاً پخش، تلاوت یا گزینه آیه، " + zone(cx, cy);
    if (ctx.contains("setting") || ctx.contains("تنظیمات")) return "احتمالاً گزینه تنظیمات، " + zone(cx, cy);
    return "دکمه بدون برچسب، " + zone(cx, cy);
  }
  private static String bottomName(int logical, int count, String ctx) {
    boolean reading = ctx.contains("surah") || ctx.contains("ayah") || ctx.contains("سوره") || ctx.contains("آیه");
    if (reading && count >= 3) {
      if (logical == 0) return "صفحه یا آیه قبلی";
      if (logical == count - 1) return "صفحه یا آیه بعدی";
      if (logical == count / 2) return "پخش یا تلاوت";
    }
    String[] five = {"خانه", "قرآن و مصحف", "تلاوت و ضبط صدا", "حفظ و تمرین", "حساب کاربری و تنظیمات"};
    String[] four = {"خانه", "قرآن و مصحف", "حفظ و تمرین", "حساب کاربری و تنظیمات"};
    String[] three = {"خانه", "تلاوت و ضبط صدا", "حساب کاربری و تنظیمات"};
    if (count == 5 && logical >= 0 && logical < 5) return five[logical];
    if (count == 4 && logical >= 0 && logical < 4) return four[logical];
    if (count == 3 && logical >= 0 && logical < 3) return three[logical];
    return "گزینه ناوبری";
  }
  private static int[] siblingSlot(AccessibilityNodeInfo n, Rect r) {
    try {
      AccessibilityNodeInfo p = n == null ? null : n.getParent();
      if (p == null) return new int[]{-1, 0};
      int count = 0, index = -1;
      for (int i = 0; i < p.getChildCount(); i++) {
        AccessibilityNodeInfo c = p.getChild(i); if (c == null) continue;
        Rect cr = new Rect(); c.getBoundsInScreen(cr);
        boolean sameRow = Math.abs(cr.centerY() - r.centerY()) <= Math.max(r.height(), cr.height());
        if (sameRow && (c.isClickable() || c.isFocusable() || cr.equals(r))) {
          if (cr.equals(r)) index = count;
          count++;
        }
      }
      if (count >= 2 && index >= 0) return new int[]{index, count};
    } catch (Exception ignored) {}
    return new int[]{-1, 0};
  }
  private static String zone(double cx, double cy) {
    String x = cx < 0.25 ? "سمت چپ" : cx > 0.75 ? "سمت راست" : "وسط";
    String y = cy < 0.25 ? "بالای صفحه" : cy > 0.75 ? "پایین صفحه" : "میانه صفحه";
    return y + " " + x;
  }
}
