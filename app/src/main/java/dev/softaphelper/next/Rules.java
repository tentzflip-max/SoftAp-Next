package dev.softaphelper.next;

import java.util.*;

public final class Rules {
  public static final String DEFAULT_CHANNELS = "149,153,157,161,165";
  public static final Map<String, Integer> WIDTHS =
      Map.of("20", 2, "40", 3, "80", 4, "160", 6, "320", 11);
  public static final Set<String> PACKAGES =
      Set.of(
          "com.android.networkstack.tethering",
          "com.android.networkstack.tethering.inprocess",
          "com.google.android.networkstack.tethering",
          "com.google.android.networkstack.tethering.inprocess");

  public static boolean systemProcess(String name) {
    return "system".equals(name) || "system_server".equals(name) || "android".equals(name);
  }

  public static boolean validMac(String s) {
    return s.matches("(?i)[0-9a-f][02468ace](:[0-9a-f]{2}){5}") && !s.equals("00:00:00:00:00:00");
  }

  public static Set<Integer> channels(String s) {
    Set<Integer> result = new TreeSet<>();
    for (String token : s.trim().split("[,，\\s]+")) {
      if (!token.matches("[0-9]{2,3}")) return Set.of();
      int c = Integer.parseInt(token);
      if (!(((c >= 36 && c <= 64 || c >= 100 && c <= 144) && c % 4 == 0)
          || c >= 149 && c <= 177 && (c - 149) % 4 == 0)) return Set.of();
      result.add(c);
    }
    return result;
  }
}
