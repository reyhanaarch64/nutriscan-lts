package com.nutriscan.beta.util;

import android.content.Context;
import android.util.Base64;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;

// tanggung jawab: nyimpen gambar (yg base64-nya udah dikompres di sisi js pake
// canvas) ke folder internal app. resize/compress gambar SEKARANG dikerjain di
// js (assets/js/scan.js) sebelum sampe ke sini, jadi kelas ini disederhanain
// jadi cuma "tulis base64 -> file jpg" doang, gak perlu decode Bitmap/Uri lagi.
public class ImageFileUtils {

    public static File createImageFile(Context context) throws IOException {
        File dir = new File(context.getFilesDir(), "scanned_images");
        if (!dir.exists()) {
            dir.mkdirs();
        }
        String fileName = "food_" + System.currentTimeMillis() + ".jpg";
        return new File(dir, fileName);
    }

    // base64Jpeg tanpa prefix "data:image/...;base64,"
    public static File saveBase64AsJpeg(Context context, String base64Jpeg) throws IOException {
        File target = createImageFile(context);
        byte[] bytes = Base64.decode(base64Jpeg, Base64.DEFAULT);
        OutputStream out = new FileOutputStream(target);
        try {
            out.write(bytes);
            out.flush();
        } finally {
            out.close();
        }
        return target;
    }
}
