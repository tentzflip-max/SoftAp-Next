package dev.softaphelper.next;

import java.security.SecureRandom;

final class SessionMac {
  private final SecureRandom random = new SecureRandom();
  private byte[] current;

  synchronized byte[] address() {
    if (current == null) {
      current = new byte[6];
      random.nextBytes(current);
      current[0] = (byte) ((current[0] & 252) | 2);
    }
    return current.clone();
  }

  synchronized void onState(int state) {
    // WifiManager.WIFI_AP_STATE_DISABLED or WIFI_AP_STATE_FAILED
    if (state == 11 || state == 14) current = null;
  }
}
