package codigo.ProyectoFinal.view;

import java.awt.*;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import com.formdev.flatlaf.FlatDarkLaf;

import codigo.ProyectoFinal.controller.AdminController;

/**
 * Vista del Panel Gerencial "Pollito Mey Mey". Muestra un dashboard con
 * métricas de ventas, pedidos por estado, top de productos y actividad reciente
 * en tiempo real.
 */
public class AdminView {

	private static final Color COLOR_FONDO = new Color(18, 18, 18);
	private static final Color COLOR_TARJETA = new Color(30, 30, 30);
	private static final Color COLOR_NARANJA = new Color(255, 152, 0);
	private static final Color COLOR_VERDE = new Color(76, 175, 80);
	private static final Color COLOR_AZUL = new Color(33, 150, 243);
	private static final Color COLOR_MORADO = new Color(156, 39, 176);
	private static final Color COLOR_TEXTO = new Color(220, 220, 220);
	private static final Color COLOR_SUBTEXTO = new Color(140, 140, 140);

	private JFrame frame;
	private AdminController controlador;

	// Métricas simples (solo JLabel, nunca se enciman)
	private JLabel lblTotalPedidosVal;
	private JLabel lblIngresosVal;

	// Tablas estables — se actualizan por modelo, sin redibujar paneles
	private DefaultTableModel modeloEstados;
	private DefaultTableModel modeloTopProductos;
	private DefaultTableModel modeloRecientes;
	
	
	/*
	 * MÉTODO main(): Es el punto de arranque de la aplicación del Administrador. 
	 * Configura el Look and Feel oscuro ('FlatDarkLaf') para darle una estética moderna 
	 * y lanza la ventana de forma segura dentro del hilo de despacho de eventos de Swing.
	 */
	public static void main(String[] args) {
		try {
			FlatDarkLaf.setup();
		} catch (Exception e) {
		}
		EventQueue.invokeLater(() -> {
			try {
				AdminView w = new AdminView();
				w.frame.setVisible(true);
			} catch (Exception e) {
				e.printStackTrace();
			}
		});
	}

	/*
	 * CONSTRUCTOR: Construye la estructura visual de la ventana, enlaza su controlador 
	 * ('AdminController') y hace la primera petición automática para que el Dashboard 
	 * no aparezca vacío y muestre los datos reales guardados en el servidor.
	 */
	public AdminView() {
		initialize();
		this.controlador = new AdminController(this);
		this.controlador.actualizarDashboard();
		Timer timerAuto = new Timer(5000, e -> this.controlador.actualizarDashboard());
		timerAuto.setRepeats(true);
		timerAuto.start();
	}
	
	/*
	 * MÉTODO initialize(): Configura las propiedades básicas de la ventana principal 
	 * (título, tamaño, posición centrada) y distribuye los tres bloques principales 
	 * del diseño usando un BorderLayout: Header arriba, Cuerpo al centro y Footer abajo.
	 */
	private void initialize() {
		frame = new JFrame("Panel Gerencial — Pollito Mey Mey");
		frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
		frame.setSize(1100, 720);
		frame.setLocationRelativeTo(null);
		frame.getContentPane().setBackground(COLOR_FONDO);
		frame.getContentPane().setLayout(new BorderLayout(0, 0));
		frame.add(crearHeader(), BorderLayout.NORTH);
		frame.add(crearCuerpo(), BorderLayout.CENTER);
		frame.add(crearFooter(), BorderLayout.SOUTH);
	}

