package com.example.obuv.ui;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import javafx.scene.image.Image;

public final class Images {

    private static final String IMAGE_DIR = "/com/example/obuv/image/";
    private static final Map<String, Image> CACHE = new HashMap<>();

    private Images() {
    }

    public static Image logo() {
        return load(IMAGE_DIR + "logo.png", 256);
    }

    /** Изображение модели; при отсутствии записи или файла возвращается заглушка picture.png. */
    public static Image product(String imageName, double width) {
        if (imageName != null && !imageName.isBlank()) {
            Image image = load(IMAGE_DIR + "products/" + imageName, width);
            if (image != null && !image.isError()) {
                return image;
            }
        }
        return load(IMAGE_DIR + "picture.png", width);
    }

    private static Image load(String path, double width) {
        String key = path + "@" + width;
        if (CACHE.containsKey(key)) {
            return CACHE.get(key);
        }
        Image image = null;
        try (InputStream stream = Images.class.getResourceAsStream(path)) {
            if (stream != null) {
                image = new Image(stream, width, width, true, true);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        CACHE.put(key, image);
        return image;
    }
}
