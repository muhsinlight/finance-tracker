package com.takuma.finance_tracker;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Random;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;

import com.takuma.finance_tracker.dto.ReceiptReadResponse;
import com.takuma.finance_tracker.exception.InvalidRequestException;
import com.takuma.finance_tracker.service.impl.ReceiptServiceImpl;
import com.takuma.finance_tracker.service.support.CurrentUserProvider;

class ReceiptOcrTest {

	private final ReceiptServiceImpl service = new ReceiptServiceImpl(new CurrentUserProvider() {
		@Override
		public Long userId() {
			return 1L;
		}
	});

	@Test
	void cleanMarketReceipt() throws Exception {
		assertRead(draw(List.of(
				"MIGROS TICARET A.S.",
				"08.10.2026  19:05",
				"SUT 1 LT                 42,50",
				"EKMEK                    15,00",
				"INDIRIM ONCESI          200,00",
				"KDV %10                   5,22",
				"TOPLAM                   57,50",
				"NAKIT                    57,50")),
				"MIGROS", LocalDate.of(2026, 10, 8), "57.50", true);
	}

	@Test
	void cleanGasReceipt() throws Exception {
		assertRead(draw(List.of(
				"OPET PETROL",
				"POMPA 4",
				"08/10/2026 19:22",
				"MOTORIN",
				"LITRE                    32,450",
				"BIRIM FIYAT              44,90",
				"KDV                      242,83",
				"TUTAR                  1.457,00")),
				"OPET", LocalDate.of(2026, 10, 8), "1457.00", true);
	}

	@Test
	void cleanShellReceipt() throws Exception {
		assertRead(draw(List.of(
				"SHELL",
				"07.10.2026  08:41",
				"BENZIN 95",
				"LITRE                    18,200",
				"BIRIM FIYAT              48,94",
				"KDV                      148,46",
				"GENEL TOPLAM            890,75")),
				"SHELL", LocalDate.of(2026, 10, 7), "890.75", true);
	}

	@Test
	void noisyMarketKeepsTotalAndDate() throws Exception {
		assertRead(degrade(draw(List.of(
				"MIGROS TICARET A.S.",
				"08.10.2026  19:05",
				"SUT 1 LT                 42,50",
				"EKMEK                    15,00",
				"INDIRIM ONCESI          200,00",
				"KDV %10                   5,22",
				"TOPLAM                   57,50",
				"NAKIT                    57,50"))),
				"MIGROS", LocalDate.of(2026, 10, 8), "57.50", true);
	}

	@Test
	void noisyGasKeepsTotal() throws Exception {
		BufferedImage image = degrade(draw(List.of(
				"OPET PETROL",
				"POMPA 4",
				"08/10/2026 19:22",
				"MOTORIN",
				"LITRE                    32,450",
				"BIRIM FIYAT              44,90",
				"KDV                      242,83",
				"TUTAR                  1.457,00")));
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		ImageIO.write(image, "png", bytes);
		ReceiptReadResponse read = service.read(bytes.toByteArray());
		assertEquals(0, new BigDecimal("1457.00").compareTo(read.getAmount()), read.getText());
		assertTrue(fold(read.getMerchant()).contains("OPET"), read.getText());
		assertEquals(2026, read.getOccurredOn().getYear(), read.getText());
		assertEquals(10, read.getOccurredOn().getMonthValue(), read.getText());
	}

	@Test
	void largeMarketIsScaledAndRead() throws Exception {
		BufferedImage market = draw(List.of(
				"MIGROS TICARET A.S.",
				"08.10.2026  19:05",
				"SUT 1 LT                 42,50",
				"EKMEK                    15,00",
				"INDIRIM ONCESI          200,00",
				"KDV %10                   5,22",
				"TOPLAM                   57,50",
				"NAKIT                    57,50"));
		assertRead(scaleLongSide(market, 3200), "MIGROS", LocalDate.of(2026, 10, 8), "57.50", true);
	}

	@Test
	void flatMarketContrastIsLifted() throws Exception {
		BufferedImage market = draw(List.of(
				"MIGROS TICARET A.S.",
				"08.10.2026  19:05",
				"TOPLAM                   57,50"));
		assertRead(flatten(market), "MIGROS", LocalDate.of(2026, 10, 8), "57.50", true);
	}

	@Test
	void rejectsEmptyFile() {
		assertThrows(InvalidRequestException.class, () -> service.read(new byte[0]));
		assertThrows(InvalidRequestException.class, () -> service.read(new byte[] { 1, 2, 3, 4 }));
	}

	private void assertRead(BufferedImage image, String merchantPart, LocalDate date, String amount, boolean merchant)
			throws Exception {
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		ImageIO.write(image, "png", bytes);
		ReceiptReadResponse read = service.read(bytes.toByteArray());
		assertEquals(date, read.getOccurredOn(), read.getText());
		assertEquals(0, new BigDecimal(amount).compareTo(read.getAmount()), read.getText());
		if (merchant) {
			assertTrue(fold(read.getMerchant()).contains(merchantPart), read.getText());
		}
	}