	/*
	 * MÉTODO crearHeader(): Fabrica la barra superior del panel. Coloca el título 
	 * principal del negocio, el subtítulo y un botón estilizado con un listener que, 
	 * al presionarse, le ordena al controlador volver a traer los datos del servidor.
	 */
	private JPanel crearHeader() {
		JPanel h = new JPanel(new BorderLayout());
		h.setBackground(COLOR_TARJETA);
		h.setBorder(new EmptyBorder(16, 24, 16, 24));

		JLabel titulo = new JLabel("🍗  Panel Gerencial — POLLITO MEY MEY");
		titulo.setFont(new Font("SansSerif", Font.BOLD, 22));
		titulo.setForeground(COLOR_NARANJA);

		JLabel sub = new JLabel("Dashboard de ventas en tiempo real");
		sub.setFont(new Font("SansSerif", Font.PLAIN, 13));
		sub.setForeground(COLOR_SUBTEXTO);

		JPanel txt = new JPanel(new GridLayout(2, 1));
		txt.setOpaque(false);
		txt.add(titulo);
		txt.add(sub);

		h.add(txt, BorderLayout.WEST);
		return h;
	}

	/*
	 * MÉTODO crearCuerpo(): Construye la zona central del Dashboard. Divide el espacio 
	 * en dos secciones principales: una fila superior con tres paneles tipo tarjeta (Métricas, 
	 * Estados y Top) y una sección inferior grande que ocupa la tabla de actividad reciente.
	 */
	private JPanel crearCuerpo() {
		JPanel c = new JPanel(new BorderLayout(12, 12));
		c.setBackground(COLOR_FONDO);
		c.setBorder(new EmptyBorder(14, 14, 14, 14));

		JPanel fila = new JPanel(new GridLayout(1, 3, 12, 0));
		fila.setOpaque(false);
		fila.setPreferredSize(new Dimension(0, 280));
		fila.add(crearPanelMetricas());
		fila.add(crearPanelEstados());
		fila.add(crearPanelTop());

		c.add(fila, BorderLayout.NORTH);
		c.add(crearPanelRecientes(), BorderLayout.CENTER);
		return c;
	}

	/*
	 * MÉTODO crearPanelMetricas(): Inicializa el contenedor del resumen financiero. 
	 * Dentro de él añade dos tarjetas secundarias mediante una rejilla (GridLayout): 
	 * una para el conteo de órdenes y otra para los ingresos monetarios totales.
	 */
	private JPanel crearPanelMetricas() {
		JPanel p = tarjeta("📊  Resumen de Ventas");

		JPanel grid = new JPanel(new GridLayout(2, 1, 0, 12));
		grid.setOpaque(false);
		grid.setBorder(new EmptyBorder(10, 0, 0, 0));
		grid.add(metricaCard("Total de Pedidos", COLOR_AZUL, true));
		grid.add(metricaCard("Ingresos Totales", COLOR_VERDE, false));
		p.add(grid, BorderLayout.CENTER);
		return p;
	}
	
	/*
	 * MÉTODO metricaCard(): Diseña de forma genérica las mini-tarjetas de indicadores. 
	 * Recibe los colores y títulos correspondientes y vincula las etiquetas globales 
	 * 'lblTotalPedidosVal' o 'lblIngresosVal' para que puedan ser modificadas dinámicamente.
	 */
	private JPanel metricaCard(String titulo, Color color, boolean esPedidos) {
		JPanel c = new JPanel(new BorderLayout());
		c.setBackground(mezclarColor(COLOR_TARJETA, color, 0.14));
		c.setBorder(BorderFactory.createCompoundBorder(
				new LineBorder(mezclarColor(COLOR_TARJETA, color, 0.45), 1, true),
				new EmptyBorder(12, 16, 12, 16)));

		JLabel t = new JLabel(titulo);
		t.setFont(new Font("SansSerif", Font.PLAIN, 12));
		t.setForeground(COLOR_SUBTEXTO);

		JLabel v = new JLabel("—");
		v.setFont(new Font("SansSerif", Font.BOLD, 32));
		v.setForeground(color);

		if (esPedidos)
			lblTotalPedidosVal = v;
		else
			lblIngresosVal = v;

		c.add(t, BorderLayout.NORTH);
		c.add(v, BorderLayout.CENTER);
		return c;
	}

	
	/*
	 * MÉTODO crearPanelEstados(): Instancia la tarjeta de monitoreo de fases. Configura 
	 * el 'DefaultTableModel' bloqueando la edición directa de las celdas e inyecta la tabla 
	 * dentro de un panel con scroll por si la lista de estados crece a futuro.
	 */
	private JPanel crearPanelEstados() {
		JPanel p = tarjeta("📋  Pedidos por Estado");

		modeloEstados = new DefaultTableModel(new String[] { "Estado", "Cantidad" }, 0) {
			@Override
			public boolean isCellEditable(int r, int c) {
				return false;
			}
		};
		JTable t = estilizarTabla(new JTable(modeloEstados));

		JScrollPane sp = new JScrollPane(t);
		sp.getViewport().setBackground(COLOR_TARJETA);
		sp.setBorder(BorderFactory.createEmptyBorder());
		p.add(sp, BorderLayout.CENTER);
		return p;
	}

