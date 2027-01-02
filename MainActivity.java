package com.divyam.scrcpyphoneserver;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.Enumeration;

/**
 * PhoneMirror — Termux + real ws-scrcpy (NetrisTV) launcher.
 *
 * This app does not capture the screen itself. It hands the bundled
 * setup-ws-scrcpy.sh to Termux, which installs/runs Node + ws-scrcpy;
 * ws-scrcpy drives the real scrcpy server over adb (wireless debugging
 * self-connection) and serves the cast UI on port 8000, bound to the
 * Tailscale interface when present.
 */
public class MainActivity extends Activity {
    private TextView status;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (24 * getResources().getDisplayMetrics().density);
        root.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(this);
        title.setText("PhoneMirror — ws-scrcpy");
        title.setTextSize(26);
        root.addView(title);

        status = new TextView(this);
        status.setTextSize(16);
        status.setPadding(0, pad / 2, 0, pad / 2);
        root.addView(status);

        Button start = new Button(this);
        start.setText("Start ws-scrcpy server (Termux)");
        start.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { startServer(); }
        });
        root.addView(start);

        Button stop = new Button(this);
        stop.setText("Stop server");
        stop.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { runInTermux("stop"); }
        });
        root.addView(stop);

        Button open = new Button(this);
        open.setText("Open cast page");
        open.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                String ip = tailscaleIp();
                String url = "http://" + (ip != null ? ip : "127.0.0.1") + ":8000/";
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
            }
        });
        root.addView(open);

        TextView help = new TextView(this);
        help.setTextSize(14);
        help.setPadding(0, pad / 2, 0, 0);
        help.setText("First run:\n"
            + "1. Install Termux (F-Droid build) and Tailscale; sign in to Tailscale.\n"
            + "2. In Termux once: termux-setup-storage, and allow PhoneMirror to run commands "
            + "(Termux settings / allow-external-apps=true in ~/.termux/termux.properties).\n"
            + "3. Enable Developer options → Wireless debugging, pair once when the script asks.\n"
            + "4. Tap Start, then open http://<tailscale-ip>:8000/ in a browser.");
        root.addView(help);

        setContentView(root);
        refreshStatus();
    }

    @Override protected void onResume() {
        super.onResume();
        refreshStatus();
    }

    private void refreshStatus() {
        String ip = tailscaleIp();
        status.setText(ip != null
            ? "Tailscale IP: " + ip + "\nCast URL: http://" + ip + ":8000/"
            : "Tailscale not detected — start Tailscale, or the server binds locally on port 8000.");
    }

    private String tailscaleIp() {
        try {
            Enumeration<NetworkInterface> ifs = NetworkInterface.getNetworkInterfaces();
            while (ifs.hasMoreElements()) {
                NetworkInterface ni = ifs.nextElement();
                Enumeration<InetAddress> addrs = ni.getInetAddresses();
                while (addrs.hasMoreElements()) {
                    InetAddress a = addrs.nextElement();
                    if (a instanceof Inet4Address && !a.isLoopbackAddress()) {
                        String host = a.getHostAddress();
                        if (host != null && isTailscaleIp(host)) return host;
                    }
                }
            }
        } catch (Exception ignored) { }
        return null;
    }

    /** Tailscale uses the 100.64.0.0/10 CGNAT range, not all of 100.*. */
    static boolean isTailscaleIp(String host) {
        String[] parts = host.split("\\.");
        if (parts.length != 4 || !"100".equals(parts[0])) return false;
        try {
            int second = Integer.parseInt(parts[1]);
            return second >= 64 && second <= 127;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private File extractScript() throws Exception {
        File dir = getExternalFilesDir(null);
        if (dir == null) dir = getFilesDir();
        File out = new File(dir, "setup-ws-scrcpy.sh");
        InputStream in = getAssets().open("setup-ws-scrcpy.sh");
        FileOutputStream fos = new FileOutputStream(out);
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) fos.write(buf, 0, n);
        fos.close();
        in.close();
        out.setReadable(true, false);
        return out;
    }

    private void startServer() {
        runInTermux("start");
    }

    private void runInTermux(String mode) {
        try {
            File script = extractScript();
            Intent intent = new Intent();
            intent.setComponent(new ComponentName("com.termux",
                "com.termux.app.RunCommandService"));
            intent.setAction("com.termux.RUN_COMMAND");
            intent.putExtra("com.termux.RUN_COMMAND_PATH",
                "/data/data/com.termux/files/usr/bin/bash");
            intent.putExtra("com.termux.RUN_COMMAND_ARGUMENTS",
                new String[]{script.getAbsolutePath(), mode});
            intent.putExtra("com.termux.RUN_COMMAND_WORKDIR",
                "/data/data/com.termux/files/home");
            intent.putExtra("com.termux.RUN_COMMAND_BACKGROUND", false);
            intent.putExtra("com.termux.RUN_COMMAND_SESSION_ACTION", "0");
            startService(intent);
            Toast.makeText(this, "Sent to Termux: " + mode, Toast.LENGTH_LONG).show();
            status.setText("Termux command sent (" + mode + "). "
                + "Watch the Termux session; cast URL: http://"
                + (tailscaleIp() != null ? tailscaleIp() : "127.0.0.1") + ":8000/");
        } catch (Exception e) {
            Toast.makeText(this, "Termux not available: " + e.getMessage(),
                Toast.LENGTH_LONG).show();
            status.setText("Could not reach Termux. Install the F-Droid Termux build, "
                + "open it once, set allow-external-apps=true, then retry.\n" + e);
        }
    }
}
