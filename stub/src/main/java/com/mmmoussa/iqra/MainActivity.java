package com.mmmoussa.iqra;

import android.app.Activity;
import android.os.Bundle;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Emulator-only stand-in for Tarteel: unlabeled clickables in a bottom bar. */
public class MainActivity extends Activity {
  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    FrameLayout root = new FrameLayout(this);
    TextView ctx = new TextView(this);
    ctx.setText("Surah Al-Fatiha Juz 1 Page 1 Ayah 1");
    ctx.setTextSize(24);
    root.addView(ctx, new FrameLayout.LayoutParams(-1, -2, Gravity.TOP));
    LinearLayout bar = new LinearLayout(this);
    bar.setOrientation(LinearLayout.HORIZONTAL);
    Button[] buttons = new Button[5];
    int height = (int) (72 * getResources().getDisplayMetrics().density);
    for (int i = 0; i < 5; i++) {
      Button btn = new Button(this);
      btn.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
      btn.setFocusable(true);
      buttons[i] = btn;
      bar.addView(btn, new LinearLayout.LayoutParams(0, height, 1f));
    }
    root.addView(bar, new FrameLayout.LayoutParams(-1, height, Gravity.BOTTOM));
    setContentView(root);
    Button center = buttons[4];
    center.postDelayed(() -> { boolean ok = center.performAccessibilityAction(AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS, null); center.sendAccessibilityEvent(AccessibilityEvent.TYPE_VIEW_ACCESSIBILITY_FOCUSED); Log.i("TarteelStub", "STUB_ACCESSIBILITY_FOCUS result=" + ok); }, 2000);
    center.postDelayed(() -> { center.sendAccessibilityEvent(AccessibilityEvent.TYPE_VIEW_HOVER_ENTER); Log.i("TarteelStub", "STUB_HOVER_ENTER sent"); }, 4000);
    center.postDelayed(() -> Log.i("TarteelStub", "STUB_CLICK result=" + center.performClick()), 6500);
  }
}