	/*
	 * MÉTODO crearPanelTop(): Levanta la estructura visual del Ranking del menú. 
	 * Define un modelo de tres columnas (#, Producto, Unidades) y preestablece 
	 * anchos fijos a las columnas para que los nombres de los alimentos no se corten.
	 */
	private JPanel crearPanelTop() {
		JPanel p = tarjeta("🏆  Top 5 Productos");

		modeloTopProductos = new DefaultTableModel(new String[] { "#", "Producto", "Unidades" }, 0) {
			@Override
			public boolean isCellEditable(int r, int c) {
				return false;
			}
		};
		JTable t = estilizarTabla(new JTable(modeloTopProductos));
		t.getColumnModel().getColumn(0).setPreferredWidth(30);
		t.getColumnModel().getColumn(1).setPreferredWidth(160);
		t.getColumnModel().getColumn(2).setPreferredWidth(70);

		JScrollPane sp = new JScrollPane(t);
		sp.getViewport().setBackground(COLOR_TARJETA);
		sp.setBorder(BorderFactory.createEmptyBorder());
		p.add(sp, BorderLayout.CENTER);
		return p;
	}

	/*
	 * MÉTODO crearPanelRecientes(): Construye la sección del historial inferior. 
	 * Monta un JTable configurado para desplegar los detalles de auditoría de las 
	 * últimas 10 transacciones (Folio, Estado de la orden, Total monetario y Hora exacta).
	 */
	private JPanel crearPanelRecientes() {
		JPanel p = tarjeta("🕐  Actividad Reciente (últimos 10 pedidos)");

		modeloRecientes = new DefaultTableModel(new String[] { "# Folio", "Estado", "Total", "Fecha y Hora" }, 0) {
			@Override
			public boolean isCellEditable(int r, int c) {
				return false;
			}
		};
		JTable t = estilizarTabla(new JTable(modeloRecientes));
		t.getColumnModel().getColumn(0).setPreferredWidth(70);
		t.getColumnModel().getColumn(1).setPreferredWidth(140);
		t.getColumnModel().getColumn(2).setPreferredWidth(100);
		t.getColumnModel().getColumn(3).setPreferredWidth(200);

		JScrollPane sp = new JScrollPane(t);
		sp.getViewport().setBackground(COLOR_TARJETA);
		sp.setBorder(BorderFactory.createEmptyBorder());
		p.add(sp, BorderLayout.CENTER);
		return p;
	}

	/*
	 * MÉTODO crearFooter(): Dibuja la barra de créditos inferior. Coloca el texto 
	 * institucional alineado a la derecha con una tipografía pequeña y discreta.
	 */
	private JPanel crearFooter() {
		JPanel f = new JPanel(new FlowLayout(FlowLayout.RIGHT));
		f.setBackground(COLOR_TARJETA);
		f.setBorder(new EmptyBorder(8, 16, 8, 16));
		JLabel l = new JLabel("Pollito Mey Mey © 2026  •  EagleCoders  •  La Salle");
		l.setForeground(COLOR_SUBTEXTO);
		l.setFont(new Font("SansSerif", Font.PLAIN, 11));
		f.add(l);
		return f;
	}

