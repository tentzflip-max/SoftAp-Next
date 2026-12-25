package dev.softaphelper.next;

import android.content.*;
import android.net.*;
import android.os.*;
import android.util.Log;
import io.github.libxposed.api.XposedModule;
import java.lang.reflect.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public final class ModuleEntry extends XposedModule {
  private final Set<Executable> installed = ConcurrentHashMap.newKeySet();
  private volatile Map<String, ?> config;
  private SharedPreferences remote;
  private String process;
  private final SharedPreferences.OnSharedPreferenceChangeListener listener =
      (p, k) -> config = p.getAll();

  @Override
  public void onModuleLoaded(ModuleLoadedParam p) {
    process = p.getProcessName();
    refresh();
  }

  private synchronized void refresh() {
    if (config != null) return;
    try {
      remote = getRemotePreferences("settings");
      remote.registerOnSharedPreferenceChangeListener(listener);
      config = remote.getAll();
    } catch (Throwable t) {
      warn("Preferences unavailable", t);
    }
  }

  String value(String key, String fallback) {
    if (config == null) refresh();
    var snapshot = config;
    if (snapshot == null) return null;
    Object v = snapshot.get(key);
    return v == null ? fallback : v instanceof String ? (String) v : null;
  }

  boolean enabled(String key) {
    return "1".equals(value(key, "0"));
  }

  void warn(String message, Throwable t) {
    log(Log.WARN, "SoftApNext", message, t);
  }

  void install(Executable target, Hooker handler) {
    if (!installed.add(target)) return;
    try {
      hook(target).intercept(handler);
      log(Log.INFO, "SoftApNext", "Installed " + target + " in " + process);
    } catch (Throwable t) {
      installed.remove(target);
      warn("Hook failed " + target, t);
    }
  }

  @Override
  public void onSystemServerStarting(SystemServerStartingParam p) {
    try {
      WifiHook.install(this);
    } catch (Throwable t) {
      warn("Wi-Fi unavailable", t);
    }
    tether(p.getClassLoader());
  }

  @Override
  public void onPackageReady(PackageReadyParam p) {
    if (!Rules.PACKAGES.contains(p.getPackageName())) return;
    if (Rules.systemProcess(process)
        || process.contains("networkstack")
        || process.equals(p.getPackageName())) tether(p.getClassLoader());
  }

  private void tether(ClassLoader loader) {
    try {
      TetheringHook.install(this, HookTargets.resolveIpServer(loader));
    } catch (ClassNotFoundException ignored) {
      /* May live in the other scope. */
    } catch (Throwable t) {
      warn("Tethering unavailable", t);
    }
    boolean found = false;
    for (String prefix : new String[] {"android.net.", "android.net.connectivity.android.net."}) {
      try {
        Class<?> c = Class.forName(prefix + "dhcp.DhcpServingParamsParcelExt", false, loader);
        install(
            c.getDeclaredMethod("setMetered", boolean.class),
            chain -> enabled("metered") ? chain.proceed(new Object[] {false}) : chain.proceed());
        found = true;
      } catch (ReflectiveOperationException ignored) {
      }
    }
    if (!found && (process.contains("networkstack") || Rules.PACKAGES.contains(process)))
      log(Log.WARN, "SoftApNext", "DHCP setMetered unavailable in " + process);
  }
}
