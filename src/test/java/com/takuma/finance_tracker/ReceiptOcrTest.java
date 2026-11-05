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
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.zip.CRC32;
import java.util.zip.Deflater;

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
				"MIGROS", LocalDate.of(2026, 10, 8), "57.50");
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
				"OPET", LocalDate.of(2026, 10, 8), "1457.00");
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
				"SHELL", LocalDate.of(2026, 10, 7), "890.75");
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
		assertRead(scaleLongSide(market, 3200), "MIGROS", LocalDate.of(2026, 10, 8), "57.50");
	}

	@Test
	void flatMarketContrastIsLifted() throws Exception {
		BufferedImage market = draw(List.of(
				"MIGROS TICARET A.S.",
				"08.10.2026  19:05",
				"TOPLAM                   57,50"));
		assertRead(flatten(market), "MIGROS", LocalDate.of(2026, 10, 8), "57.50");
	}

	@Test
	void rejectsEmptyFile() {
		assertThrows(InvalidRequestException.class, () -> service.read(new byte[0]));
		assertThrows(InvalidRequestException.class, () -> service.read(new byte[] { 1, 2, 3, 4 }));
	}

	@Test
	void rejectsHugeImageBeforeDecoding() throws Exception {
		byte[] png = tinyRgbaPng(20_000, 20_000);
		assertTrue(png.length < 1024);
		assertThrows(InvalidRequestException.class, () -> service.read(png));
	}

	private static byte[] tinyRgbaPng(int width, int height) throws Exception {
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		bytes.write(new byte[] { (byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1a, '\n' });
		ByteBuffer ihdr = ByteBuffer.allocate(13).putInt(width).putInt(height)
				.put((byte) 8).put((byte) 6).put((byte) 0).put((byte) 0).put((byte) 0);
		writeChunk(bytes, "IHDR", ihdr.array());
		Deflater deflater = new Deflater();
		deflater.setInput(new byte[1 + width * 4]);
		deflater.finish();
		byte[] compressed = new byte[1024];
		int length = deflater.deflate(compressed);
		deflater.end();
		writeChunk(bytes, "IDAT", Arrays.copyOf(compressed, length));
		writeChunk(bytes, "IEND", new byte[0]);
		return bytes.toByteArray();
	}

	private static void writeChunk(ByteArrayOutputStream out, String type, byte[] data) throws Exception {
		byte[] typeBytes = type.getBytes(StandardCharsets.US_ASCII);
		CRC32 crc = new CRC32();
		crc.update(typeBytes);
		crc.update(data);
		out.write(ByteBuffer.allocate(4).putInt(data.length).array());
		out.write(typeBytes);
		out.write(data);
		out.write(ByteBuffer.allocate(4).putInt((int) crc.getValue()).array());
	}

	private void assertRead(BufferedImage image, String merchantPart, LocalDate date, String amount) throws Exception {
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		ImageIO.write(image, "png", bytes);
		ReceiptReadResponse read = service.read(bytes.toByteArray());
		assertEquals(date, read.getOccurredOn(), read.getText());
		assertEquals(0, new BigDecimal(amount).compareTo(read.getAmount()), read.getText());
		assertTrue(fold(read.getMerchant()).contains(merchantPart), read.getText());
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

	private static String fold(String text) {
		return text.toUpperCase(Locale.forLanguageTag("tr")).replace('İ', 'I');
	}

}
