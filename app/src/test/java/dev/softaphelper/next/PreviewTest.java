package dev.softaphelper.next;

import static org.junit.Assert.*;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Looper;
import android.view.View;
import java.io.*;
import java.time.Duration;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 32, qualifiers = "zh-rCN-w400dp-h880dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class PreviewTest {
  @Test
  public void light() throws Exception {
    capture("light");
  }

  @Test
  @Config(qualifiers = "en-rUS-w400dp-h880dp-night-xxhdpi")
  public void dark() throws Exception {
    capture("dark");
  }

  private void capture(String name) throws Exception {
    try (var controller = Robolectric.buildActivity(MainActivity.class).setup()) {
      View root = controller.get().getWindow().getDecorView();
      Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1));
      assertFalse(ConfigRepository.INSTANCE.getConnected());
      assertTrue(root.getWidth() > 0);
      Bitmap bitmap =
          Bitmap.createBitmap(root.getWidth(), root.getHeight(), Bitmap.Config.ARGB_8888);
      root.draw(new Canvas(bitmap));
      File dir = new File("build/previews");
      dir.mkdirs();
      try (var stream = new FileOutputStream(new File(dir, name + ".png"))) {
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream);
      }
    }
  }
}
