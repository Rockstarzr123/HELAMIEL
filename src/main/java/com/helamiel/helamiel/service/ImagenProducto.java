package com.helamiel.helamiel.service;

import org.springframework.web.multipart.MultipartFile;
import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.Set;

public final class ImagenProducto {
    private ImagenProducto() {}

    // Limitar el consumo de memoria en el servidor y descartar metadatos al recodificar.
    public static synchronized byte[] procesar(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) return null;
        if (file.getSize() > 5 * 1024 * 1024) throw new IOException();
        try (var stream = file.getInputStream(); var input = ImageIO.createImageInputStream(stream)) {
            var readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) throw new IOException();
            var reader = readers.next();
            try {
                reader.setInput(input);
                if (!Set.of("JPEG", "PNG").contains(reader.getFormatName().toUpperCase(java.util.Locale.ROOT)))
                    throw new IOException();
                int w = reader.getWidth(0), h = reader.getHeight(0);
                if (w < 1 || h < 1 || w > 8192 || h > 8192 || (long) w*h > 20000000) throw new IOException();
                var params = reader.getDefaultReadParam();
                int step = Math.max(1, Math.max(w,h) / 1000);
                params.setSourceSubsampling(step,step,0,0);
                var source = reader.read(0, params);
                double scale = Math.min(1.0, 900.0 / Math.max(w,h));
                var image = new BufferedImage(Math.max(1,(int)(w*scale)), Math.max(1,(int)(h*scale)), BufferedImage.TYPE_INT_RGB);
                var graphics = image.createGraphics();
                try {
                    graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                    graphics.drawImage(source, 0, 0, image.getWidth(), image.getHeight(), Color.WHITE, null);
                } finally { graphics.dispose(); }
                var out = new ByteArrayOutputStream();
                if (!ImageIO.write(image, "jpg", out)) throw new IOException();
                return out.toByteArray();
            } finally { reader.dispose(); }
        }
    }
}
