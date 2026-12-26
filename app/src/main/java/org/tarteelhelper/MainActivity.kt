package org.tarteelhelper

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
 override fun onCreate(savedInstanceState: Bundle?) {
  super.onCreate(savedInstanceState)
  val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(48,48,48,48) }
  fun title(t: String) = TextView(this).apply { text = t; textSize = 26f; gravity = Gravity.CENTER; setPadding(0,24,0,24) }
  fun body(t: String) = TextView(this).apply { text = t; textSize = 18f; setPadding(0,12,0,12) }
  col.addView(title("دستیار دسترس‌پذیری ترتیل"))
  col.addView(body("این برنامه فقط وقتی ترتیل (com.mmmoussa.iqra) باز است کار می‌کند: دکمه‌های بدون برچسب را با نام فارسی اعلام می‌کند و تغییر صفحه‌ها را اطلاع می‌دهد. داده‌ای جمع‌آوری یا ارسال نمی‌شود."))
  val btn = Button(this).apply { text = "باز کردن تنظیمات دسترس‌پذیری"; textSize = 20f; minHeight = 160; contentDescription = "باز کردن تنظیمات دسترس‌پذیری اندروید برای روشن کردن دستیار ترتیل"; setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) } }
  col.addView(btn)
  col.addView(body("فعال‌سازی: تنظیمات ← دسترس‌پذیری ← برنامه‌های نصب‌شده ← دستیار ترتیل ← روشن ← اجازه دادن."))
  col.addView(body("راهنمای ترتیل: قرآن‌خوان برای خواندن آیه‌ها؛ پنهان کردن آیه برای تمرین حفظ؛ تلاوت برای خواندن با صدا و دیدن خطاها؛ آزمون برای سنجش حفظ؛ جستجو برای سوره و آیه؛ هدف‌ها برای برنامهٔ روزانه؛ تنظیمات برای قاری و ترجمه؛ پخش صوت برای گوش دادن، توقف، بعدی و قبلی. با کشیدن انگشت در TalkBack میان گزینه‌ها حرکت کنید و با دوبار ضربه انتخاب کنید."))
  col.addView(body("محدودیت: اندروید اجازه نمی‌دهد برچسب داخل برنامهٔ دیگر به‌صورت دائمی نوشته شود؛ این سرویس هنگام تمرکز روی دکمهٔ بدون برچسب، نام فارسی آن را با صدا اعلام می‌کند. نام‌ها از شناسه و جای دکمه حدس زده می‌شوند و با تغییر ظاهر ترتیل ممکن است نیاز به به‌روزرسانی داشته باشند."))
  setContentView(ScrollView(this).apply { addView(col) })
 }
}
