package link.infra.screenshotclipboard.mixin;

import link.infra.screenshotclipboard.common.ScreenshotToClipboard;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Screenshot;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.io.File;
import java.util.function.Consumer;

@Mixin(Screenshot.class)
public class ScreenshotMixinAWT {
	// The lambda in grab(File, String, RenderTarget, int, Consumer) that saves the file on the IO pool is lambda$grab$3
	// Inject before it starts saving the file (HEAD is the safest place to do this)
	@Inject(at = @At(value = "HEAD"), method = "lambda$grab$3(Lcom/mojang/blaze3d/platform/NativeImage;Ljava/io/File;Ljava/util/function/Consumer;)V")
	private static void screenshotCaptured(NativeImage nativeImage_1, File file_1, Consumer<Component> consumer_1, CallbackInfo ci) {
		ScreenshotToClipboard.handleScreenshotAWT(nativeImage_1);
	}
}