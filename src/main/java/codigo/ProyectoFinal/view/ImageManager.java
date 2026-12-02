package codigo.ProyectoFinal.view;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import javax.imageio.ImageIO;
import javax.swing.ImageIcon;

public class ImageManager {

    private static final int ANCHO_THUMB = 132;
    private static final int ALTO_THUMB = 96;

    private static final Map<String, String> map = new HashMap<>();
    private static final Map<String, ImageIcon> cache = new ConcurrentHashMap<>();

    /*
     * Hashmap: Funciona como una tabla de traducción.
     * Guarda pares de datos de tipo clave-valor, donde la clave es el nombre exacto del
     * producto tal cual viene de la base de datos (ej: "Jugo de naranja") y el valor es el
     * nombre del archivo físico guardado en el disco (ej: "jugodenaranja.jpg").
     */
    static {
        map.put("Hamburguesa de pollo", "hamburguesadePollo.jpg");
        map.put("Pollo Rostizado Entero", "PolloEntero.png");
        map.put("Medio Pollo Rostizado", "MedioPollo.jpg");
        map.put("Paquete Familiar", "paquetefamiliar.png");
        map.put("Paquete Fiesta Pollo", "PaqueteFiestaPollo.png");
        map.put("Alitas (6 pzs)", "alitas.png");
        map.put("Popcorn", "Popcorn.png");
        map.put("Paquete Pareja", "PaquetePareja.png");
        map.put("Paquete Mundial", "PaqueteMundial.png");
        map.put("CrujiPollo (8 pzs)", "CrujiPollo.jpg");
        map.put("Nuggets", "Nuggets.png");
        map.put("Papas a la Francesa", "papas.png");
        map.put("Tiras de pollo", "TirasPollo.png");
        map.put("Agua de Horchata Grande", "AguaHorchata.png");
        map.put("Malteadas", "Malteada.jpg");
        map.put("Refresco", "Refresco600ml.png");
        map.put("Refresco de refill", "RefrescoRefill.png");
        map.put("Jugo de naranja", "jugodenaranja.jpg");
    }

    /**
     * Carga la imagen de forma síncrona con ImageIO, la cachea en memoria y la
     * escala manteniendo su proporción dentro de un lienzo simétrico redondeado.
     */
    public static ImageIcon getIcono(String nombreProducto) {
        if (nombreProducto == null) {
            return crearPlaceholder();
        }
        return cache.computeIfAbsent(nombreProducto, ImageManager::cargarYEscalar);
    }

    private static ImageIcon cargarYEscalar(String nombreProducto) {
        String fileName = map.getOrDefault(nombreProducto, "default.png");
        try {
            URL imgUrl = ImageManager.class.getResource("/images/" + fileName);
            if (imgUrl != null) {
                BufferedImage original = ImageIO.read(imgUrl);
                if (original != null) {
                    return new ImageIcon(renderizarMiniatura(original));
                }
            }
        } catch (Exception e) {
            System.err.println("No se pudo cargar la imagen: " + fileName);
        }
        return crearPlaceholder();
    }

    private static BufferedImage renderizarMiniatura(BufferedImage src) {
        BufferedImage canvas = new BufferedImage(ANCHO_THUMB, ALTO_THUMB, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = canvas.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

        // Fondo uniforme con esquinas redondeadas para que todas las tarjetas se vean simétricas
        RoundRectangle2D clip = new RoundRectangle2D.Float(0, 0, ANCHO_THUMB, ALTO_THUMB, 14, 14);
        g2.setClip(clip);
        g2.setColor(new Color(45, 45, 45));
        g2.fillRect(0, 0, ANCHO_THUMB, ALTO_THUMB);

        double escala = Math.min((double) (ANCHO_THUMB - 8) / src.getWidth(),
                                 (double) (ALTO_THUMB - 8) / src.getHeight());
        int w = Math.max(1, (int) Math.round(src.getWidth() * escala));
        int h = Math.max(1, (int) Math.round(src.getHeight() * escala));
        int x = (ANCHO_THUMB - w) / 2;
        int y = (ALTO_THUMB - h) / 2;

        g2.drawImage(src, x, y, w, h, null);
        g2.dispose();
        return canvas;
    }

    private static ImageIcon crearPlaceholder() {
        BufferedImage placeholder = new BufferedImage(ANCHO_THUMB, ALTO_THUMB, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = placeholder.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(new Color(45, 45, 45));
        g2.fillRoundRect(0, 0, ANCHO_THUMB, ALTO_THUMB, 14, 14);
        g2.dispose();
        return new ImageIcon(placeholder);
    }
}
