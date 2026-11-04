package com.sistemapdv.backend.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.Transformation;
import com.cloudinary.utils.ObjectUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;

@Service
public class CloudinaryService {

    private final Cloudinary cloudinary;
    private final long maxBytes;
    private final int maxDimension;
    private final long maxPixels;

    public CloudinaryService(
            Cloudinary cloudinary,
            @Value("${app.imagen.max-bytes:10485760}") long maxBytes,
            @Value("${app.imagen.max-dimension:6000}") int maxDimension,
            @Value("${app.imagen.max-pixels:40000000}") long maxPixels) {
        this.cloudinary = cloudinary;
        this.maxBytes = maxBytes;
        this.maxDimension = maxDimension;
        this.maxPixels = maxPixels;
    }

    private void validarImagen(MultipartFile file) {

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("La imagen del producto es obligatoria");
        }

        if (file.getSize() > maxBytes) {
            throw new IllegalArgumentException(
                    "La imagen no puede superar los " + (maxBytes / (1024 * 1024)) + " MB");
        }

        try (InputStream is = file.getInputStream();
             ImageInputStream iis = ImageIO.createImageInputStream(is)) {

            if (iis == null) {
                throw new IllegalArgumentException("No se pudo leer la imagen");
            }

            Iterator<ImageReader> readers = ImageIO.getImageReaders(iis);

            if (!readers.hasNext()) {
                throw new IllegalArgumentException("El archivo no es una imagen válida");
            }

            ImageReader reader = readers.next();

            try {
                // Solo lee el header: no decodifica la imagen completa en memoria
                reader.setInput(iis, true, true);

                String formato = reader.getFormatName().toLowerCase(Locale.ROOT);

                if (!formato.equals("jpeg") && !formato.equals("png")) {
                    throw new IllegalArgumentException("La imagen debe ser JPG o PNG");
                }

                int ancho = reader.getWidth(0);
                int alto = reader.getHeight(0);

                if (ancho > maxDimension || alto > maxDimension) {
                    throw new IllegalArgumentException(
                            "La imagen no puede superar los " + maxDimension + " px por lado");
                }

                if ((long) ancho * alto > maxPixels) {
                    throw new IllegalArgumentException(
                            "La imagen tiene demasiados píxeles (" + ancho + "x" + alto + ")");
                }

            } finally {
                reader.dispose();
            }

        } catch (IOException e) {
            throw new IllegalArgumentException("No se pudo validar la imagen", e);
        }
    }

    public String subirImagen(MultipartFile file) {

        validarImagen(file);

        try {
            Map result = cloudinary.uploader().upload(
                    file.getBytes(),
                    ObjectUtils.asMap(
                            "folder", "Romi-Insumos/productos",
                            "resource_type", "image"
                    )
            );

            String publicId = String.valueOf(result.get("public_id"));

            // Se guarda la URL con transformación de entrega, no el original:
            // limita el ancho a 800 px y deja que Cloudinary elija el mejor
            // formato (WebP/AVIF) y la mejor calidad según el dispositivo.
            return cloudinary.url()
                    .transformation(new Transformation()
                            .crop("limit")
                            .width(800)
                            .quality("auto")
                            .fetchFormat("auto"))
                    .secure(true)
                    .generate(publicId);

        } catch (IOException e) {
            throw new RuntimeException("No se pudo subir la imagen a Cloudinary", e);
        }
    }
}
