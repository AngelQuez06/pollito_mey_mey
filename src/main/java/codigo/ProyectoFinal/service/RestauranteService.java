package codigo.ProyectoFinal.service;

import java.io.ObjectOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import codigo.ProyectoFinal.dao.ConexionDB;
import codigo.ProyectoFinal.model.Orden;
import codigo.ProyectoFinal.model.Producto;

/**
 * Patrón Facade: Interfaz unificada para acceder al subsistema de base de datos
 * y controlar la cocina virtual.
 */
public class RestauranteService {

	private ReporteService reportes;
	private List<Producto> menu;
	private List<ObjectOutputStream> monitoresCocina;
	private Map<Integer, Orden> ordenesActivas;

	public RestauranteService() {
		this.reportes = new ReporteService();
		this.menu = new ArrayList<>();
		this.monitoresCocina = new ArrayList<>();
		this.ordenesActivas = new ConcurrentHashMap<>();
		this.cargarMenu();
	}
	
	/*
	 * MÉTODO cargarMenu: Va al DAO (que es Singleton), extrae la lista de alimentos 
	 * de la base de datos SQLite y la guarda en la memoria del servidor para tenerla lista.
	 */
	public void cargarMenu() {
		this.menu = ConexionDB.getdbUnico().obtenerProductos();
	}
	
	
	/*
	 * MÉTODO registrarOrden: Recibe la orden del cliente, la guarda en la base de datos, 
	 * le asigna su número de Folio oficial y, si todo salió bien, activa el proceso automático 
	 * de la cocina virtual en un hilo independiente.
	 */
	public int registrarOrden(Orden orden) {
		if (orden == null || orden.getItems().isEmpty()) {
			return -1;
		}
		int folio = ConexionDB.getdbUnico().registrarOrden(orden);

		if (folio != -1) {
			orden.setId(folio);
			ordenesActivas.put(folio, orden);
			System.out.println("Pedido #" + folio + " registrado en BD.");
			notificarMonitores("PENDIENTE:" + folio);
			iniciarProcesoCocina(orden);
		}
		return folio;
	}

	/*
	 * MÉTODO iniciarProcesoCocina: Hilo automático (5s a En preparación, 15s a Entregado).
	 * Verifica el estado antes de avanzar para convivir sin conflictos con el avance manual.
	 */
	private void iniciarProcesoCocina(Orden orden) {
		new Thread(() -> {
			try {
				// Simulación de espera en cola (5 seg)
				Thread.sleep(5000);
				synchronized (orden) {
					if ("Pendiente".equals(orden.getEstadoNombre())) {
						orden.procesar();
						ConexionDB.getdbUnico().actualizarEstadoOrden(orden.getId(), orden.getEstadoNombre());
						notificarMonitores("PREPARANDO:" + orden.getId());
					}
				}

				// Simulación de preparación (15 seg)
				Thread.sleep(15000);
				synchronized (orden) {
					if ("En preparación".equals(orden.getEstadoNombre())) {
						orden.entregar();
						ConexionDB.getdbUnico().actualizarEstadoOrden(orden.getId(), orden.getEstadoNombre());
						ordenesActivas.remove(orden.getId());
						notificarMonitores("LISTO:" + orden.getId());
					}
				}

			} catch (InterruptedException e) {
				System.out.println("Error en cocina: " + e.getMessage());
			}
		}).start();
	}

	// Métodos delegados a ReporteService o DAO
	public String obtenerReporteVentas() {
		return this.reportes.obtenerReporteVentas();
	}

	public String obtenerPedidosPorEstado() {
		return ConexionDB.getdbUnico().obtenerPedidosPorEstado();
	}

	public String obtenerTopProductos() {
		return ConexionDB.getdbUnico().obtenerTopProductos();
	}

	public String obtenerPedidosRecientes() {
		return ConexionDB.getdbUnico().obtenerOrdenesRecientes();
	}

	public String consultarPedido(int idOrden) {
		return ConexionDB.getdbUnico().consultarDetalleOrden(idOrden);
	}

	// Gestión de Observer (Monitores de cocina)
	/*
	 * ¿POR QUÉ SE USA 'synchronized' AQUÍ?:
	 * Como nuestro servidor es MULTIHILO, significa que puede haber 3 o 4 clientes haciendo 
	 * pedidos al mismo tiempo, cada uno corriendo en su propio 'MeseroServer' (hilo separado).
	 *
	 * Si dos hilos intentan modificar la lista 'monitoresCocina' o escribir en ella al mismo milisegundo, 
	 * Java lanzaría un error fatal de concurrencia ('ConcurrentModificationException').
	 *
	 * Al poner la palabra 'synchronized', le pones un "semáforo" al método: si un hilo entra a agregar 
	 * un monitor o a notificar, bloquea la puerta para los demás hilos. Los hilos se forman en fila y 
	 * entran uno por uno de manera segura, evitando choques de datos en la red TCP/IP.
	 */
	public synchronized void agregarMonitor(ObjectOutputStream out) {
		this.monitoresCocina.add(out);
		for (Orden orden : ordenesActivas.values()) {
			try {
				String est = orden.getEstadoNombre();
				if ("Pendiente".equals(est)) {
					out.writeObject("PENDIENTE:" + orden.getId());
				} else if ("En preparación".equals(est)) {
					out.writeObject("PREPARANDO:" + orden.getId());
				}
				out.flush();
			} catch (Exception ignored) {}
		}
	}
	
	/*
	 * MÉTODO notificarMonitores (Patrón Observer): Recorre la lista de canales de red (sockets) 
	 * de las pantallas de cocina que estén conectadas y les inyecta el estado actual del pedido 
	 * ("PREPARANDO" o "LISTO") para que las pantallas de los clientes se actualicen solas.
	 */
	private synchronized void notificarMonitores(String mensaje) {
		List<ObjectOutputStream> desconectados = new ArrayList<>();
		for (ObjectOutputStream monitor : monitoresCocina) {
			try {
				monitor.writeObject(mensaje);
				monitor.flush();
			} catch (Exception e) {
				System.out.println("Monitor desconectado. Se remueve de la lista.");
				desconectados.add(monitor);
			}
		}
		if (!desconectados.isEmpty()) {
			monitoresCocina.removeAll(desconectados);
		}
	}

	public List<Producto> getMenu() {
		return menu;
	}
}