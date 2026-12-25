package dev.softaphelper.next;

import android.content.*;
import android.net.MacAddress;
import android.net.wifi.SoftApConfiguration;
import android.util.SparseIntArray;
import java.util.*;

final class WifiHook {
  private static final SessionMac session = new SessionMac();
  private static boolean registered;

  // A configuration may be copied repeatedly during one hotspot session.
  private static synchronized MacAddress randomAddress() throws ReflectiveOperationException {
    if (!registered) {
      Context context = TetheringHook.currentContext();
      if (context == null) return null;
      BroadcastReceiver receiver =
          new BroadcastReceiver() {
            @Override
            public void onReceive(Context c, Intent i) {
              if (!isInitialStickyBroadcast()) session.onState(i.getIntExtra("wifi_state", -1));
            }
          };
      IntentFilter filter = new IntentFilter("android.net.wifi.WIFI_AP_STATE_CHANGED");
      if (android.os.Build.VERSION.SDK_INT >= 33)
        context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED);
      else context.registerReceiver(receiver, filter);
      registered = true;
    }
    return MacAddress.fromBytes(session.address());
  }

  static void install(ModuleEntry entry) {
    for (var ctor : SoftApConfiguration.class.getDeclaredConstructors()) {
      var t = ctor.getParameterTypes();
      if (t.length <= 23
          || t[1] != MacAddress.class
          || t[4] != SparseIntArray.class
          || t[21] != Set.class
          || t[23] != int.class) continue;
      entry.install(
          ctor,
          chain -> {
            Object[] args = chain.getArgs().toArray();
            String mode = entry.value("macMode", "system");
            String mac = entry.value("mac", "");
            if ("fixed".equals(mode) && mac != null && Rules.validMac(mac))
              args[1] = MacAddress.fromString(mac);
            if ("random".equals(mode)) {
              try {
                MacAddress candidate = randomAddress();
                if (candidate != null) args[1] = candidate;
              } catch (Exception e) {
                entry.warn("Random BSSID unavailable", e);
              }
            }
            if (entry.enabled("lock")
                && args[4] instanceof SparseIntArray bands
                && bands.get(2, -1) == 0
                && args[21] instanceof Set<?> allowed
                && allowed.isEmpty()) {
              var channels = Rules.channels(entry.value("channels", Rules.DEFAULT_CHANNELS));
              var width = Rules.WIDTHS.get(entry.value("width", "320"));
              if (!channels.isEmpty() && width != null) {
                args[21] = channels;
                args[23] = width;
              }
            }
            return chain.proceed(args);
          });
    }
  }
}
