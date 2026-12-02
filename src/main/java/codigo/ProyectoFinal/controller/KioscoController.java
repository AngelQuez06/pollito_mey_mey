package codigo.ProyectoFinal.controller;

import java.io.File;
import java.io.FileWriter;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

import codigo.ProyectoFinal.model.DetalleOrden;
import codigo.ProyectoFinal.model.Orden;
import codigo.ProyectoFinal.model.Producto;
import codigo.ProyectoFinal.view.KioscoView;

/**
 * Controlador de Kiosco: Maneja la lógica de red TCP/IP y generación de archivos.
 */
public class KioscoController {

	private Socket conexion;
	private ObjectOutputStream out;
	private ObjectInputStream in;
	private KioscoView vista;

	public KioscoController(KioscoView vista) {
		this.vista = vista;
	}

	/**
	 * Abre la comunicación con el servidor central en el puerto 40103.
	 */
	public synchronized boolean conectar() {
		cerrarConexion();
		try {
			this.conexion = new Socket("localhost", 40103);
			this.out = new ObjectOutputStream(conexion.getOutputStream());
			this.in = new ObjectInputStream(conexion.getInputStream());
			SwingUtilities.invokeLater(() -> vista.actualizarEstado("¡Bienvenido a Pollito Mey Mey!"));
			return true;
		} catch (Exception e) {
			cerrarConexion();
			SwingUtilities.invokeLater(() -> vista.actualizarEstadoError("Sin conexión con el servidor."));
			return false;
		}
	}

	private synchronized void cerrarConexion() {
		try {
			if (in != null) in.close();
		} catch (Exception ignored) {}
		try {
			if (out != null) out.close();
		} catch (Exception ignored) {}
		try {
			if (conexion != null) conexion.close();
		} catch (Exception ignored) {}
		in = null;
		out = null;
		conexion = null;
	}

	private synchronized boolean reconectar() {
		return conectar();
	}

	private boolean conexionActiva() {
		return conexion != null && !conexion.isClosed() && conexion.isConnected() && out != null && in != null;
	}

	private String traducirErrorRed(Exception e) {
		String msg = e.getMessage();
		if (msg == null) {
			return "Se perdió la comunicación con el servidor.";
		}
		String lower = msg.toLowerCase();
		if (lower.contains("connection reset") || lower.contains("broken pipe")) {
			return "El servidor cerró o reinició la conexión.";
		}
		if (lower.contains("connection refused")) {
			return "No se encontró el servidor encendido en el puerto 40103.";
		}
		if (lower.contains("timed out")) {
			return "Tiempo de espera agotado al comunicar con el servidor.";
		}
		return "Error de comunicación con el servidor.";
	}

	/**
	 * Solicita el menú completo de productos al servidor (con reconexión automática).
	 */
	@SuppressWarnings("unchecked")
	public synchronized List<Producto> pedirMenu() {
		if (!conexionActiva() && !reconectar()) {
			SwingUtilities.invokeLater(() -> vista.actualizarEstadoError("No hay conexión con el servidor para cargar el menú."));
			return null;
		}
		for (int intento = 0; intento < 2; intento++) {
			try {
				out.writeObject("SOLICITAR_MENU");
				out.flush();
				return (List<Producto>) in.readObject();
			} catch (Exception e) {
				cerrarConexion();
				if (intento == 0 && reconectar()) {
					continue;
				}
				SwingUtilities.invokeLater(() -> vista.actualizarEstadoError("Error al cargar menú: " + traducirErrorRed(e)));
				return null;
			}
		}
		return null;
	}

