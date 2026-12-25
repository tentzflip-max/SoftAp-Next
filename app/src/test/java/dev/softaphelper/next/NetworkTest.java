package dev.softaphelper.next;

import static org.junit.Assert.*;

import android.net.LinkAddress;
import org.junit.Test;

public class NetworkTest {
  @Test
  public void profiles() {
    assertTrue(Rules.systemProcess("system"));
    assertTrue(Rules.systemProcess("system_server"));
    assertFalse(Rules.systemProcess("com.android.networkstack.process"));
    assertSame(SharingProfile.fromType(1), SharingProfile.fromType(4));
    assertNull(SharingProfile.fromType(6));
    assertEquals("192.168.43.1", SharingProfile.fromType(0).defaultIp);
    assertEquals("192.168.46.1", SharingProfile.fromType(3).defaultIp);
    assertEquals("192.168.44.1", SharingProfile.fromType(2).defaultIp);
    assertEquals("192.168.45.1", SharingProfile.fromType(5).defaultIp);
  }

  @Test
  public void gateways() {
    for (var s :
        new String[] {
          "192.168.043.1", "10.1.1.0", "172.32.0.1", "172.16.0.255", "8.8.8.8", "::1", "10.1.1.2/24"
        }) assertFalse(SharingProfile.isValidAddress(s));
    assertEquals("172.31.10.x", SharingProfile.subnetLabel("172.31.10.254"));
  }

  @Test
  public void localConflict() {
    assertTrue(SharingProfile.overlaps("10.0.1.1", "10.0.1.200", 30));
    assertTrue(SharingProfile.overlaps("10.0.1.1", "10.0.2.200", 16));
    assertFalse(SharingProfile.overlaps("10.0.1.1", "10.0.2.200", 24));
  }

  @Test
  public void wifi() {
    assertFalse(Rules.validMac("ff:ff:ff:ff:ff:ff"));
    assertTrue(Rules.validMac("02:01:02:03:04:05"));
    assertTrue(Rules.channels("36,37").isEmpty());
    assertEquals(3, Rules.channels("36, 40，149,149").size());
  }

  static class Target {
    LinkAddress requestIpv4Address(boolean old) {
      return null;
    }

    LinkAddress requestIpv4Address(int scope, boolean previous) {
      return null;
    }
  }

  static class Unknown {
    String requestIpv4Address() {
      return "";
    }
  }

  @Test
  public void signatures() throws Exception {
    assertEquals(2, HookTargets.ipv4Method(Target.class).getParameterCount());
    assertThrows(NoSuchMethodException.class, () -> HookTargets.ipv4Method(Unknown.class));
  }

  static class V6 {
    void updateUpstreamIPv6LinkProperties(Object props, int ttl) {}
  }

  static class V6Old {
    void updateUpstreamIPv6LinkProperties(Object props) {}
  }

  @Test
  public void ipv6Signatures() throws Exception {
    assertEquals(2, HookTargets.ipv6Method(V6.class, Object.class).getParameterCount());
    assertEquals(1, HookTargets.ipv6Method(V6Old.class, Object.class).getParameterCount());
    assertThrows(NoSuchMethodException.class, () -> HookTargets.ipv6Method(V6.class, String.class));
  }

  @Test
  public void randomAddressFollowsHotspotSession() {
    SessionMac session = new SessionMac();
    byte[] first = session.address();
    assertEquals(2, first[0] & 3);
    for (int state : new int[] {12, 13, 10}) {
      session.onState(state);
      assertArrayEquals(first, session.address());
    }
    session.onState(11);
    byte[] second = session.address();
    assertFalse(java.util.Arrays.equals(first, second));
    session.onState(14);
    assertFalse(java.util.Arrays.equals(second, session.address()));
  }
}
