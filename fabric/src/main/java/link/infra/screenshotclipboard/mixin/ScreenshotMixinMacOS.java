package link.infra.screenshotclipboard.mixin;

import link.infra.screenshotclipboard.common.MacOSCompat;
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
public class ScreenshotMixinMacOS {
	// Inject after saving the image
	@Inject(at = @At("TAIL"), method = "lambda$grab$3(Lcom/mojang/blaze3d/platform/NativeImage;Ljava/io/File;Ljava/util/function/Consumer;)V")
	private static void screenshotCapturedMac(NativeImage nativeImage, File file, Consumer<Component> consumer, CallbackInfo ci) {
		MacOSCompat.doCopyMacOS(file.getAbsolutePath());
	}
}