	/**
	 * Envía la orden al servidor, genera el ticket físico .txt y devuelve el folio asignado.
	 * Si la conexión se perdió (por reinicio del servidor), intenta reconectar automáticamente una vez.
	 */
	public synchronized int enviarOrden(Orden orden) {
		if (orden == null || orden.getItems().isEmpty()) {
			return -1;
		}
		if (!conexionActiva() && !reconectar()) {
			SwingUtilities.invokeLater(() -> {
				vista.actualizarEstadoError("Sin conexión con el servidor. Verifica que MainServer esté encendido.");
				JOptionPane.showMessageDialog(null,
						"No hay conexión con el servidor. Tu carrito se conservó.",
						"Error de conexión", JOptionPane.ERROR_MESSAGE);
			});
			return -1;
		}

		for (int intento = 0; intento < 2; intento++) {
			try {
				out.writeObject(orden);
				out.flush();
				Object obj = in.readObject();
				if (!(obj instanceof String)) {
					return -1;
				}
				String respuesta = (String) obj;

				if (!respuesta.contains("#")) {
					SwingUtilities.invokeLater(() -> {
						vista.actualizarEstadoError(respuesta);
						JOptionPane.showMessageDialog(null, respuesta,
								"No se pudo procesar la orden", JOptionPane.ERROR_MESSAGE);
					});
					return -1;
				}

				String[] partes = respuesta.split("#", 2);
				int folio;
				try {
					folio = Integer.parseInt(partes[1].trim());
				} catch (NumberFormatException nfe) {
					SwingUtilities.invokeLater(() -> {
						vista.actualizarEstadoError("Respuesta inesperada del servidor: " + respuesta);
						JOptionPane.showMessageDialog(null, "No se pudo leer el folio asignado: " + respuesta,
								"Error de formato", JOptionPane.ERROR_MESSAGE);
					});
					return -1;
				}
				generarTicket(folio, orden);

				SwingUtilities.invokeLater(() -> {
					vista.mostrarTicketDigital(respuesta, "¡Orden Confirmada!");
					vista.actualizarEstado(respuesta);
				});
				return folio;
			} catch (Exception e) {
				cerrarConexion();
				if (intento == 0 && reconectar()) {
					continue;
				}
				String detalleEs = traducirErrorRed(e);
				SwingUtilities.invokeLater(() -> {
					vista.actualizarEstadoError("Error al enviar orden: " + detalleEs);
					JOptionPane.showMessageDialog(null,
							detalleEs + "\nTu carrito no se borró; puedes volver a intentarlo.",
							"Error de red", JOptionPane.ERROR_MESSAGE);
				});
				return -1;
			}
		}
		return -1;
	}

	/**
	 * Consulta el estado de un pedido por folio y devuelve la respuesta textual del servidor.
	 * Incluye reconexión automática si el servidor se reinició.
	 */
	public synchronized String consultarEstadoPedido(int id) {
		if (id <= 0) {
			return "Folio inválido. Ingresa un número mayor a 0.";
		}
		if (!conexionActiva() && !reconectar()) {
			SwingUtilities.invokeLater(() -> vista.actualizarEstadoError("Sin conexión con el servidor. Verifica que MainServer esté encendido."));
			return "Sin conexión con el servidor. Verifica que MainServer esté encendido.";
		}
		for (int intento = 0; intento < 2; intento++) {
			try {
				out.writeObject("RASTREAR:" + id);
				out.flush();
				Object res = in.readObject();
				if (res instanceof String) {
					return (String) res;
				}
				return "Respuesta inesperada del servidor.";
			} catch (Exception e) {
				cerrarConexion();
				if (intento == 0 && reconectar()) {
					continue;
				}
				String detalleEs = traducirErrorRed(e);
				SwingUtilities.invokeLater(() -> vista.actualizarEstadoError(detalleEs));
				return detalleEs;
			}
		}
		return "Error de comunicación con el servidor.";
	}

	/**
	 * Rastrea un pedido y muestra el resultado en un diálogo.
	 */
	public void rastrearPedido(int id) {
		String res = consultarEstadoPedido(id);
		vista.mostrarTicketDigital(res, "Estado de la Orden");
	}

	/**
	 * Genera el comprobante físico .txt en la carpeta tickets/.
	 */
	public void generarTicket(int folio, Orden orden) {
		File directorio = new File("tickets");
		if (!directorio.exists()) {
			directorio.mkdir();
		}

		String nombreArchivo = "tickets/Ticket_PollitoMeyMey_" + folio + ".txt";
		try (FileWriter writer = new FileWriter(nombreArchivo)) {
			writer.write("=========================================\n");
			writer.write("          POLLITO MEY MEY\n");
			writer.write("        Sucursal EagleCoders\n");
			writer.write("=========================================\n");
			writer.write("Folio de Orden: #" + folio + "\n");

			DateTimeFormatter dtf = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
			writer.write("Fecha: " + dtf.format(LocalDateTime.now()) + "\n");
			writer.write("-----------------------------------------\n");

			for (DetalleOrden detalle : orden.getItems()) {
				writer.write(detalle.getCantidad() + "x " + detalle.getProducto().getNombre()
						+ " ...... $" + String.format("%.2f", detalle.calcularSubtotal()) + "\n");
			}

			writer.write("-----------------------------------------\n");
			writer.write("TOTAL A PAGAR: $" + String.format("%.2f", orden.calcularTotal()) + "\n");
			writer.write("=========================================\n");
			writer.write("     ¡Gracias por tu preferencia!\n");
			writer.write(" Guarda este ticket para recoger tu orden\n");
			writer.write("=========================================\n");

			System.out.println("Ticket impreso digitalmente en: " + nombreArchivo);
		} catch (Exception e) {
			System.out.println("Error al imprimir el ticket: " + e.getMessage());
		}
	}
}
