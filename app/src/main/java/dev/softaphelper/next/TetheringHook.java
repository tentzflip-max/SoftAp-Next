package dev.softaphelper.next;

import android.content.*;
import android.net.*;
import java.lang.reflect.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

final class TetheringHook {
  private static final AtomicLong sequence = new AtomicLong();
  private static final Map<SharingProfile, Long> latest = new ConcurrentHashMap<>();

  static void install(ModuleEntry entry, Class<?> server) throws Exception {
    Field type = server.getDeclaredField("mInterfaceType");
    Field name = server.getDeclaredField("mIfaceName");
    type.setAccessible(true);
    name.setAccessible(true);
    try {
      entry.install(
          HookTargets.ipv6Method(server, LinkProperties.class),
          c ->
              c.getArg(0) != null && type.getInt(c.getThisObject()) == 0 && entry.enabled("ipv6")
                  ? null
                  : c.proceed());
    } catch (NoSuchMethodException e) {
      entry.warn("IPv6 unavailable", e);
    }

    entry.install(
        HookTargets.ipv4Method(server),
        chain -> {
          var profile = SharingProfile.fromType(type.getInt(chain.getThisObject()));
          String iface = (String) name.get(chain.getThisObject());
          if (profile == null || iface == null || !configuring(server)) return chain.proceed();
          String address = entry.value(profile.key, profile.defaultIp);
          String reason = "";
          LinkAddress chosen = null;
          try {
            if (!SharingProfile.isValidAddress(address)) reason = "config";
            else {
              reason = conflict(address, iface);
              if (reason.isEmpty())
                chosen =
                    LinkAddress.class
                        .getDeclaredConstructor(String.class)
                        .newInstance(address + "/24");
            }
          } catch (Exception e) {
            reason = "interfaces";
          }
          LinkAddress result = chosen == null ? (LinkAddress) chain.proceed() : chosen;
          String error = reason;
          long id = sequence.incrementAndGet();
          latest.put(profile, id);
          new Thread(() -> verify(entry, profile, iface, result, error, id), "SoftApNext-status")
              .start();
          return result;
        });
  }

  private static boolean configuring(Class<?> server) {
    for (var f : Thread.currentThread().getStackTrace())
      if (f.getClassName().equals(server.getName()) && f.getMethodName().equals("configureIPv4"))
        return true;
    return false;
  }

  static String conflict(String address, String iface) throws SocketException {
    for (var nic : Collections.list(NetworkInterface.getNetworkInterfaces())) {
      if (nic.getName().equals(iface) || !nic.isUp() || nic.isLoopback()) continue;
      for (var local : nic.getInterfaceAddresses()) {
        InetAddress ip = local.getAddress();
        if (ip instanceof Inet4Address
            && !ip.isAnyLocalAddress()
            && SharingProfile.overlaps(
                address, ip.getHostAddress(), local.getNetworkPrefixLength()))
          return "conflict " + nic.getName() + " " + ip.getHostAddress();
      }
    }
    return "";
  }

  // Only report the address after the interface actually acquired it.
  private static void verify(
      ModuleEntry entry,
      SharingProfile profile,
      String iface,
      LinkAddress result,
      String error,
      long id) {
    try {
      String actual = "";
      for (int i = 0; result != null && i < 10; i++) {
        if (i > 0) Thread.sleep(1000);
        NetworkInterface nic = NetworkInterface.getByName(iface);
        if (nic != null && Collections.list(nic.getInetAddresses()).contains(result.getAddress())) {
          actual = result.getAddress().getHostAddress();
          break;
        }
      }
      if (latest.get(profile) != id) return;
      Context ctx = currentContext();
      if (ctx == null || ctx.getApplicationInfo().uid != android.os.Process.myUid()) return;
      ContentValues v = new ContentValues();
      v.put("type", profile.type);
      v.put("iface", iface);
      v.put("ip", actual);
      v.put("error", actual.isEmpty() && error.isEmpty() ? "missing" : error);
      ctx.getContentResolver()
          .update(Uri.parse("content://dev.softaphelper.next.status/report"), v, null, null);
    } catch (Throwable t) {
      entry.warn("Status unavailable", t);
    }
  }

  static Context currentContext() throws ReflectiveOperationException {
    Class<?> at = Class.forName("android.app.ActivityThread");
    Context ctx = (Context) at.getMethod("currentApplication").invoke(null);
    if (ctx == null && android.os.Process.myUid() == 1000) {
      Object thread = at.getMethod("currentActivityThread").invoke(null);
      ctx = (Context) at.getMethod("getSystemContext").invoke(thread);
    }
    return ctx;
  }
}
