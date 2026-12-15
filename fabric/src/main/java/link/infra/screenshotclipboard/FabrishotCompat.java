package link.infra.screenshotclipboard;

import link.infra.screenshotclipboard.common.MacOSCompat;
import link.infra.screenshotclipboard.common.ScreenshotToClipboard;
import me.ramidzkh.fabrishot.event.FramebufferCaptureCallback;
import me.ramidzkh.fabrishot.event.ScreenshotSaveCallback;

public class FabrishotCompat {
	public static void init() {
		// Fabrishot now passes the captured NativeImage instead of a raw RGB buffer
		FramebufferCaptureCallback.EVENT.register(ScreenshotToClipboard::handleScreenshotAWT);

		ScreenshotSaveCallback.EVENT.register(file ->
			MacOSCompat.doCopyMacOS(file.toString()));
	}
}
