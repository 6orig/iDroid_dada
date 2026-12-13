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
        for (Device device : Device.listed()) {
            LinearLayout systems = ui.card(body, null);
            String detail = device.name + " · " + device.system + " " + device.version;
            detail += "\n" + (device.installed(this) ? getString(R.string.launcher_installed)
                    : getString(R.string.launcher_download_size, Setup.bytes(device.downloadTotal())));
            if (device == Device.current(this)) detail += " · " + getString(R.string.settings_device_current);
            ui.row(systems, device.system, detail, v -> launch(device));
        }
        LinearLayout more = ui.card(body, null);
        ui.row(more, getString(R.string.settings_title), getString(R.string.launcher_settings_detail),
                v -> startActivity(new Intent(this, SettingsActivity.class)));
        if (switching) {
            TextView status = ui.label(body, getString(R.string.launcher_switching), 14, ui.textSecondary);
            status.setGravity(Gravity.CENTER);
            status.setPadding(0, ui.dp(16), 0, 0);
        }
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
