// SPDX-License-Identifier: GPL-3.0-or-later
package dev.idroid.panel;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/** A deliberate choice of guest before starting anything, including on first launch. */
public final class LauncherActivity extends Activity {
    private boolean switching, opening;
    private LinearLayout body;
    private Ui ui;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        ui = new Ui(this);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(ui.bg);
        body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(ui.dp(24), ui.dp(32), ui.dp(24), ui.dp(32));
        scroll.addView(body);
        ui.column(body);
        setContentView(scroll);
        render();
    }

    private void render() {
        body.removeAllViews();
        android.widget.ImageView logo = new android.widget.ImageView(this);
        logo.setImageDrawable(getApplicationInfo().loadIcon(getPackageManager()));
        LinearLayout.LayoutParams logoSize = new LinearLayout.LayoutParams(ui.dp(64), ui.dp(64));
        logoSize.bottomMargin = ui.dp(24);
        body.addView(logo, logoSize);
        TextView eyebrow = ui.label(body, getString(R.string.launcher_eyebrow), 14, ui.accent);
        eyebrow.setTypeface(Typeface.DEFAULT_BOLD);
        TextView title = ui.label(body, getString(R.string.launcher_title), 32, ui.textPrimary);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setPadding(0, ui.dp(12), 0, ui.dp(4));
        ui.label(body, getString(R.string.launcher_description), 15, ui.textSecondary);
        TextView heading = ui.label(body, getString(R.string.launcher_systems), 14, ui.textSecondary);
        heading.setPadding(ui.dp(4), ui.dp(28), 0, ui.dp(4));
        for (Device device : Device.listed()) systemCard(device);
        LinearLayout more = ui.card(body, null);
        ui.row(more, getString(R.string.settings_title), getString(R.string.launcher_settings_detail),
                v -> startActivity(new Intent(this, SettingsActivity.class)));
        if (switching) {
            TextView status = ui.label(body, getString(R.string.launcher_switching), 14, ui.textSecondary);
            status.setGravity(Gravity.CENTER);
            status.setPadding(0, ui.dp(16), 0, 0);
        }
    }

    /** A large touch target with the device, installation state and a wallpaper-colored badge. */
    private void systemCard(Device device) {
        LinearLayout card = ui.card(body, null);
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(ui.dp(16), ui.dp(16), ui.dp(16), ui.dp(16));
        row.setMinimumHeight(ui.dp(88));
        row.setClickable(true);
        row.setFocusable(true);
        int rippleColor = (ui.accent & 0x00ffffff) | 0x33000000;
        row.setBackground(new android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(rippleColor),
                new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT), null));
        TextView badge = new TextView(this);
        String glyph = device == Device.PHONE ? "iOS" : device == Device.PAD ? "iPad"
                : device == Device.WATCH ? "Watch" : "Mac";
        badge.setText(glyph);
        badge.setTextSize(device == Device.WATCH ? 10 : 12);
        badge.setTextColor(ui.accent);
        badge.setGravity(Gravity.CENTER);
        badge.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        android.graphics.drawable.GradientDrawable shape = new android.graphics.drawable.GradientDrawable();
        shape.setColor((ui.accent & 0x00ffffff) | 0x24000000);
        shape.setCornerRadius(ui.dp(18));
        badge.setBackground(shape);
        row.addView(badge, new LinearLayout.LayoutParams(ui.dp(56), ui.dp(56)));
        LinearLayout labels = new LinearLayout(this);
        labels.setOrientation(LinearLayout.VERTICAL);
        labels.setPadding(ui.dp(16), 0, ui.dp(8), 0);
        TextView name = ui.label(labels, device.system, 18, ui.textPrimary);
        name.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        String detail = device.name + " · " + device.version;
        ui.label(labels, detail, 13, ui.textSecondary);
        String state = device.installed(this) ? getString(R.string.launcher_installed)
                : getString(R.string.launcher_download_size, Setup.bytes(device.downloadTotal()));
        if (device == Device.current(this)) state += " · " + getString(R.string.settings_device_current);
        TextView stateView = ui.label(labels, state, 13, ui.accent);
        stateView.setPadding(0, ui.dp(3), 0, 0);
        row.addView(labels, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        TextView arrow = new TextView(this);
        arrow.setText("›");
        arrow.setTextSize(24);
        arrow.setTextColor(ui.textSecondary);
        row.addView(arrow);
        row.setContentDescription(device.system + ", " + detail + ", " + state);
        row.setOnClickListener(v -> launch(device));
        card.addView(row);
    }

    @Override protected void onResume() { super.onResume(); opening = false; if (body != null) render(); }

    private void launch(Device device) {
        if (switching || opening) return;
        if (device == Device.current(this)) { openGuest(); return; }
        if (DownloadService.running()) {
            Toast.makeText(this, R.string.settings_device_busy, Toast.LENGTH_LONG).show();
            return;
        }
        new android.app.AlertDialog.Builder(this)
                .setTitle(getString(R.string.settings_device_switch, device.name))
                .setMessage(getString(R.string.settings_device_switch_detail, Device.current(this).name))
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(android.R.string.ok, (dialog, which) -> {
                    switching = true;
                    render();
                    Context app = getApplicationContext();
                    new Thread(() -> {
                        Kernel.switchTo(app, device);
                        runOnUiThread(() -> {
                            switching = false;
                            if (!isFinishing() && !isDestroyed()) openGuest();
                        });
                    }, "choose system").start();
                }).show();
    }

    private void openGuest() {
        if (opening) return;
        opening = true;
        startActivity(new Intent(this, MainActivity.class));
    }
}