	private static BufferedImage scaleLongSide(BufferedImage src, int longSide) {
		double ratio = longSide / (double) Math.max(src.getWidth(), src.getHeight());
		int width = Math.max(1, (int) Math.round(src.getWidth() * ratio));
		int height = Math.max(1, (int) Math.round(src.getHeight() * ratio));
		BufferedImage out = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
		Graphics2D graphics = out.createGraphics();
		graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
		graphics.drawImage(src, 0, 0, width, height, null);
		graphics.dispose();
		return out;
	}

	private static BufferedImage flatten(BufferedImage src) {
		int width = src.getWidth();
		int height = src.getHeight();
		BufferedImage out = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
		for (int y = 0; y < height; y++) {
			for (int x = 0; x < width; x++) {
				int gray = (src.getRGB(x, y) >> 16) & 0xff;
				int dull = 110 + gray * 40 / 255;
				out.setRGB(x, y, (dull << 16) | (dull << 8) | dull);
			}
		}
		return out;
	}

	private static BufferedImage draw(List<String> lines) {
		int width = 900;
		int height = 80 + lines.size() * 52;
		BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
		Graphics2D graphics = image.createGraphics();
		graphics.setColor(Color.WHITE);
		graphics.fillRect(0, 0, width, height);
		graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		graphics.setColor(Color.BLACK);
		graphics.setFont(new Font(Font.MONOSPACED, Font.BOLD, 32));
		int y = 64;
		for (String line : lines) {
			graphics.drawString(line, 36, y);
			y += 52;
		}
		graphics.dispose();
		return image;
	}

	private static BufferedImage degrade(BufferedImage src) {
		BufferedImage tilted = rotate(src, 2.4);
		int width = tilted.getWidth();
		int height = tilted.getHeight();
		int smallWidth = Math.max(1, (int) (width * 0.7));
		int smallHeight = Math.max(1, (int) (height * 0.7));
		BufferedImage small = new BufferedImage(smallWidth, smallHeight, BufferedImage.TYPE_INT_RGB);
		Graphics2D down = small.createGraphics();
		down.drawImage(tilted, 0, 0, smallWidth, smallHeight, null);
		down.dispose();
		BufferedImage back = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
		Graphics2D up = back.createGraphics();
		up.drawImage(small, 0, 0, width, height, null);
		up.dispose();
		Random random = new Random(8);
		BufferedImage noisy = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
		for (int y = 0; y < height; y++) {
			int shade = 18 * y / height;
			for (int x = 0; x < width; x++) {
				int gray = (back.getRGB(x, y) >> 16) & 0xff;
				int dull = 78 + shade + (gray * 100 / 255);
				if (random.nextInt(100) < 4) {
					dull = random.nextBoolean() ? 50 : 200;
				} else {
					dull = Math.max(0, Math.min(255, dull + random.nextInt(25) - 12));
				}
				noisy.setRGB(x, y, (dull << 16) | (dull << 8) | dull);
			}
		}
		return blur(noisy);
	}

	private static BufferedImage rotate(BufferedImage src, double degrees) {
		double angle = Math.toRadians(degrees);
		int width = src.getWidth();
		int height = src.getHeight();
		double sin = Math.abs(Math.sin(angle));
		double cos = Math.abs(Math.cos(angle));
		int nextWidth = (int) Math.floor(width * cos + height * sin);
		int nextHeight = (int) Math.floor(height * cos + width * sin);
		BufferedImage out = new BufferedImage(nextWidth, nextHeight, BufferedImage.TYPE_INT_RGB);
		Graphics2D graphics = out.createGraphics();
		graphics.setColor(new Color(168, 168, 168));
		graphics.fillRect(0, 0, nextWidth, nextHeight);
		graphics.translate(nextWidth / 2.0, nextHeight / 2.0);
		graphics.rotate(angle);
		graphics.translate(-width / 2.0, -height / 2.0);
		graphics.drawImage(src, 0, 0, null);
		graphics.dispose();
		return out;
	}

	private static BufferedImage blur(BufferedImage src) {
		int width = src.getWidth();
		int height = src.getHeight();
		BufferedImage out = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
		for (int y = 0; y < height; y++) {
			for (int x = 0; x < width; x++) {
				int sum = 0;
				int count = 0;
				for (int dy = -1; dy <= 1; dy++) {
					int yy = Math.max(0, Math.min(height - 1, y + dy));
					for (int dx = -1; dx <= 1; dx++) {
						int xx = Math.max(0, Math.min(width - 1, x + dx));
						sum += (src.getRGB(xx, yy) >> 16) & 0xff;
						count++;
					}
				}
				int value = sum / count;
				out.setRGB(x, y, (value << 16) | (value << 8) | value);
			}
		}
		return out;
	}

	private static String fold(String text) {
		return text.toUpperCase(Locale.forLanguageTag("tr")).replace('İ', 'I');
	}

}
