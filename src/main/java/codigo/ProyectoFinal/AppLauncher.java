package codigo.ProyectoFinal;

import codigo.ProyectoFinal.server.MainServer;
import codigo.ProyectoFinal.view.AdminView;
import codigo.ProyectoFinal.view.CocinaView;
import codigo.ProyectoFinal.view.KioscoView;

/**
 * Lanzador opcional para iniciar el servidor y las tres terminales
 * (Cocina, Admin y Kiosco) con un solo clic para pruebas o demostraciones.
 */
public class AppLauncher {

    public static void main(String[] args) {
        Thread serverThread = new Thread(() -> MainServer.main(new String[0]), "MainServer-Thread");
        serverThread.setDaemon(true);
        serverThread.start();

        try {
            Thread.sleep(600);
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
        }

        CocinaView.main(new String[0]);
        AdminView.main(new String[0]);
        KioscoView.main(new String[0]);
    }
}
