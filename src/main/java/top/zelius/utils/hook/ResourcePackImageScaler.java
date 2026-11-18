package top.zelius.utils.hook;

import java.awt.Graphics;
import java.awt.image.BufferedImage;

public final class ResourcePackImageScaler {

	public static final int SIZE = 64;

	private ResourcePackImageScaler() {
	}

	public static BufferedImage scalePackImage(BufferedImage image) {
		if (image == null) {
			return null;
		}
		BufferedImage scaled = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
		Graphics graphics = scaled.getGraphics();
		graphics.drawImage(image, 0, 0, SIZE, SIZE, null);
		graphics.dispose();
		return scaled;
	}
}
