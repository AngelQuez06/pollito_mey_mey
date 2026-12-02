package codigo.ProyectoFinal.dao;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import codigo.ProyectoFinal.model.*;

/**
 * Gestor de Base de Datos (Patrón Singleton). Administra las conexiones y
 * consultas SQL de manera segura.
 */
public class ConexionDB {

	private static final String URL = "jdbc:sqlite:restaurante.db";
	private static ConexionDB dbUnico;

	private ConexionDB() {
	}
	
	/* Método ConexionDB: Asegura que en todo el programa exista una sola instancia de esta clase. Así evitamos que se abran mil 
	 * conexiones al mismo tiempo y se bloquee o se corrompa el archivo restaurante.db
	 */
	public static synchronized ConexionDB getdbUnico() {
		if (dbUnico == null) {
			dbUnico = new ConexionDB();
		}
		return dbUnico;
	}

	/* Método Conectar: Es el abre paso hacia SQLite. Cada vez que necesitamos meter o sacar información, 
	 * este método genera el puente físico usando la URL de la base de datos.
	 */
	private Connection conectar() {
		try {
			Connection conn = DriverManager.getConnection(URL);
			try (Statement st = conn.createStatement()) {
				st.execute("PRAGMA busy_timeout = 3000;");
			} catch (SQLException ignored) {
			}
			return conn;
		} catch (SQLException e) {
			System.out.println("Error de Conexión: " + e.getMessage());
			return null;
		}
	}

	/* Método obtenerProductos: Es el encargado de traer el menú. Va a la tabla Productos, agarra todo lo que hay (hamburguesas, alitas, refrescos) y 
	 * lo convierte en una lista de objetos de Java para que el Kiosco los pueda dibujar con sus fotos y precios.
	 */
	public List<Producto> obtenerProductos() {
		List<Producto> lista = new ArrayList<>();
		Connection conn = null;
		PreparedStatement ps = null;
		ResultSet rs = null;

		try {
			conn = conectar();
			if (conn != null) {
				ps = conn.prepareStatement("SELECT * FROM Productos");
				rs = ps.executeQuery();

				while (rs.next()) {
					lista.add(new Producto(rs.getInt("id_producto"), rs.getString("nombre"),
							rs.getString("descripcion"), rs.getDouble("precio_base"), rs.getString("categoria")));
				}
			}
		} catch (SQLException e) {
			System.out.println("Error en obtenerProductos: " + e.getMessage());
		} finally {
			try {
				if (rs != null)
					rs.close();
			} catch (SQLException e) {}
			try {
				if (ps != null)
					ps.close();
			} catch (SQLException e) {}
			try {
				if (conn != null)
					conn.close();
			} catch (SQLException e) {}
		}
		return lista;
	}

	/* Método registrarOrden: Este es de los más importantes, es el que guarda la venta. Usa un truco llamado Transacción (setAutoCommit(false)): 
	 * primero mete la orden general (el folio y el total) y luego mete cada producto del carrito en la tabla de detalles. Si algo falla a la mitad, 
	 * aplica un rollback (borra lo que alcanzó a hacer) para que no queden datos basura o pedidos incompletos.
	 */
	public synchronized int registrarOrden(Orden orden) {
		if (orden == null || orden.getItems().isEmpty()) {
			return -1;
		}
		Connection conn = null;
		PreparedStatement psOrden = null;
		PreparedStatement psDetalle = null;
		ResultSet rs = null;
		int idOrdenGenerado = -1;

		try {
			conn = conectar();
			if (conn != null) {
				conn.setAutoCommit(false); // Inicia transacción

				psOrden = conn.prepareStatement("INSERT INTO Ordenes (estado, total) VALUES (?, ?)",
						Statement.RETURN_GENERATED_KEYS);
				psOrden.setString(1, orden.getEstadoNombre());
				psOrden.setDouble(2, orden.calcularTotal());
				psOrden.executeUpdate();

				rs = psOrden.getGeneratedKeys();
				if (rs.next())
					idOrdenGenerado = rs.getInt(1);

				if (idOrdenGenerado != -1) {
					psDetalle = conn.prepareStatement(
							"INSERT INTO Detalle_Orden (id_orden, id_producto, cantidad) VALUES (?, ?, ?)");
					for (DetalleOrden d : orden.getItems()) {
						psDetalle.setInt(1, idOrdenGenerado);
						psDetalle.setInt(2, d.getProducto().getId());
						psDetalle.setInt(3, d.getCantidad());
						psDetalle.executeUpdate();
					}
					conn.commit(); // Confirma transacción
					orden.setId(idOrdenGenerado);
				} else {
					conn.rollback();
				}
			}
		} catch (SQLException e) {
			try {
				if (conn != null)
					conn.rollback();
			} catch (SQLException ex) {} // Revierte error
			System.out.println("Error al registrar orden: " + e.getMessage());
		} finally {
			
			try {
				if (rs != null)
					rs.close();
			} catch (SQLException e) {}
			try {
				if (psOrden != null)
					psOrden.close();
			} catch (SQLException e) {}
			try {
				if (psDetalle != null)
					psDetalle.close();
			} catch (SQLException e) {}
			try {
				if (conn != null) {
					conn.setAutoCommit(true);
					conn.close();
				}
			} catch (SQLException e) {}
		}
		return idOrdenGenerado;
	}
	