	/*
	 * MÉTODO tarjeta(): Es un componente de diseño modular personalizado. Recibe un título 
	 * y devuelve un JPanel configurado con un fondo oscuro uniforme, bordes redondeados limpios 
	 * y espaciado interno equilibrado para que actúe como tarjeta contenedora.
	 */
	private JPanel tarjeta(String titulo) {
		JPanel p = new JPanel(new BorderLayout());
		p.setBackground(COLOR_TARJETA);
		p.setBorder(BorderFactory.createCompoundBorder(new LineBorder(new Color(50, 50, 50), 1, true),
				new EmptyBorder(14, 16, 14, 16)));
		JLabel l = new JLabel(titulo);
		l.setFont(new Font("SansSerif", Font.BOLD, 13));
		l.setForeground(COLOR_TEXTO);
		l.setBorder(new EmptyBorder(0, 0, 8, 0));
		p.add(l, BorderLayout.NORTH);
		return p;
	}
	
	/*
	 * MÉTODO estilizarTabla() (Renderizador Inteligente): Remodela por completo el aspecto 
	 * visual plano de los JTables de Swing. Integra un 'DefaultTableCellRenderer' encargado de 
	 * evaluar celda por celda dinámicamente; si detecta palabras clave (como 'entregado', 
	 * 'pendiente' o el símbolo '$'), altera el color de la fuente en tiempo real para facilitar 
	 * la lectura rápida al gerente.
	 */
	private JTable estilizarTabla(JTable t) {
		t.setBackground(COLOR_TARJETA);
		t.setForeground(COLOR_TEXTO);
		t.setGridColor(new Color(50, 50, 50));
		t.setRowHeight(28);
		t.setFont(new Font("SansSerif", Font.PLAIN, 13));
		Color colorSeleccion = mezclarColor(COLOR_TARJETA, COLOR_NARANJA, 0.25);
		t.setSelectionBackground(colorSeleccion);
		t.setShowVerticalLines(false);
		t.getTableHeader().setBackground(new Color(40, 40, 40));
		t.getTableHeader().setForeground(COLOR_NARANJA);
		t.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 12));

		// Colorear celdas de estado
		t.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
			@Override
			public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
					boolean hasFocus, int row, int col) {
				super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, col);
				if (isSelected) {
					setBackground(colorSeleccion);
				} else {
					setBackground(COLOR_TARJETA);
				}
				setForeground(COLOR_TEXTO);
				setBorder(new EmptyBorder(0, 8, 0, 8));

				// Colorear por estado si la celda lo contiene
				if (value != null) {
					String txt = value.toString().toLowerCase().replace("ó", "o");
					if (txt.contains("entregado"))
						setForeground(COLOR_VERDE);
					else if (txt.contains("preparacion"))
						setForeground(COLOR_NARANJA);
					else if (txt.contains("pendiente"))
						setForeground(COLOR_AZUL);
					else if (txt.startsWith("$"))
						setForeground(COLOR_VERDE);
					else if (txt.startsWith("#"))
						setForeground(COLOR_SUBTEXTO);
					else if (txt.matches("[0-9]+ uds"))
						setForeground(COLOR_NARANJA);
				}
				return this;
			}
		});
		return t;
	}

	/*
	 * MÉTODO actualizarCorte(): Procesa la cadena de texto plana enviada por el servidor, 
	 * extrae los tokens financieros mediante expresiones de corte de cadenas y refresca 
	 * las dos etiquetas principales del Dashboard de forma segura.
	 */
	public void actualizarCorte(String corte) {
		if (corte == null || corte.startsWith("ERROR:")) {
			lblTotalPedidosVal.setText("—");
			lblIngresosVal.setText("—");
			return;
		}

		try {
			for (String linea : corte.split("\n")) {
				if (linea.contains("Total de Pedidos")) {
					lblTotalPedidosVal.setText(linea.split(": ")[1].trim());
				} else if (linea.contains("Ingresos")) {
					lblIngresosVal.setText(linea.split(": ")[1].trim());
				}
			}

			lblTotalPedidosVal.repaint();
			lblIngresosVal.repaint();
			frame.revalidate();
			frame.repaint();
		} catch (Exception e) {
			lblTotalPedidosVal.setText("0");
			lblIngresosVal.setText("$0.00");
		}
	}

	/*
	 * MÉTODO actualizarEstados(): Recibe el string delimitado por tuberías ("|") del servidor, 
	 * limpia las filas anteriores del modelo de datos de la tabla de estados y separa cada línea 
	 * dándole formato con mayúscula inicial antes de agregarla como una fila nueva.
	 */
	public void actualizarEstados(String datos) {
		modeloEstados.setRowCount(0);
		if (datos == null || datos.trim().isEmpty() || datos.startsWith("ERROR:"))
			return;
		for (String fila : datos.trim().split("\n")) {
			String[] p = fila.split("\\|");
			if (p.length < 2 || p[0].trim().isEmpty())
				continue;
			String raw = p[0].trim();
			String estado = raw.substring(0, 1).toUpperCase() + raw.substring(1).toLowerCase();
			modeloEstados.addRow(new Object[] { estado, p[1].trim() + " pedidos" });
		}
	}

	/*
	 * MÉTODO actualizarTopProductos(): Toma los datos de popularidad del menú enviado por el socket, 
	 * limpia el modelo e inyecta las filas agregando un emoji de medalla de premiación 
	 * de manera ordenada para los 5 productos más demandados de la base de datos.
	 */
	public void actualizarTopProductos(String datos) {
		modeloTopProductos.setRowCount(0);
		if (datos == null || datos.trim().isEmpty() || datos.startsWith("ERROR:"))
			return;
		String[] medallas = { "🥇", "🥈", "🥉", "4.", "5." };
		int pos = 0;
		for (String fila : datos.trim().split("\n")) {
			if (pos >= 5) {
				break;
			}
			String[] p = fila.split("\\|");
			if (p.length < 2) {
				continue;
			}
			modeloTopProductos.addRow(new Object[] { medallas[pos], p[0].trim(), p[1].trim() + " uds" });
			pos++;
		}
	}

	/*
	 * MÉTODO actualizarPedidosRecientes(): Analiza el bloque de historial de órdenes. 
	 * Separa las variables de identificación, estatus, montos agregándole el símbolo de pesos, 
	 * y las marcas de tiempo para llenar de forma directa el modelo de la tabla principal.
	 */
	public void actualizarPedidosRecientes(String datos) {
		modeloRecientes.setRowCount(0);
		if (datos == null || datos.trim().isEmpty() || datos.startsWith("ERROR:"))
			return;
		for (String fila : datos.trim().split("\n")) {
			String[] p = fila.split("\\|");
			if (p.length < 4 || p[1].trim().isEmpty()) {
				continue;
			}
			String rawEstado = p[1].trim();
			String estado = rawEstado.substring(0, 1).toUpperCase() + rawEstado.substring(1).toLowerCase();
			String total;
			try {
				total = "$" + String.format("%.2f", Double.parseDouble(p[2].trim()));
			} catch (NumberFormatException ex) {
				total = "$0.00";
			}
			modeloRecientes.addRow(new Object[] { "#" + p[0].trim(), estado, total, p[3].trim() });
		}
	}

	private Color mezclarColor(Color base, Color acento, double proporcion) {
		int r = (int) Math.round(base.getRed() * (1 - proporcion) + acento.getRed() * proporcion);
		int g = (int) Math.round(base.getGreen() * (1 - proporcion) + acento.getGreen() * proporcion);
		int b = (int) Math.round(base.getBlue() * (1 - proporcion) + acento.getBlue() * proporcion);
		return new Color(r, g, b);
	}
}
