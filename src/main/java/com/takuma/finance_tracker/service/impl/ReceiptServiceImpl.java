package com.takuma.finance_tracker.service.impl;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Iterator;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.takuma.finance_tracker.dto.ReceiptReadResponse;
import com.takuma.finance_tracker.exception.InvalidRequestException;
import com.takuma.finance_tracker.exception.ReceiptReaderUnavailableException;
import com.takuma.finance_tracker.service.ReceiptService;
import com.takuma.finance_tracker.service.support.CurrentUserProvider;
import com.takuma.finance_tracker.service.support.ReceiptText;

import net.sourceforge.tess4j.Tesseract;
import net.sourceforge.tess4j.TesseractException;

@Service
public class ReceiptServiceImpl implements ReceiptService {

	private static final Logger log = LoggerFactory.getLogger(ReceiptServiceImpl.class);

	private static final int MAX_BYTES = 8 * 1024 * 1024;
	private static final long MAX_PIXELS = 40_000_000L;
	private static final int MAX_SIDE = 2000;
	private static final int TARGET_SIDE = 1600;
	private static final int MIN_CONTRAST = 48;

	private final CurrentUserProvider currentUserProvider;
	private final Object engineLock = new Object();
	private Tesseract tesseract;

	public ReceiptServiceImpl(CurrentUserProvider currentUserProvider) {
		this.currentUserProvider = currentUserProvider;
	}

	@Override
	public ReceiptReadResponse read(byte[] image) {
		currentUserProvider.userId();
		if (image == null || image.length == 0 || image.length > MAX_BYTES) {
			throw new InvalidRequestException();
		}
		BufferedImage buffered = decode(image);
		String text;
		synchronized (engineLock) {
			try {
				text = engine().doOCR(prepare(buffered));
			} catch (TesseractException exception) {
				throw new InvalidRequestException();
			} catch (LinkageError | IllegalStateException unavailable) {
				log.error("Tesseract is not available", unavailable);
				throw new ReceiptReaderUnavailableException();
			}
		}
		return ReceiptText.parse(text == null ? "" : text);
	}

	private BufferedImage decode(byte[] image) {
		try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(image))) {
			Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
			if (!readers.hasNext()) {
				throw new InvalidRequestException();
			}
			ImageReader reader = readers.next();
			try {
				reader.setInput(input, true, true);
				long width = reader.getWidth(0);
				long height = reader.getHeight(0);
				if (width < 20 || height < 20 || width * height > MAX_PIXELS) {
					throw new InvalidRequestException();
				}
				return reader.read(0);
			}
			finally {
				reader.dispose();
			}
		} catch (IOException exception) {
			throw new InvalidRequestException();
		}
	}

	private Tesseract engine() {
		if (tesseract != null) {
			return tesseract;
		}
		Tesseract created = new Tesseract();
		created.setDatapath(tessdata().toString());
		created.setLanguage("tur+eng");
		created.setOcrEngineMode(1);
		created.setPageSegMode(11);
		created.setVariable("user_defined_dpi", "300");
		tesseract = created;
		return created;
	}

	private Path tessdata() {
		try {
			Path dir = Path.of(System.getProperty("java.io.tmpdir"), "finance-tracker-tessdata");
			Files.createDirectories(dir);
			copy("eng.traineddata", dir.resolve("eng.traineddata"));
			copy("tur.traineddata", dir.resolve("tur.traineddata"));
			return dir;
		} catch (IOException exception) {
			throw new IllegalStateException("Tessdata missing", exception);
		}
	}

	private void copy(String name, Path target) throws IOException {
		if (Files.exists(target) && Files.size(target) > 0) {
			return;
		}
		try (InputStream input = getClass().getResourceAsStream("/tessdata/" + name)) {
			if (input == null) {
				throw new IOException(name);
			}
			Files.copy(input, target);
		}
	}

	private BufferedImage prepare(BufferedImage src) {
		BufferedImage fitted = fitLongSide(src);
		BufferedImage gray = toGray(fitted);
		int[] hist = histogram(gray);
		int pixels = gray.getWidth() * gray.getHeight();
		int low = percentile(hist, pixels, 0.01);
		int high = percentile(hist, pixels, 0.90);
		if (high - low >= MIN_CONTRAST) {
			return fitted;
		}
		return stretch(gray, low, high);
	}

	private BufferedImage fitLongSide(BufferedImage src) {
		int longSide = Math.max(src.getWidth(), src.getHeight());
		if (longSide <= MAX_SIDE) {
			return src;
		}
		return scale(src, TARGET_SIDE / (double) longSide);
	}

	private BufferedImage scale(BufferedImage src, double ratio) {
		int width = Math.max(1, (int) Math.round(src.getWidth() * ratio));
		int height = Math.max(1, (int) Math.round(src.getHeight() * ratio));
		BufferedImage scaled = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
		Graphics2D graphics = scaled.createGraphics();
		graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
		graphics.drawImage(src, 0, 0, width, height, null);
		graphics.dispose();
		return scaled;
	}

	private BufferedImage toGray(BufferedImage src) {
		BufferedImage gray = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_BYTE_GRAY);
		Graphics2D graphics = gray.createGraphics();
		graphics.drawImage(src, 0, 0, null);
		graphics.dispose();
		return gray;
	}

	private int[] histogram(BufferedImage gray) {
		int[] hist = new int[256];
		int width = gray.getWidth();
		int height = gray.getHeight();
		for (int y = 0; y < height; y++) {
			for (int x = 0; x < width; x++) {
				hist[gray.getRaster().getSample(x, y, 0)]++;
			}
		}
		return hist;
	}

	private int percentile(int[] hist, int total, double ratio) {
		int need = (int) (total * ratio);
		int seen = 0;
		for (int i = 0; i < hist.length; i++) {
			seen += hist[i];
			if (seen >= need) {
				return i;
			}
		}
		return 255;
	}

	private BufferedImage stretch(BufferedImage gray, int low, int high) {
		int span = Math.max(1, high - low);
		int width = gray.getWidth();
		int height = gray.getHeight();
		BufferedImage out = new BufferedImage(width, height, BufferedImage.TYPE_BYTE_GRAY);
		for (int y = 0; y < height; y++) {
			for (int x = 0; x < width; x++) {
				int value = gray.getRaster().getSample(x, y, 0);
				int lifted = (value - low) * 255 / span;
				if (lifted < 0) {
					lifted = 0;
				}
				if (lifted > 255) {
					lifted = 255;
				}
				out.getRaster().setSample(x, y, 0, lifted);
			}
		}
		return out;
	}

}