	/* Método actualizarEstadoOrden: Es el "control de progreso". Cambia el estado de una orden en la base de datos (por ejemplo, pasa de "Pendiente" a "Listo para entregar") 
	 * cuando la cocina o el sistema actualizan la orden.
	 */
	public synchronized void actualizarEstadoOrden(int idOrden, String nuevoEstado) {
		Connection conn = null;
		PreparedStatement ps = null;
		try {
			conn = conectar();
			if (conn != null) {
				ps = conn.prepareStatement("UPDATE Ordenes SET estado = ? WHERE id_orden = ?");
				ps.setString(1, nuevoEstado);
				ps.setInt(2, idOrden);
				ps.executeUpdate();
			}
		} catch (SQLException e) {
			System.out.println("Error actualizando estado: " + e.getMessage());
		} finally {
			try {
				if (ps != null)
					ps.close();
			} catch (SQLException e) {}
			try {
				if (conn != null)
					conn.close();
			} catch (SQLException e) {}
		}
	}

	/* Método consultarDetalleOrden: Es el "buscador del rastreador". Cuando el cliente mete su folio en el Kiosco, este método va a la base de datos, 
	 * busca ese número exacto y regresa un texto limpio con el estado actual ("Preparando", "Listo") y
	 *  el total para mostrárselo en pantalla.
	 */
	public String consultarDetalleOrden(int idOrden) {
		if (idOrden <= 0) {
			return "Folio inválido. Ingresa un número mayor a 0.";
		}
		String resultado = "No se encontró el pedido #" + idOrden;
		Connection conn = null;
		PreparedStatement ps = null;
		ResultSet rs = null;

		try {
			conn = conectar();
			if (conn == null) {
				return "Error de conexión con la base de datos.";
			}
			ps = conn.prepareStatement(
					"SELECT estado, total, datetime(fecha_hora, 'localtime') as fecha_hora FROM Ordenes WHERE id_orden = ?");
			ps.setInt(1, idOrden);
			rs = ps.executeQuery();

			if (rs.next()) {
				String fecha = rs.getString("fecha_hora");
				if (fecha == null) {
					fecha = "No disponible";
				}
				resultado = "=== RASTREO #" + idOrden + " ===\n"
						+ "Estado: " + rs.getString("estado").toUpperCase() + "\n"
						+ "Total: $" + String.format("%.2f", rs.getDouble("total")) + "\n"
						+ "Fecha: " + fecha;
			}
		} catch (SQLException e) {
			System.out.println("Error consulta: " + e.getMessage());
		} finally {
			try {
				if (rs != null)
					rs.close();
			} catch (SQLException e) {}
			try {
				if (ps != null)
					ps.close();
			} catch (SQLException e) {}
			try {
				if (conn != null)
					conn.close();
			} catch (SQLException e) {}
		}
		return resultado;
	}
	
