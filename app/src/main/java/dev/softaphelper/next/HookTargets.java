package dev.softaphelper.next;

import java.lang.reflect.Method;

/** Connectivity Mainline can relocate implementation classes on newer Android releases. */
public final class HookTargets {
  private HookTargets() {}

  public static Class<?> resolveIpServer(ClassLoader loader) throws ClassNotFoundException {
    ClassNotFoundException last = null;
    for (String name :
        new String[] {
          "android.net.ip.IpServer", "android.net.connectivity.android.net.ip.IpServer"
        }) {
      try {
        return Class.forName(name, false, loader);
      } catch (ClassNotFoundException missing) {
        last = missing;
      }
    }
    throw last;
  }

  public static Method ipv4Method(Class<?> type) throws NoSuchMethodException {
    // Prefer the current signature; never select an arbitrary same-name overload.
    for (Class<?>[] parameters :
        new Class<?>[][] {{int.class, boolean.class}, {boolean.class}, {}}) {
      try {
        Method method = type.getDeclaredMethod("requestIpv4Address", parameters);
        if (!method.getReturnType().getName().equals("android.net.LinkAddress")) continue;
        method.setAccessible(true);
        return method;
      } catch (NoSuchMethodException ignored) {
      }
    }
    throw new NoSuchMethodException(type.getName() + ".requestIpv4Address: unsupported signature");
  }

  public static Method ipv6Method(Class<?> type, Class<?> properties) throws NoSuchMethodException {
    for (Class<?>[] params : new Class<?>[][] {{properties, int.class}, {properties}}) {
      try {
        Method m = type.getDeclaredMethod("updateUpstreamIPv6LinkProperties", params);
        if (m.getReturnType() == void.class) return m;
      } catch (NoSuchMethodException ignored) {
      }
    }
    throw new NoSuchMethodException("Unsupported IPv6 method");
  }
}
