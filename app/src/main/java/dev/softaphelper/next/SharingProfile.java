package dev.softaphelper.next;

/** One address per logical sharing type; USB protocols deliberately share one key. */
public enum SharingProfile {
  WIFI("ip", "192.168.43.1", 0),
  USB("usb_ip", "192.168.42.1", 1),
  BLUETOOTH("bluetooth_ip", "192.168.44.1", 2),
  ETHERNET("ethernet_ip", "192.168.45.1", 5),
  P2P("p2p_ip", "192.168.46.1", 3);

  public final String key;
  public final String defaultIp;
  public final int type;

  SharingProfile(String key, String defaultIp, int type) {
    this.key = key;
    this.defaultIp = defaultIp;
    this.type = type;
  }

  public static SharingProfile fromType(int type) {
    if (type == 4) return USB;
    for (SharingProfile profile : values()) if (profile.type == type) return profile;
    return null;
  }

  public String statusKey(String field) {
    return "last_" + key + "_" + field;
  }

  private static long ipv4(String text) {
    if (text == null) throw new IllegalArgumentException("Missing address");
    String[] parts = text.split("\\.", -1);
    if (parts.length != 4) throw new IllegalArgumentException("Expected IPv4");
    long result = 0;
    for (String part : parts) {
      if (part.isEmpty() || part.length() > 3 || (part.length() > 1 && part.charAt(0) == '0'))
        throw new IllegalArgumentException("Invalid octet");
      for (int i = 0; i < part.length(); i++)
        if (part.charAt(i) < '0' || part.charAt(i) > '9')
          throw new IllegalArgumentException("Invalid digit");
      int value = Integer.parseInt(part);
      if (value > 255) throw new IllegalArgumentException("Invalid octet");
      result = (result << 8) | value;
    }
    return result;
  }

  public static boolean isValidAddress(String text) {
    try {
      long address = ipv4(text);
      int first = (int) (address >>> 24), second = (int) ((address >>> 16) & 255);
      int host = (int) (address & 255);
      return host != 0
          && host != 255
          && (first == 10
              || (first == 172 && second >= 16 && second <= 31)
              || (first == 192 && second == 168));
    } catch (IllegalArgumentException invalid) {
      return false;
    }
  }

  public static String subnetLabel(String address) {
    return isValidAddress(address) ? address.substring(0, address.lastIndexOf('.') + 1) + "x" : "—";
  }

  public static boolean overlaps(String gateway, String other, int prefixLength) {
    if (prefixLength < 0 || prefixLength > 32) throw new IllegalArgumentException("Invalid prefix");
    int common = Math.min(24, prefixLength);
    long mask = common == 0 ? 0 : (0xffffffffL << (32 - common)) & 0xffffffffL;
    return (ipv4(gateway) & mask) == (ipv4(other) & mask);
  }
}