	/* Método generarCorteDeCaja: Es el "contador" del gerente. Hace una consulta rápida con funciones matemáticas de SQL (COUNT y SUM) 
	 * para sacar cuántos pedidos se hicieron en el día y cuánto dinero total ha entrado al restaurante "Pollito Mey Mey".
	 */
	public String generarCorteDeCaja() {
		Connection conn = null;
		PreparedStatement ps = null;
		ResultSet rs = null;
		try {
			conn = conectar();
			if (conn == null) {
				return "Error de conexión con la base de datos.";
			}
			ps = conn.prepareStatement("SELECT COUNT(*) as total, SUM(total) as ingresos FROM Ordenes");
			rs = ps.executeQuery();
			if (rs.next()) {
				return "Total de Pedidos: " + rs.getInt("total") + "\nIngresos: $"
						+ String.format("%.2f", rs.getDouble("ingresos"));
			}
		} catch (SQLException e) {
			return "Error en reporte: " + e.getMessage();
		} finally {
			try {
				if (rs != null)
					rs.close();
			} catch (SQLException e) {}
			try {
				if (ps != null)
					ps.close();
			} catch (SQLException e) {}
			try {
				if (conn != null)
					conn.close();
			} catch (SQLException e) {}
		}
		return "Sin datos";
	}

	
	/* Método obtenerPedidosPorEstado: Organiza las órdenes por "grupitos". Te dice exactamente cuántos pedidos hay en cocina, cuántos listos y 
	 * cuántos entregados, usando el comando GROUP BY de SQL para que el dashboard muestre las gráficas o contadores.
	 */	
	public String obtenerPedidosPorEstado() {
		StringBuilder sb = new StringBuilder();
		Connection conn = null;
		PreparedStatement ps = null;
		ResultSet rs = null;
		try {
			conn = conectar();
			if (conn != null) {
				ps = conn.prepareStatement("SELECT estado, COUNT(*) as cantidad FROM Ordenes GROUP BY estado");
				rs = ps.executeQuery();
				while (rs.next()) {
					sb.append(rs.getString("estado")).append("|").append(rs.getInt("cantidad")).append("\n");
				}
			}
		} catch (SQLException e) {
			System.out.println("Error estado: " + e.getMessage());
		} finally {
			try {
				if (rs != null)
					rs.close();
			} catch (SQLException e) {}
			try {
				if (ps != null)
					ps.close();
			} catch (SQLException e) {}
			try {
				if (conn != null)
					conn.close();
			} catch (SQLException e) {}
		}
		return sb.toString();
	}
	
	
	/* Método obtenerTopProductos: Descubre el "producto top". Junta la tabla de detalles con la de productos (JOIN), 
	 * suma las cantidades vendidas y te regresa los 5 platillos más pedidos por la gente para saber qué es lo que más se vende.
	 */
	public String obtenerTopProductos() {
		StringBuilder sb = new StringBuilder();
		Connection conn = null;
		PreparedStatement ps = null;
		ResultSet rs = null;
		try {
			conn = conectar();
			if (conn != null) {
				ps = conn.prepareStatement("SELECT p.nombre, SUM(d.cantidad) as total "
						+ "FROM Detalle_Orden d JOIN Productos p ON d.id_producto = p.id_producto "
						+ "GROUP BY d.id_producto ORDER BY total DESC LIMIT 5");
				rs = ps.executeQuery();
				while (rs.next()) {
					sb.append(rs.getString("nombre")).append("|").append(rs.getInt("total")).append("\n");
				}
			}
		} catch (SQLException e) {
			System.out.println("Error top: " + e.getMessage());
		} finally {
			try {
				if (rs != null)
					rs.close();
			} catch (SQLException e) {}
			try {
				if (ps != null)
					ps.close();
			} catch (SQLException e) {}
			try {
				if (conn != null)
					conn.close();
			} catch (SQLException e) {}
		}
		return sb.toString();
	}
	
	/* Método obtenerOrdenesRecientes: Es el "historial rápido" de la administración. Trae las últimas 10 ordenes que se han registrado 
	 * en el sistema acomodados del más nuevo al más viejo, para que el gerente vea el movimiento en tiempo real.
	 */
	public String obtenerOrdenesRecientes() {
		StringBuilder sb = new StringBuilder();
		Connection conn = null;
		PreparedStatement ps = null;
		ResultSet rs = null;
		try {
			conn = conectar();
			if (conn != null) {
				ps = conn.prepareStatement(
						"SELECT id_orden, estado, total, datetime(fecha_hora, 'localtime') as fecha_hora FROM Ordenes ORDER BY id_orden DESC LIMIT 10");
				rs = ps.executeQuery();
				while (rs.next()) {
					sb.append(rs.getInt("id_orden")).append("|").append(rs.getString("estado")).append("|")
							.append(rs.getDouble("total")).append("|").append(rs.getString("fecha_hora")).append("\n");
				}
			}
		} catch (SQLException e) {
			System.out.println("Error recientes: " + e.getMessage());
		} finally {
			try {
				if (rs != null)
					rs.close();
			} catch (SQLException e) {}
			try {
				if (ps != null)
					ps.close();
			} catch (SQLException e) {}
			try {
				if (conn != null)
					conn.close();
			} catch (SQLException e) {}
		}
		return sb.toString();
	}
}