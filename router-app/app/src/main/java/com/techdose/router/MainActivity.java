package com.techdose.router;

import android.app.Activity;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.LinkAddress;
import android.net.LinkProperties;
import android.net.Network;
import android.net.RouteInfo;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.json.JSONObject;

public class MainActivity extends Activity {
    private WebView web;
    private volatile boolean scanning;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        web = new WebView(this);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.addJavascriptInterface(new Bridge(), "Native");
        setContentView(web);
        web.loadUrl("file:///android_asset/index.html");
    }

    private void js(final String code) {
        runOnUiThread(() -> web.evaluateJavascript(code, null));
    }

    /** {gateway, self} for the active network, empty strings if unknown. */
    private String[] network() {
        String gw = "", self = "";
        ConnectivityManager cm = (ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
        Network n = cm.getActiveNetwork();
        LinkProperties lp = n == null ? null : cm.getLinkProperties(n);
        if (lp != null) {
            for (RouteInfo r : lp.getRoutes())
                if (r.isDefaultRoute() && r.getGateway() instanceof Inet4Address)
                    gw = r.getGateway().getHostAddress();
            for (LinkAddress a : lp.getLinkAddresses())
                if (a.getAddress() instanceof Inet4Address) self = a.getAddress().getHostAddress();
        }
        return new String[] { gw, self };
    }

    class Bridge {
        @JavascriptInterface public String info() {
            String[] n = network();
            return "{\"gateway\":\"" + n[0] + "\",\"self\":\"" + n[1] + "\"}";
        }

        @JavascriptInterface public void openRouter(String custom) {
            String gw = custom.trim().isEmpty() ? network()[0] : custom.trim();
            if (!gw.isEmpty())
                startActivity(new Intent(MainActivity.this, RouterActivity.class).putExtra("ip", gw));
        }

        /** Pings the local /24. */
        @JavascriptInterface public void scan() {
            final String self = network()[1];
            if (scanning) return;
            if (self.isEmpty()) { js("scanDone()"); return; }
            scanning = true;
            new Thread(() -> {
                String base = self.substring(0, self.lastIndexOf('.') + 1);
                ExecutorService pool = Executors.newFixedThreadPool(32);
                for (int i = 1; i < 255; i++) {
                    final String ip = base + i;
                    pool.execute(() -> probe(ip));
                }
                pool.shutdown();
                try { pool.awaitTermination(2, TimeUnit.MINUTES); } catch (InterruptedException ignored) { }
                scanning = false;
                js("scanDone()");
            }).start();
        }

        private void probe(String ip) {
            try {
                Process p = Runtime.getRuntime().exec(new String[] { "/system/bin/ping", "-c", "1", "-W", "1", ip });
                if (p.waitFor() != 0) return;
                String name = InetAddress.getByName(ip).getCanonicalHostName();
                js("addDevice(" + JSONObject.quote(ip) + "," + JSONObject.quote(name) + ")");
            } catch (Exception ignored) { }
        }

        /** Wake-on-LAN magic packet. */
        @JavascriptInterface public void wake(String mac) {
            new Thread(() -> {
                try {
                    String[] h = mac.trim().split("[:-]");
                    if (h.length != 6) throw new IllegalArgumentException();
                    byte[] data = new byte[102];
                    for (int i = 0; i < 6; i++) data[i] = (byte) 0xff;
                    for (int i = 6; i < 102; i++) data[i] = (byte) Integer.parseInt(h[i % 6], 16);
                    try (DatagramSocket s = new DatagramSocket()) {
                        s.setBroadcast(true);
                        s.send(new DatagramPacket(data, data.length, InetAddress.getByName("255.255.255.255"), 9));
                    }
                    js("woke(true)");
                } catch (Exception e) { js("woke(false)"); }
            }).start();
        }
    }
}
