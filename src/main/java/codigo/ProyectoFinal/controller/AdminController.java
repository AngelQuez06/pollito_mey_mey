package codigo.ProyectoFinal.controller;

import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import codigo.ProyectoFinal.view.AdminView;

/**
 * Controlador de Admin. Maneja las peticiones al servidor en hilos separados
 * para no bloquear la UI.
 */
public class AdminController {

	private AdminView vista;

	public AdminController(AdminView vista) {
		this.vista = vista;
	}
	
	/*  Metodo enviarComando: Es el "mensajero" del panel de administración. 
	 *  Cada vez que el administrador necesita pedirle algo al servidor (como "dame las ventas del día" o "haz el corte de caja"), 
	 *  este método abre el canal, lleva la pregunta, espera la respuesta y cierra la puerta al salir.
	 */
	private String enviarComando(String comando) {
		Socket conexion = null;
		ObjectOutputStream out = null;
		ObjectInputStream in = null;
		try {
			conexion = new Socket("localhost", 40103);
			out = new ObjectOutputStream(conexion.getOutputStream());
			in = new ObjectInputStream(conexion.getInputStream());
			out.writeObject(comando);
			out.flush();
			return (String) in.readObject();
		} catch (Exception e) {
			return "ERROR:" + e.getMessage();
		} finally {
			// Cierre de recursos
			try {
				if (in != null)
					in.close();
			} catch (Exception e) {}
			try {
				if (out != null)
					out.close();
			} catch (Exception e) {}
			try {
				if (conexion != null)
					conexion.close();
			} catch (Exception e) {}
		}
	}
	
	/* Método actualizarDashboard: Trae toda la info del servidor en segundo plano (hilo aparte) para que 
	 *  la pantalla no se congele, y luego actualiza los cuadritos del dashboard.
	 */
	public void actualizarDashboard() {
		new Thread(() -> {
			String corte = enviarComando("SOLICITAR_REPORTE");
			String estados = enviarComando("SOLICITAR_ESTADOS");
			String topProductos = enviarComando("SOLICITAR_TOP_PRODUCTOS");
			String recientes = enviarComando("SOLICITAR_RECIENTES");

			javax.swing.SwingUtilities.invokeLater(() -> {
				vista.actualizarCorte(corte);
				vista.actualizarEstados(estados);
				vista.actualizarTopProductos(topProductos);
				vista.actualizarPedidosRecientes(recientes);
			});
		}).start();
	}
}