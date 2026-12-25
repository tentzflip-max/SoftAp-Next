package dev.softaphelper.next;

import android.content.*;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Binder;

public final class StatusProvider extends ContentProvider {
  public static SharedPreferences records(Context c) {
    return c.createDeviceProtectedStorageContext()
        .getSharedPreferences("status", Context.MODE_PRIVATE);
  }

  @Override
  public boolean onCreate() {
    return true;
  }

  @Override
  public int update(Uri uri, ContentValues v, String where, String[] args) {
    int uid = Binder.getCallingUid();
    Context ctx = getContext();
    boolean trusted = uid == 1000 || uid == android.os.Process.myUid();
    for (String pkg : Rules.PACKAGES) {
      try {
        if (ctx.getPackageManager().getPackageUid(pkg, 0) == uid) trusted = true;
      } catch (PackageManager.NameNotFoundException ignored) {
      }
    }
    if (!trusted) throw new SecurityException("Invalid reporter");
    if (!"/report".equals(uri.getPath()) || !v.containsKey("type")) return 0;
    var profile = SharingProfile.fromType(v.getAsInteger("type"));
    if (profile == null) return 0;
    var editor = records(ctx).edit();
    for (String key : new String[] {"ip", "iface", "error"}) {
      String s = v.getAsString(key);
      if (s == null || s.length() > 96) return 0;
      editor.putString(profile.statusKey(key), s);
    }
    editor
        .remove(profile.statusKey("pending"))
        .putLong(profile.statusKey("time"), System.currentTimeMillis())
        .apply();
    return 1;
  }

  @Override
  public Cursor query(Uri uri, String[] p, String s, String[] a, String o) {
    return null;
  }

  @Override
  public String getType(Uri u) {
    return null;
  }

  @Override
  public Uri insert(Uri u, ContentValues v) {
    return null;
  }

  @Override
  public int delete(Uri u, String s, String[] a) {
    return 0;
  }
}
