package app.hearth.cauldron;

import org.robolectric.annotation.Implementation;
import org.robolectric.annotation.Implements;

/**
 * For tests of the see-through menus with the real still (FireStill.test = null), such as "one still for all windows". Robolectric takes a copy of the screen by drawing it at once, in the middle of
 * Compose's own work, and Compose then stops with "Compose Runtime internal error". Here the copies of the whole window are never taken; FireStills.taken still counts how often one was asked for. The
 * tests' own pictures name a part of the window, and those are taken as always. Hearth found it, and Cauldron too (January 2027).
 *
 * On such a test: @Config(shadows = [NoPixelCopy::class]). Copy the file into the app's tests, with the app's package.
 */
@Implements(android.view.PixelCopy.class)
public class NoPixelCopy extends org.robolectric.shadows.ShadowPixelCopy {
    @Implementation
    protected static void request(android.view.Window source, android.graphics.Bitmap dest, android.view.PixelCopy.OnPixelCopyFinishedListener listener, android.os.Handler handler) { }
}
