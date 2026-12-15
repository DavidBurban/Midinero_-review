package co.registro.movimientos;

import android.content.ContentResolver;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.pdf.PdfRenderer;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import com.googlecode.tesseract.android.TessBaseAPI;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

final class ComprobantesLocales {
    private static final int LADO_MAXIMO = 2048;

    private ComprobantesLocales() {}

    static Bitmap abrir(Context contexto, Uri uri, String mime) throws IOException {
        if (!ContentResolver.SCHEME_CONTENT.equals(uri.getScheme())) throw new IOException("Origen de archivo inválido");
        ContentResolver archivos = contexto.getContentResolver();
        if ("application/pdf".equals(mime)) return primeraPagina(archivos, uri);
        BitmapFactory.Options opciones = new BitmapFactory.Options();
        opciones.inJustDecodeBounds = true;
        try (InputStream entrada = abrirImagen(archivos, uri)) {
            BitmapFactory.decodeStream(entrada, null, opciones);
        }
        if (opciones.outWidth <= 0 || opciones.outHeight <= 0) throw new IOException("Imagen inválida");
        opciones.inJustDecodeBounds = false;
        opciones.inSampleSize = 1;
        while (Math.max(opciones.outWidth, opciones.outHeight) / opciones.inSampleSize > LADO_MAXIMO) {
            opciones.inSampleSize *= 2;
        }
        Bitmap foto;
        try (InputStream entrada = abrirImagen(archivos, uri)) {
            foto = BitmapFactory.decodeStream(entrada, null, opciones);
        }
        if (foto == null) throw new IOException("Imagen inválida");
        try (InputStream entrada = abrirImagen(archivos, uri)) {
            ExifInterface exif = new ExifInterface(entrada);
            int orientacion = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            Matrix giro = orientacionExif(orientacion);
            if (!giro.isIdentity()) {
                Bitmap orientada = Bitmap.createBitmap(foto, 0, 0, foto.getWidth(), foto.getHeight(), giro, true);
                if (orientada != foto) foto.recycle();
                return orientada;
            }
        } catch (IOException ignorado) {
            // Capturas y algunos formatos no tienen metadatos EXIF.
        }
        return foto;
    }

    private static Matrix orientacionExif(int orientacion) {
        Matrix giro = new Matrix();
        switch (orientacion) {
            case ExifInterface.ORIENTATION_FLIP_HORIZONTAL:
                giro.setScale(-1, 1);
                break;
            case ExifInterface.ORIENTATION_ROTATE_180:
                giro.setRotate(180);
                break;
            case ExifInterface.ORIENTATION_FLIP_VERTICAL:
                giro.setScale(1, -1);
                break;
            case ExifInterface.ORIENTATION_TRANSPOSE:
                giro.setScale(-1, 1);
                giro.postRotate(270);
                break;
            case ExifInterface.ORIENTATION_ROTATE_90:
                giro.setRotate(90);
                break;
            case ExifInterface.ORIENTATION_TRANSVERSE:
                giro.setScale(-1, 1);
                giro.postRotate(90);
                break;
            case ExifInterface.ORIENTATION_ROTATE_270:
                giro.setRotate(270);
                break;
            default:
                break;
        }
        return giro;
    }

    private static InputStream abrirImagen(ContentResolver archivos, Uri uri) throws IOException {
        InputStream entrada = archivos.openInputStream(uri);
        if (entrada == null) throw new IOException("Archivo no disponible");
        return entrada;
    }

    private static Bitmap primeraPagina(ContentResolver archivos, Uri uri) throws IOException {
        ParcelFileDescriptor archivo = archivos.openFileDescriptor(uri, "r");
        if (archivo == null) throw new IOException("PDF no disponible");
        PdfRenderer visor;
        try {
            visor = new PdfRenderer(archivo);
        } catch (IOException | RuntimeException error) {
            archivo.close();
            throw error;
        }
        try (PdfRenderer pdf = visor) {
            if (pdf.getPageCount() == 0) throw new IOException("PDF vacío");
            try (PdfRenderer.Page pagina = pdf.openPage(0)) {
                double escala = (double) LADO_MAXIMO / Math.max(pagina.getWidth(), pagina.getHeight());
                Bitmap hoja = Bitmap.createBitmap(Math.max(1, (int) (pagina.getWidth() * escala)),
                    Math.max(1, (int) (pagina.getHeight() * escala)), Bitmap.Config.ARGB_8888);
                hoja.eraseColor(Color.WHITE);
                try {
                    pagina.render(hoja, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
                    return hoja;
                } catch (RuntimeException error) {
                    hoja.recycle();
                    throw error;
                }
            }
        }
    }

    private static synchronized File modelo(Context contexto) throws IOException {
        File base = new File(contexto.getFilesDir(), "ocr");
        File carpeta = new File(base, "tessdata");
        if (!carpeta.isDirectory() && !carpeta.mkdirs()) throw new IOException("Carpeta OCR no disponible");
        File modelo = new File(carpeta, "spa.traineddata");
        if (!modelo.isFile()) {
            File temporal = File.createTempFile("idioma-", ".tmp", carpeta);
            try {
                try (InputStream entrada = contexto.getAssets().open("ocr/spa.traineddata");
                     FileOutputStream salida = new FileOutputStream(temporal)) {
                    byte[] buffer = new byte[16384];
                    int leidos;
                    while ((leidos = entrada.read(buffer)) != -1) salida.write(buffer, 0, leidos);
                    salida.getFD().sync();
                }
                if (!temporal.renameTo(modelo)) throw new IOException("No se pudo preparar el idioma");
            } finally {
                if (temporal.exists()) temporal.delete();
            }
        }
        return base;
    }

    static String leer(Context contexto, Bitmap foto) throws IOException {
        File datos = modelo(contexto);
        TessBaseAPI motor = new TessBaseAPI();
        try {
            if (!motor.init(datos.getAbsolutePath(), "spa")) throw new IOException("OCR no disponible");
            motor.setPageSegMode(TessBaseAPI.PageSegMode.PSM_AUTO);
            motor.setImage(foto);
            String resultado = motor.getUTF8Text();
            return resultado == null ? "" : resultado.trim();
        } finally {
            motor.recycle();
        }
    }
}
