package link.infra.screenshotclipboard.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.imageio.ImageIO;
import java.awt.Image;
import java.awt.Toolkit;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.StringSelection;
import java.awt.datatransfer.Transferable;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Takes a screenshot with the screenshot key and checks that the same picture lands on the system clipboard.
 * The clipboard contents from before the test are put back afterwards.
 */
public class ScreenshotToClipboardClientTest implements FabricClientGameTest {
	private static final Logger LOGGER = LoggerFactory.getLogger("screenshotclipboard-gametest");

	@Override
	public void runTest(ClientGameTestContext context) {
		check("false".equals(System.getProperty("java.awt.headless")), "java.awt.headless was switched off before AWT loaded");

		Clipboard clipboard = Toolkit.getDefaultToolkit().getSystemClipboard();
		Transferable previous = clipboard.getContents(null);
		try {
			clipboard.setContents(new StringSelection("screenshot-to-clipboard gametest placeholder"), null);
			check(!clipboard.isDataFlavorAvailable(DataFlavor.imageFlavor), "the clipboard holds no image before the screenshot");

			try (TestSingleplayerContext world = context.worldBuilder().create()) {
				world.getConnection().waitForChunksRender();
				Path screenshotDir = context.computeOnClient(client -> client.gameDirectory.toPath().resolve("screenshots"));
				Set<Path> before = listPngs(screenshotDir);

				context.getInput().pressKey(options -> options.keyScreenshot);

				// The file is written on the IO pool and the clipboard copy runs on its own thread, so wait for both.
				context.waitFor(client -> listPngs(screenshotDir).size() > before.size() && clipboard.isDataFlavorAvailable(DataFlavor.imageFlavor), 400);
				check(true, "the screenshot key wrote a file and put an image on the clipboard");

				Path file = listPngs(screenshotDir).stream()
						.filter(p -> !before.contains(p))
						.max(Comparator.comparing(p -> p.toFile().lastModified()))
						.orElseThrow();
				BufferedImage saved = ImageIO.read(file.toFile());
				BufferedImage copied = toBufferedImage((Image) clipboard.getData(DataFlavor.imageFlavor));
				LOGGER.info("Saved {} is {}x{}, clipboard image is {}x{}", file.getFileName(), saved.getWidth(), saved.getHeight(), copied.getWidth(), copied.getHeight());

				check(saved.getWidth() == copied.getWidth() && saved.getHeight() == copied.getHeight(), "the clipboard image has the same size as the saved screenshot");
				int mismatches = 0;
				int samples = 0;
				for (int y = 0; y < saved.getHeight(); y += saved.getHeight() / 16) {
					for (int x = 0; x < saved.getWidth(); x += saved.getWidth() / 16) {
						samples++;
						if ((saved.getRGB(x, y) & 0xFFFFFF) != (copied.getRGB(x, y) & 0xFFFFFF)) {
							mismatches++;
						}
					}
				}
				check(mismatches == 0, "the clipboard image matches the saved screenshot at " + samples + " sample points (" + mismatches + " differ)");
				ImageIO.write(copied, "png", screenshotDir.resolve("clipboard-copy.png").toFile());
			}
		} catch (IOException | java.awt.datatransfer.UnsupportedFlavorException e) {
			throw new RuntimeException(e);
		} finally {
			// An empty clipboard has no contents to put back, so leave an empty string instead of the screenshot.
			clipboard.setContents(previous != null ? previous : new StringSelection(""), null);
		}
	}

	private static Set<Path> listPngs(Path dir) {
		if (!Files.isDirectory(dir)) {
			return Set.of();
		}
		try (Stream<Path> files = Files.list(dir)) {
			return files.filter(p -> p.getFileName().toString().endsWith(".png")).collect(Collectors.toSet());
		} catch (IOException e) {
			throw new RuntimeException(e);
		}
	}

	private static BufferedImage toBufferedImage(Image image) {
		if (image instanceof BufferedImage buffered) {
			return buffered;
		}
		BufferedImage copy = new BufferedImage(image.getWidth(null), image.getHeight(null), BufferedImage.TYPE_INT_RGB);
		copy.getGraphics().drawImage(image, 0, 0, null);
		return copy;
	}

	private static void check(boolean condition, String what) {
		if (!condition) {
			throw new AssertionError("Check failed: " + what);
		}
		LOGGER.info("ok: {}", what);
	}
}
