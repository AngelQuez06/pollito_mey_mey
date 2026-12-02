package codigo.ProyectoFinal.view;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.EventQueue;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FilenameFilter;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableModel;

import com.formdev.flatlaf.FlatDarkLaf;

import codigo.ProyectoFinal.controller.KioscoController;
import codigo.ProyectoFinal.model.DetalleOrden;
import codigo.ProyectoFinal.model.Orden;
import codigo.ProyectoFinal.model.Producto;
import codigo.ProyectoFinal.model.decorator.AgrandarCombo;
import codigo.ProyectoFinal.model.decorator.ExtraQueso;
import codigo.ProyectoFinal.model.strategy.DescuentoEstudiante;
import codigo.ProyectoFinal.model.strategy.PrecioNormal;

public class KioscoView {

	private static final String PASO_MENU = "PASO_MENU";
	private static final String PASO_CARRITO = "PASO_CARRITO";
	private static final String PASO_PAGAR = "PASO_PAGAR";
	private static final String PASO_SEGUIMIENTO = "PASO_SEGUIMIENTO";

	private static final Color COLOR_NARANJA = new Color(255, 152, 0);
	private static final Color COLOR_VERDE = new Color(76, 175, 80);
	private static final Color COLOR_AZUL = new Color(33, 150, 243);
	private static final Color COLOR_BOTON_INACTIVO = new Color(55, 55, 55);
	private static final Color COLOR_TARJETA = new Color(34, 34, 34);

	private JFrame frame;
	private KioscoController controlador;
	private Orden carrito;
	private List<Producto> menuCompleto;

	// Navegación por pasos
	private CardLayout cardLayout;
	private JPanel panelPasosContenido;
	private JButton btnPaso1;
	private JButton btnPaso2;
	private JButton btnPaso3;
	private JButton btnPaso4;
	private JLabel lblResumenHeader;
	private JLabel lblEstado;

	// Paso 1: Menú
	private JPanel panelMenu;
	private JPanel panelCentralProductos;
	private Map<String, JButton> botonesCategoria = new LinkedHashMap<>();

	// Paso 2: Carrito
	private DefaultTableModel modeloCarrito;
	private JTable tablaCarrito;
	private JLabel lblTotalCarrito;

	// Paso 3: Pago
	private JTextArea txtResumenPago;
	private JButton btnPagar;

	// Paso 4: Seguimiento directo
	private JTextField txtFolio;
	private JButton btnConsultarFolio;
	private JTextArea txtDetalleRastreo;
	private JLabel lblBadgePendiente;
	private JLabel lblBadgePreparacion;
	private JLabel lblBadgeEntregado;
	private JLabel lblTiempoEstimado;
	private Timer timerDesvanecerEstado;
	private Timer timerSeguimientoAuto;
	private Timer timerCuentaRegresivaSeguimiento;
	private int folioEnSeguimiento = -1;
	private int segundosRestantesSeguimiento = 0;
	private String estadoSeguimientoActual = "";

	public static void main(String[] args) {
		try {
			FlatDarkLaf.setup();
		} catch (Exception e) {
			System.err.println("Error al inicializar FlatLaf");
		}
		EventQueue.invokeLater(new Runnable() {
			public void run() {
				try {
					KioscoView window = new KioscoView();
					window.frame.setVisible(true);
				} catch (Exception e) {
					e.printStackTrace();
				}
			}
		});
	}

	public KioscoView() {
		this.carrito = new Orden(0);
		initialize();
		this.controlador = new KioscoController(this);
		conectarConReintento();
		actualizarVistaCarrito();
		mostrarPaso(PASO_MENU);
	}

	private void conectarConReintento() {
		boolean conectado = false;
		while (!conectado) {
			conectado = this.controlador.conectar();
			if (conectado) {
				List<Producto> miMenu = this.controlador.pedirMenu();
				if (miMenu != null && !miMenu.isEmpty()) {
					poblarMenu(miMenu);
				} else {
					actualizarEstado("No se encontraron productos en el menú.");
				}
			} else {
				int opcion = JOptionPane.showConfirmDialog(frame,
						"No se pudo conectar con el servidor (MainServer en puerto 40103).\n¿Deseas reintentar?",
						"Error de conexión", JOptionPane.YES_NO_OPTION, JOptionPane.ERROR_MESSAGE);
				if (opcion != JOptionPane.YES_OPTION) {
					System.exit(0);
					return;
				}
			}
		}
	}

	private void initialize() {
		frame = new JFrame("Kiosco de Autoservicio — Pollito Mey Mey");
		frame.setExtendedState(JFrame.MAXIMIZED_BOTH);
		frame.setMinimumSize(new Dimension(1100, 700));
		frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
		frame.getContentPane().setLayout(new BorderLayout(0, 0));

		// Barra superior: logo, resumen de carrito e historial de tickets
		JPanel panelNorte = new JPanel(new BorderLayout());
		panelNorte.setBackground(new Color(20, 20, 20));
		panelNorte.setBorder(new EmptyBorder(10, 20, 10, 20));

		JPanel panelHeader = new JPanel(new BorderLayout());
		panelHeader.setOpaque(false);

		JLabel lblLogo = new JLabel("🍗  POLLITO MEY MEY");
		lblLogo.setFont(new Font("SansSerif", Font.BOLD, 26));
		lblLogo.setForeground(COLOR_NARANJA);
		panelHeader.add(lblLogo, BorderLayout.WEST);

		JPanel panelAccionesHeader = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 4));
		panelAccionesHeader.setOpaque(false);

		lblResumenHeader = new JLabel("Carrito: 0 art.  |  $0.00");
		lblResumenHeader.setFont(new Font("SansSerif", Font.BOLD, 14));
		lblResumenHeader.setForeground(COLOR_VERDE);
		panelAccionesHeader.add(lblResumenHeader);

		JButton btnHistorial = new JButton("📋 Mis Tickets");
		btnHistorial.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				mostrarVentanaHistorial();
			}
		});
		panelAccionesHeader.add(btnHistorial);
		panelHeader.add(panelAccionesHeader, BorderLayout.EAST);

		panelNorte.add(panelHeader, BorderLayout.NORTH);
		panelNorte.add(crearBarraPasos(), BorderLayout.SOUTH);
		frame.getContentPane().add(panelNorte, BorderLayout.NORTH);

		// Contenido central por pasos (CardLayout)
		cardLayout = new CardLayout();
		panelPasosContenido = new JPanel(cardLayout);
		panelPasosContenido.add(crearPasoMenu(), PASO_MENU);
		panelPasosContenido.add(crearPasoCarrito(), PASO_CARRITO);
		panelPasosContenido.add(crearPasoPagar(), PASO_PAGAR);
		panelPasosContenido.add(crearPasoSeguimiento(), PASO_SEGUIMIENTO);
		frame.getContentPane().add(panelPasosContenido, BorderLayout.CENTER);

		// Barra de estado inferior
		JPanel panelEstado = new JPanel(new FlowLayout(FlowLayout.CENTER));
		panelEstado.setPreferredSize(new Dimension(0, 30));
		lblEstado = new JLabel("Conectando al servidor...");
		lblEstado.setFont(new Font("SansSerif", Font.PLAIN, 13));
		panelEstado.add(lblEstado);
		frame.getContentPane().add(panelEstado, BorderLayout.SOUTH);
	}

	private JPanel crearBarraPasos() {
		JPanel barra = new JPanel(new GridLayout(1, 4, 10, 0));
		barra.setOpaque(false);
		barra.setBorder(new EmptyBorder(12, 0, 2, 0));

		btnPaso1 = crearBotonPaso("1. Elegir Platillos");
		btnPaso2 = crearBotonPaso("2. Mi Carrito (0)");
		btnPaso3 = crearBotonPaso("3. Confirmar y Pagar");
		btnPaso4 = crearBotonPaso("4. Seguir mi Pedido");

		btnPaso1.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				mostrarPaso(PASO_MENU);
			}
		});
		btnPaso2.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				mostrarPaso(PASO_CARRITO);
			}
		});
		btnPaso3.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				irAPasoPago();
			}
		});
		btnPaso4.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				mostrarPaso(PASO_SEGUIMIENTO);
			}
		});

		barra.add(btnPaso1);
		barra.add(btnPaso2);
		barra.add(btnPaso3);
		barra.add(btnPaso4);
		return barra;
	}

	private JButton crearBotonPaso(String texto) {
		JButton btn = new JButton(texto);
		btn.setFont(new Font("SansSerif", Font.BOLD, 14));
		btn.setForeground(Color.WHITE);
		btn.setBackground(COLOR_BOTON_INACTIVO);
		btn.setFocusPainted(false);
		btn.setPreferredSize(new Dimension(0, 42));
		return btn;
	}

	private void mostrarPaso(String nombrePaso) {
		if (!nombrePaso.equals(PASO_SEGUIMIENTO)) {
			detenerSeguimientoAutomatico();
		}
		if (nombrePaso.equals(PASO_PAGAR)) {
			actualizarResumenPago();
		}
		cardLayout.show(panelPasosContenido, nombrePaso);
		actualizarEstiloPasos(nombrePaso);
	}

	private void actualizarEstiloPasos(String pasoActivo) {
		JButton[] botones = { btnPaso1, btnPaso2, btnPaso3, btnPaso4 };
		String[] nombres = { PASO_MENU, PASO_CARRITO, PASO_PAGAR, PASO_SEGUIMIENTO };

		for (int i = 0; i < botones.length; i++) {
			if (nombres[i].equals(pasoActivo)) {
				botones[i].setBackground(COLOR_NARANJA);
			} else {
				botones[i].setBackground(COLOR_BOTON_INACTIVO);
			}
		}
	}

	private void irAPasoPago() {
		if (carrito.getItems().isEmpty()) {
			JOptionPane.showMessageDialog(frame,
					"Tu carrito está vacío. Agrega al menos un platillo en el Paso 1.",
					"Carrito vacío", JOptionPane.INFORMATION_MESSAGE);
			mostrarPaso(PASO_MENU);
			return;
		}
		mostrarPaso(PASO_PAGAR);
	}

	// ==================== PASO 1: MENÚ ====================

	private JPanel crearPasoMenu() {
		JPanel contenedor = new JPanel(new BorderLayout(10, 10));
		contenedor.setBorder(new EmptyBorder(12, 16, 12, 16));

		JLabel lblTitulo = new JLabel("Paso 1: Explora el menú y agrega tus platillos");
		lblTitulo.setFont(new Font("SansSerif", Font.BOLD, 18));
		lblTitulo.setForeground(COLOR_NARANJA);
		contenedor.add(lblTitulo, BorderLayout.NORTH);

		panelMenu = new JPanel(new BorderLayout());
		contenedor.add(panelMenu, BorderLayout.CENTER);

		JPanel pie = new JPanel(new FlowLayout(FlowLayout.RIGHT));
		JButton btnIrCarrito = new JButton("Ir a Mi Carrito (Paso 2) →");
		btnIrCarrito.setFont(new Font("SansSerif", Font.BOLD, 14));
		btnIrCarrito.setBackground(COLOR_VERDE);
		btnIrCarrito.setForeground(Color.WHITE);
		btnIrCarrito.setPreferredSize(new Dimension(240, 42));
		btnIrCarrito.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				mostrarPaso(PASO_CARRITO);
			}
		});
		pie.add(btnIrCarrito);
		contenedor.add(pie, BorderLayout.SOUTH);

		return contenedor;
	}

	// ==================== PASO 2: CARRITO EDITABLE ====================

	private JPanel crearPasoCarrito() {
		JPanel contenedor = new JPanel(new BorderLayout(12, 12));
		contenedor.setBorder(new EmptyBorder(12, 16, 12, 16));

		JLabel lblTitulo = new JLabel("Paso 2: Revisa y ajusta los platillos de tu carrito");
		lblTitulo.setFont(new Font("SansSerif", Font.BOLD, 18));
		lblTitulo.setForeground(COLOR_NARANJA);
		contenedor.add(lblTitulo, BorderLayout.NORTH);

		String[] columnas = { "Platillo", "Cantidad", "P. Unitario", "Subtotal" };
		modeloCarrito = new DefaultTableModel(columnas, 0) {
			@Override
			public boolean isCellEditable(int row, int column) {
				return false;
			}
		};

		tablaCarrito = new JTable(modeloCarrito);
		tablaCarrito.setRowHeight(32);
		tablaCarrito.setFont(new Font("SansSerif", Font.PLAIN, 14));
		tablaCarrito.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
		tablaCarrito.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 14));
		tablaCarrito.getColumnModel().getColumn(0).setPreferredWidth(420);
		tablaCarrito.getColumnModel().getColumn(1).setPreferredWidth(90);
		tablaCarrito.getColumnModel().getColumn(2).setPreferredWidth(120);
		tablaCarrito.getColumnModel().getColumn(3).setPreferredWidth(120);

		contenedor.add(new JScrollPane(tablaCarrito), BorderLayout.CENTER);

		// Panel lateral derecho con acciones explícitas sobre la fila seleccionada
		JPanel panelAcciones = new JPanel(new GridLayout(5, 1, 0, 10));
		panelAcciones.setPreferredSize(new Dimension(230, 0));
		panelAcciones.setBorder(new EmptyBorder(0, 8, 0, 0));

		JButton btnSumar = new JButton("+1 Cantidad");
		btnSumar.setFont(new Font("SansSerif", Font.BOLD, 14));
		btnSumar.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				modificarCantidadSeleccionada(1);
			}
		});

		JButton btnRestar = new JButton("-1 Cantidad");
		btnRestar.setFont(new Font("SansSerif", Font.BOLD, 14));
		btnRestar.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				modificarCantidadSeleccionada(-1);
			}
		});

		JButton btnQuitar = new JButton("Quitar seleccionado");
		btnQuitar.setFont(new Font("SansSerif", Font.BOLD, 14));
		btnQuitar.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				quitarPlatilloSeleccionado();
			}
		});

		JButton btnVaciar = new JButton("Vaciar Carrito");
		btnVaciar.setFont(new Font("SansSerif", Font.BOLD, 14));
		btnVaciar.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				vaciarCarritoConConfirmacion();
			}
		});

		lblTotalCarrito = new JLabel("TOTAL: $0.00", SwingConstants.CENTER);
		lblTotalCarrito.setFont(new Font("SansSerif", Font.BOLD, 20));
		lblTotalCarrito.setForeground(COLOR_VERDE);

		panelAcciones.add(btnSumar);
		panelAcciones.add(btnRestar);
		panelAcciones.add(btnQuitar);
		panelAcciones.add(btnVaciar);
		panelAcciones.add(lblTotalCarrito);
		contenedor.add(panelAcciones, BorderLayout.EAST);

		// Navegación inferior
		JPanel pie = new JPanel(new BorderLayout());
		JButton btnSeguirPidiendo = new JButton("← Seguir pidiendo");
		btnSeguirPidiendo.setFont(new Font("SansSerif", Font.BOLD, 14));
		btnSeguirPidiendo.setPreferredSize(new Dimension(200, 42));
		btnSeguirPidiendo.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				mostrarPaso(PASO_MENU);
			}
		});

		JButton btnIrPagar = new JButton("Continuar a Pagar (Paso 3) →");
		btnIrPagar.setFont(new Font("SansSerif", Font.BOLD, 14));
		btnIrPagar.setBackground(COLOR_VERDE);
		btnIrPagar.setForeground(Color.WHITE);
		btnIrPagar.setPreferredSize(new Dimension(260, 42));
		btnIrPagar.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				irAPasoPago();
			}
		});

		pie.add(btnSeguirPidiendo, BorderLayout.WEST);
		pie.add(btnIrPagar, BorderLayout.EAST);
		contenedor.add(pie, BorderLayout.SOUTH);

		return contenedor;
	}

	private void modificarCantidadSeleccionada(int delta) {
		if (carrito.getItems().isEmpty()) {
			JOptionPane.showMessageDialog(frame, "El carrito está vacío.", "Carrito vacío",
					JOptionPane.INFORMATION_MESSAGE);
			return;
		}
		int fila = tablaCarrito.getSelectedRow();
		if (fila == -1) {
			JOptionPane.showMessageDialog(frame, "Selecciona un platillo de la tabla primero.",
					"Sin selección", JOptionPane.WARNING_MESSAGE);
			return;
		}

		DetalleOrden detalle = carrito.getItems().get(fila);
		int nuevaCantidad = detalle.getCantidad() + delta;

		if (nuevaCantidad <= 0) {
			int resp = JOptionPane.showConfirmDialog(frame,
					"La cantidad llegará a 0. ¿Deseas quitar \"" + detalle.getProducto().getNombre() + "\"?",
					"Quitar platillo", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
			if (resp != JOptionPane.YES_OPTION) {
				return;
			}
			carrito.eliminarProducto(fila);
		} else if (nuevaCantidad > 50) {
			JOptionPane.showMessageDialog(frame, "El máximo permitido por platillo es 50 unidades.",
					"Límite alcanzado", JOptionPane.WARNING_MESSAGE);
			return;
		} else {
			carrito.actualizarCantidad(fila, nuevaCantidad);
		}

		actualizarVistaCarrito();
		if (fila < tablaCarrito.getRowCount()) {
			tablaCarrito.setRowSelectionInterval(fila, fila);
		}
	}

	private void quitarPlatilloSeleccionado() {
		if (carrito.getItems().isEmpty()) {
			JOptionPane.showMessageDialog(frame, "El carrito está vacío.", "Carrito vacío",
					JOptionPane.INFORMATION_MESSAGE);
			return;
		}
		int fila = tablaCarrito.getSelectedRow();
		if (fila == -1) {
			JOptionPane.showMessageDialog(frame, "Selecciona el platillo que deseas quitar de la tabla.",
					"Sin selección", JOptionPane.WARNING_MESSAGE);
			return;
		}

		String nombre = carrito.getItems().get(fila).getProducto().getNombre();
		int respuesta = JOptionPane.showConfirmDialog(frame,
				"¿Deseas quitar \"" + nombre + "\" de tu carrito?",
				"Quitar platillo", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);

		if (respuesta == JOptionPane.YES_OPTION) {
			carrito.eliminarProducto(fila);
			actualizarVistaCarrito();
		}
	}

	private void vaciarCarritoConConfirmacion() {
		if (carrito.getItems().isEmpty()) {
			return;
		}
		int respuesta = JOptionPane.showConfirmDialog(frame,
				"¿Estás seguro de que deseas vaciar TODO tu pedido?", "Vaciar Carrito",
				JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);

		if (respuesta == JOptionPane.YES_OPTION) {
			carrito.vaciar();
			actualizarVistaCarrito();
		}
	}

	// ==================== PASO 3: CONFIRMAR Y PAGAR ====================

	private JPanel crearPasoPagar() {
		JPanel contenedor = new JPanel(new BorderLayout(12, 12));
		contenedor.setBorder(new EmptyBorder(12, 16, 12, 16));

		JLabel lblTitulo = new JLabel("Paso 3: Confirma tu resumen y realiza el pago");
		lblTitulo.setFont(new Font("SansSerif", Font.BOLD, 18));
		lblTitulo.setForeground(COLOR_NARANJA);
		contenedor.add(lblTitulo, BorderLayout.NORTH);

		txtResumenPago = new JTextArea();
		txtResumenPago.setEditable(false);
		txtResumenPago.setFont(new Font("Monospaced", Font.PLAIN, 15));
		txtResumenPago.setBorder(new EmptyBorder(16, 16, 16, 16));
		contenedor.add(new JScrollPane(txtResumenPago), BorderLayout.CENTER);

		JPanel pie = new JPanel(new BorderLayout());
		JButton btnVolverCarrito = new JButton("← Volver al Carrito");
		btnVolverCarrito.setFont(new Font("SansSerif", Font.BOLD, 14));
		btnVolverCarrito.setPreferredSize(new Dimension(200, 46));
		btnVolverCarrito.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				mostrarPaso(PASO_CARRITO);
			}
		});

		btnPagar = new JButton("Confirmar y Pagar");
		btnPagar.setFont(new Font("SansSerif", Font.BOLD, 16));
		btnPagar.setBackground(COLOR_VERDE);
		btnPagar.setForeground(Color.WHITE);
		btnPagar.setPreferredSize(new Dimension(260, 46));
		btnPagar.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				procesarPago();
			}
		});

		pie.add(btnVolverCarrito, BorderLayout.WEST);
		pie.add(btnPagar, BorderLayout.EAST);
		contenedor.add(pie, BorderLayout.SOUTH);

		return contenedor;
	}

	private void actualizarResumenPago() {
		StringBuilder sb = new StringBuilder();
		sb.append("==================================================\n");
		sb.append("             RESUMEN DE TU PEDIDO\n");
		sb.append("==================================================\n\n");

		if (carrito.getItems().isEmpty()) {
			sb.append("No hay platillos en tu orden.\n");
		} else {
			for (DetalleOrden d : carrito.getItems()) {
				sb.append(d.getCantidad()).append("x ")
						.append(d.getProducto().getNombre())
						.append("  (c/u $").append(String.format("%.2f", d.getProducto().getPrecioBase())).append(")")
						.append("  ->  $").append(String.format("%.2f", d.calcularSubtotal())).append("\n");
			}
			sb.append("\n--------------------------------------------------\n");
			sb.append("TOTAL A PAGAR: $").append(String.format("%.2f", carrito.calcularTotal())).append("\n");
			sb.append("==================================================\n");
		}
		txtResumenPago.setText(sb.toString());
	}

	private void procesarPago() {
		if (carrito.getItems().isEmpty()) {
			JOptionPane.showMessageDialog(frame, "Tu carrito está vacío.", "Error",
					JOptionPane.WARNING_MESSAGE);
			return;
		}

		btnPagar.setEnabled(false);
		btnPagar.setText("Procesando...");

		Orden ordenAEnviar = carrito;
		new Thread(new Runnable() {
			public void run() {
				int folioGenerado = controlador.enviarOrden(ordenAEnviar);

				SwingUtilities.invokeLater(new Runnable() {
					public void run() {
						btnPagar.setEnabled(true);
						btnPagar.setText("Confirmar y Pagar");

						if (folioGenerado > 0) {
							carrito = new Orden(0);
							actualizarVistaCarrito();
							txtFolio.setText(String.valueOf(folioGenerado));
							mostrarPaso(PASO_SEGUIMIENTO);
							consultarFolioEnPantalla();
						}
					}
				});
			}
		}).start();
	}

	// ==================== PASO 4: SEGUIMIENTO DIRECTO ====================

	private JPanel crearPasoSeguimiento() {
		JPanel contenedor = new JPanel(new BorderLayout(12, 12));
		contenedor.setBorder(new EmptyBorder(12, 16, 12, 16));

		JPanel panelSuperior = new JPanel(new BorderLayout(8, 8));
		JLabel lblTitulo = new JLabel("Paso 4: Seguimiento de tu pedido en tiempo real");
		lblTitulo.setFont(new Font("SansSerif", Font.BOLD, 18));
		lblTitulo.setForeground(COLOR_NARANJA);
		panelSuperior.add(lblTitulo, BorderLayout.NORTH);

		JPanel barraBusqueda = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
		barraBusqueda.add(new JLabel("Número de Folio:"));

		txtFolio = new JTextField(10);
		txtFolio.setFont(new Font("SansSerif", Font.BOLD, 14));
		barraBusqueda.add(txtFolio);

		btnConsultarFolio = new JButton("Consultar Estado");
		btnConsultarFolio.setBackground(COLOR_NARANJA);
		btnConsultarFolio.setForeground(Color.WHITE);
		btnConsultarFolio.setFont(new Font("SansSerif", Font.BOLD, 14));
		btnConsultarFolio.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				consultarFolioEnPantalla();
			}
		});
		barraBusqueda.add(btnConsultarFolio);

		JButton btnTickets = new JButton("📋 Mis Tickets");
		btnTickets.setFont(new Font("SansSerif", Font.PLAIN, 13));
		btnTickets.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				mostrarVentanaHistorial();
			}
		});
		barraBusqueda.add(btnTickets);

		panelSuperior.add(barraBusqueda, BorderLayout.CENTER);
		contenedor.add(panelSuperior, BorderLayout.NORTH);

		// Centro: indicadores visuales de los 3 estados + tiempo estimado + detalle textual
		JPanel centro = new JPanel(new BorderLayout(12, 12));

		JPanel panelEstadosWrapper = new JPanel(new BorderLayout(0, 8));
		JPanel panelEstados = new JPanel(new GridLayout(1, 3, 14, 0));
		panelEstados.setPreferredSize(new Dimension(0, 95));
		lblBadgePendiente = crearBadgeEstado("1. PENDIENTE");
		lblBadgePreparacion = crearBadgeEstado("2. EN PREPARACIÓN");
		lblBadgeEntregado = crearBadgeEstado("3. ENTREGADO");
		panelEstados.add(lblBadgePendiente);
		panelEstados.add(lblBadgePreparacion);
		panelEstados.add(lblBadgeEntregado);
		panelEstadosWrapper.add(panelEstados, BorderLayout.CENTER);

		lblTiempoEstimado = new JLabel(
				"Ingresa tu folio para ver el estado y tiempo estimado de tu pedido.",
				SwingConstants.CENTER);
		lblTiempoEstimado.setFont(new Font("SansSerif", Font.BOLD, 13));
		lblTiempoEstimado.setForeground(new Color(180, 180, 180));
		panelEstadosWrapper.add(lblTiempoEstimado, BorderLayout.SOUTH);

		centro.add(panelEstadosWrapper, BorderLayout.NORTH);

		txtDetalleRastreo = new JTextArea(
				"Ingresa tu número de folio arriba y presiona \"Consultar Estado\" para ver el avance de tu orden.");
		txtDetalleRastreo.setEditable(false);
		txtDetalleRastreo.setFont(new Font("Monospaced", Font.PLAIN, 15));
		txtDetalleRastreo.setBorder(new EmptyBorder(16, 16, 16, 16));
		centro.add(new JScrollPane(txtDetalleRastreo), BorderLayout.CENTER);

		contenedor.add(centro, BorderLayout.CENTER);

		JPanel pie = new JPanel(new FlowLayout(FlowLayout.LEFT));
		JButton btnNuevoPedido = new JButton("← Hacer otro pedido (Ir al Menú)");
		btnNuevoPedido.setFont(new Font("SansSerif", Font.BOLD, 14));
		btnNuevoPedido.setPreferredSize(new Dimension(280, 42));
		btnNuevoPedido.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				mostrarPaso(PASO_MENU);
			}
		});
		pie.add(btnNuevoPedido);
		contenedor.add(pie, BorderLayout.SOUTH);

		return contenedor;
	}

	private JLabel crearBadgeEstado(String texto) {
		JLabel lbl = new JLabel(texto, SwingConstants.CENTER);
		lbl.setOpaque(true);
		lbl.setBackground(COLOR_TARJETA);
		lbl.setForeground(new Color(140, 140, 140));
		lbl.setFont(new Font("SansSerif", Font.BOLD, 16));
		lbl.setBorder(new LineBorder(new Color(70, 70, 70), 2, true));
		return lbl;
	}

	private void consultarFolioEnPantalla() {
		String texto = txtFolio.getText();
		if (texto == null || texto.trim().isEmpty()) {
			JOptionPane.showMessageDialog(frame, "Ingresa un número de folio para consultar.",
					"Folio vacío", JOptionPane.WARNING_MESSAGE);
			return;
		}

		final int folio;
		try {
			folio = Integer.parseInt(texto.trim());
		} catch (NumberFormatException ex) {
			JOptionPane.showMessageDialog(frame, "Por favor, ingresa un número de folio válido (solo enteros).",
					"Error de formato", JOptionPane.ERROR_MESSAGE);
			return;
		}

		if (folio <= 0) {
			JOptionPane.showMessageDialog(frame, "El número de folio debe ser mayor a 0.",
					"Folio inválido", JOptionPane.WARNING_MESSAGE);
			return;
		}

		btnConsultarFolio.setEnabled(false);
		btnConsultarFolio.setText("Consultando...");
		if (folio != folioEnSeguimiento) {
			estadoSeguimientoActual = "";
			segundosRestantesSeguimiento = 0;
		}
		folioEnSeguimiento = folio;

		consultarEstadoEnSegundoPlano(folio, true);
	}

	private void consultarEstadoEnSegundoPlano(final int folio, final boolean iniciarAutoRefresco) {
		new Thread(new Runnable() {
			public void run() {
				String respuesta = controlador.consultarEstadoPedido(folio);
				SwingUtilities.invokeLater(new Runnable() {
					public void run() {
						btnConsultarFolio.setEnabled(true);
						btnConsultarFolio.setText("Consultar Estado");
						txtDetalleRastreo.setText(respuesta);
						actualizarBadgesSeguimiento(respuesta);

						if (respuesta != null && respuesta.toLowerCase().contains("entregado")) {
							detenerSeguimientoAutomatico();
						} else if (iniciarAutoRefresco && respuesta != null
								&& (respuesta.toLowerCase().contains("pendiente")
										|| respuesta.toLowerCase().replace("ó", "o").contains("preparacion"))) {
							iniciarSeguimientoAutomatico(folio);
						}
					}
				});
			}
		}).start();
	}

	private void iniciarSeguimientoAutomatico(int folio) {
		detenerSeguimientoAutomatico();
		folioEnSeguimiento = folio;
		timerSeguimientoAuto = new Timer(2000, new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent e) {
				if (folioEnSeguimiento > 0) {
					consultarEstadoEnSegundoPlano(folioEnSeguimiento, false);
				}
			}
		});
		timerSeguimientoAuto.setRepeats(true);
		timerSeguimientoAuto.start();

		timerCuentaRegresivaSeguimiento = new Timer(1000, new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent e) {
				if (segundosRestantesSeguimiento > 0) {
					segundosRestantesSeguimiento--;
					actualizarTextoContadorSeguimiento();
					if (segundosRestantesSeguimiento == 0 && folioEnSeguimiento > 0) {
						consultarEstadoEnSegundoPlano(folioEnSeguimiento, false);
					}
				}
			}
		});
		timerCuentaRegresivaSeguimiento.setRepeats(true);
		timerCuentaRegresivaSeguimiento.start();
	}

	private void detenerSeguimientoAutomatico() {
		if (timerSeguimientoAuto != null) {
			timerSeguimientoAuto.stop();
			timerSeguimientoAuto = null;
		}
		if (timerCuentaRegresivaSeguimiento != null) {
			timerCuentaRegresivaSeguimiento.stop();
			timerCuentaRegresivaSeguimiento = null;
		}
	}

	private void actualizarTextoContadorSeguimiento() {
		if ("pendiente".equals(estadoSeguimientoActual)) {
			lblTiempoEstimado.setText("⏳ Tu orden pasa a cocina en " + segundosRestantesSeguimiento + "s");
			lblTiempoEstimado.setForeground(COLOR_AZUL);
		} else if ("preparacion".equals(estadoSeguimientoActual)) {
			lblTiempoEstimado.setText("🍳 Preparando tu orden — lista en " + segundosRestantesSeguimiento + "s");
			lblTiempoEstimado.setForeground(COLOR_NARANJA);
		}
	}

	private void actualizarBadgesSeguimiento(String respuesta) {
		resetearBadge(lblBadgePendiente);
		resetearBadge(lblBadgePreparacion);
		resetearBadge(lblBadgeEntregado);

		if (respuesta == null) {
			return;
		}
		String texto = respuesta.toLowerCase().replace("ó", "o");
		if (texto.contains("entregado")) {
			estadoSeguimientoActual = "entregado";
			segundosRestantesSeguimiento = 0;
			resaltarBadge(lblBadgeEntregado, COLOR_VERDE);
			lblTiempoEstimado.setText("✅ ¡Tu pedido está listo para recoger en mostrador!");
			lblTiempoEstimado.setForeground(COLOR_VERDE);
		} else if (texto.contains("preparacion")) {
			if (!"preparacion".equals(estadoSeguimientoActual)) {
				estadoSeguimientoActual = "preparacion";
				segundosRestantesSeguimiento = 15;
			}
			resaltarBadge(lblBadgePreparacion, COLOR_NARANJA);
			actualizarTextoContadorSeguimiento();
		} else if (texto.contains("pendiente")) {
			if (!"pendiente".equals(estadoSeguimientoActual)) {
				estadoSeguimientoActual = "pendiente";
				segundosRestantesSeguimiento = 5;
			}
			resaltarBadge(lblBadgePendiente, COLOR_AZUL);
			actualizarTextoContadorSeguimiento();
		} else {
			estadoSeguimientoActual = "";
			segundosRestantesSeguimiento = 0;
			lblTiempoEstimado.setText("No se encontró un pedido activo con ese folio.");
			lblTiempoEstimado.setForeground(new Color(180, 180, 180));
		}
	}

	private void resetearBadge(JLabel badge) {
		badge.setBackground(COLOR_TARJETA);
		badge.setForeground(new Color(140, 140, 140));
		badge.setBorder(new LineBorder(new Color(70, 70, 70), 2, true));
	}

	private void resaltarBadge(JLabel badge, Color color) {
		badge.setBackground(mezclarColor(COLOR_TARJETA, color, 0.24));
		badge.setForeground(Color.WHITE);
		badge.setBorder(new LineBorder(color, 3, true));
	}

	private Color mezclarColor(Color base, Color acento, double proporcion) {
		int r = (int) Math.round(base.getRed() * (1 - proporcion) + acento.getRed() * proporcion);
		int g = (int) Math.round(base.getGreen() * (1 - proporcion) + acento.getGreen() * proporcion);
		int b = (int) Math.round(base.getBlue() * (1 - proporcion) + acento.getBlue() * proporcion);
		return new Color(r, g, b);
	}

	// ==================== MENÚ Y DIÁLOGO DE PLATILLO ====================

	public void poblarMenu(List<Producto> listaProductos) {
		this.menuCompleto = listaProductos;
		this.botonesCategoria.clear();

		panelMenu.removeAll();
		panelMenu.setLayout(new BorderLayout(14, 0));

		JPanel sidebarWrapper = new JPanel(new BorderLayout());
		sidebarWrapper.setPreferredSize(new Dimension(200, 0));
		sidebarWrapper.setBorder(new EmptyBorder(6, 0, 6, 0));

		JPanel sidebarCategorias = new JPanel(new GridLayout(0, 1, 0, 8));

		Set<String> categorias = new LinkedHashSet<>();
		for (Producto p : listaProductos) {
			if (p.getCategoria() != null && !p.getCategoria().isEmpty()) {
				categorias.add(p.getCategoria());
			}
		}

		JButton btnTodos = crearBotonCategoria("TODO EL MENÚ", "Todos");
		sidebarCategorias.add(btnTodos);
		botonesCategoria.put("Todos", btnTodos);

		for (String cat : categorias) {
			JButton btnCat = crearBotonCategoria(cat.toUpperCase(), cat);
			sidebarCategorias.add(btnCat);
			botonesCategoria.put(cat, btnCat);
		}

		sidebarWrapper.add(sidebarCategorias, BorderLayout.NORTH);

		panelCentralProductos = new JPanel(new GridLayout(0, 3, 14, 14));
		panelCentralProductos.setBorder(new EmptyBorder(6, 6, 12, 6));

		JPanel gridWrapper = new JPanel(new BorderLayout());
		gridWrapper.add(panelCentralProductos, BorderLayout.NORTH);

		JScrollPane scrollProductos = new JScrollPane(gridWrapper);
		scrollProductos.setBorder(BorderFactory.createEmptyBorder());
		scrollProductos.getVerticalScrollBar().setUnitIncrement(18);

		panelMenu.add(sidebarWrapper, BorderLayout.WEST);
		panelMenu.add(scrollProductos, BorderLayout.CENTER);

		mostrarProductosPorCategoria("Todos");
	}

	private JButton crearBotonCategoria(String texto, String categoriaKey) {
		JButton btn = new JButton(texto);
		btn.setFont(new Font("SansSerif", Font.BOLD, 13));
		btn.setForeground(Color.WHITE);
		btn.setBackground(COLOR_BOTON_INACTIVO);
		btn.setFocusPainted(false);
		btn.setPreferredSize(new Dimension(190, 48));
		btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		btn.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				mostrarProductosPorCategoria(categoriaKey);
			}
		});
		return btn;
	}

	private void actualizarEstiloCategorias(String categoriaActiva) {
		for (Map.Entry<String, JButton> entry : botonesCategoria.entrySet()) {
			if (entry.getKey().equals(categoriaActiva)) {
				entry.getValue().setBackground(COLOR_NARANJA);
			} else {
				entry.getValue().setBackground(COLOR_BOTON_INACTIVO);
			}
		}
	}

	private void mostrarProductosPorCategoria(String categoria) {
		actualizarEstiloCategorias(categoria);
		panelCentralProductos.removeAll();

		for (Producto p : menuCompleto) {
			if (categoria.equals("Todos") || (p.getCategoria() != null && p.getCategoria().equals(categoria))) {
				ImageIcon icono = ImageManager.getIcono(p.getNombre());
				JButton btnProducto = new JButton("<html><center>"
						+ "<div style='width:185px; font-size:12px; font-weight:bold; color:#F0F0F0;'>" + p.getNombre() + "</div>"
						+ "<div style='margin-top:4px; font-size:13px; color:#4CAF50;'><b>$" + String.format("%.2f", p.getPrecioBase()) + "</b></div>"
						+ "</center></html>", icono);

				btnProducto.setVerticalTextPosition(SwingConstants.BOTTOM);
				btnProducto.setHorizontalTextPosition(SwingConstants.CENTER);
				btnProducto.setIconTextGap(10);
				btnProducto.setPreferredSize(new Dimension(240, 195));
				btnProducto.setBackground(COLOR_TARJETA);
				btnProducto.setFocusPainted(false);
				btnProducto.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				btnProducto.setBorder(BorderFactory.createCompoundBorder(
						new LineBorder(new Color(62, 62, 62), 1, true),
						new EmptyBorder(12, 10, 12, 10)));

				btnProducto.addActionListener(new ActionListener() {
					public void actionPerformed(ActionEvent e) {
						abrirDialogoProducto(p);
					}
				});
				panelCentralProductos.add(btnProducto);
			}
		}

		panelCentralProductos.revalidate();
		panelCentralProductos.repaint();
	}

	private void abrirDialogoProducto(Producto p) {
		JPanel panelPopUp = new JPanel();
		panelPopUp.setLayout(new BoxLayout(panelPopUp, BoxLayout.Y_AXIS));

		JLabel lblNombre = new JLabel(p.getNombre());
		lblNombre.setFont(new Font("SansSerif", Font.BOLD, 16));
		lblNombre.setForeground(COLOR_NARANJA);
		lblNombre.setAlignmentX(Component.LEFT_ALIGNMENT);
		panelPopUp.add(lblNombre);
		panelPopUp.add(Box.createVerticalStrut(10));

		JLabel lblDescripcion = new JLabel("<html><div style='width: 250px;'>" + p.getDescripcion() + "</div></html>");
		lblDescripcion.setFont(new Font("SansSerif", Font.PLAIN, 12));
		lblDescripcion.setAlignmentX(Component.LEFT_ALIGNMENT);
		panelPopUp.add(lblDescripcion);
		panelPopUp.add(Box.createVerticalStrut(15));

		JLabel lblCantidad = new JLabel("¿Cuántas porciones deseas?");
		lblCantidad.setFont(new Font("SansSerif", Font.PLAIN, 12));
		panelPopUp.add(lblCantidad);

		JSpinner spinnerCantidad = new JSpinner(new SpinnerNumberModel(1, 1, 50, 1));
		spinnerCantidad.setMaximumSize(new Dimension(250, 30));
		spinnerCantidad.setAlignmentX(Component.LEFT_ALIGNMENT);
		panelPopUp.add(spinnerCantidad);
		panelPopUp.add(Box.createVerticalStrut(10));

		JLabel lblCliente = new JLabel("Tipo de Cliente:");
		lblCliente.setFont(new Font("SansSerif", Font.PLAIN, 12));
		panelPopUp.add(lblCliente);

		JComboBox<String> comboCliente = new JComboBox<>(new String[] { "Público General", "Estudiante (15% OFF)" });
		comboCliente.setMaximumSize(new Dimension(250, 30));
		comboCliente.setAlignmentX(Component.LEFT_ALIGNMENT);
		panelPopUp.add(comboCliente);
		panelPopUp.add(Box.createVerticalStrut(10));

		JComboBox<String> comboExtras = null;
		if (permiteExtras(p)) {
			JLabel lblExtras = new JLabel("¿Cómo deseas prepararlo?");
			lblExtras.setFont(new Font("SansSerif", Font.PLAIN, 12));
			panelPopUp.add(lblExtras);

			String[] opcionesExtras = { "Solo", "+ Queso ($15)", "Agrandar ($25)", "Agrandado con Queso ($40)" };
			comboExtras = new JComboBox<>(opcionesExtras);
			comboExtras.setMaximumSize(new Dimension(250, 30));
			comboExtras.setAlignmentX(Component.LEFT_ALIGNMENT);
			panelPopUp.add(comboExtras);
		}

		int result = JOptionPane.showConfirmDialog(frame, panelPopUp,
				"Detalles del Platillo", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

		if (result == JOptionPane.OK_OPTION) {
			int cant = (Integer) spinnerCantidad.getValue();
			Producto platilloFinal = new Producto(
					p.getId(),
					p.getNombre(),
					p.getDescripcion(),
					p.getPrecioBase(),
					p.getCategoria());

			// Aplicar STRATEGY (Descuentos)
			if (comboCliente.getSelectedIndex() == 1) {
				platilloFinal.setDescuento(new DescuentoEstudiante());
			} else {
				platilloFinal.setDescuento(new PrecioNormal());
			}

			// Aplicar DECORATOR (Extras)
			if (comboExtras != null) {
				int sel = comboExtras.getSelectedIndex();
				if (sel == 1) {
					platilloFinal = new ExtraQueso(platilloFinal);
				} else if (sel == 2) {
					platilloFinal = new AgrandarCombo(platilloFinal);
				} else if (sel == 3) {
					platilloFinal = new AgrandarCombo(new ExtraQueso(platilloFinal));
				}
			}

			carrito.agregarProducto(platilloFinal, cant);
			actualizarVistaCarrito();
			actualizarEstado("Agregado al carrito: " + cant + "x " + platilloFinal.getNombre());
		}
	}

	private boolean permiteExtras(Producto p) {
		String cat = p.getCategoria();
		if (cat == null) {
			return false;
		}
		if (cat.equals("Bebidas") || cat.equals("Paquetes")) {
			return false;
		}
		if (p.getNombre().contains("Popcorn") || p.getNombre().contains("Nuggets")) {
			return false;
		}
		return true;
	}

	private void actualizarVistaCarrito() {
		modeloCarrito.setRowCount(0);
		int totalUnidades = 0;

		for (DetalleOrden d : carrito.getItems()) {
			totalUnidades = totalUnidades + d.getCantidad();
			modeloCarrito.addRow(new Object[] {
					d.getProducto().getNombre(),
					d.getCantidad(),
					"$" + String.format("%.2f", d.getProducto().getPrecioBase()),
					"$" + String.format("%.2f", d.calcularSubtotal())
			});
		}

		double total = carrito.calcularTotal();
		lblTotalCarrito.setText("TOTAL: $" + String.format("%.2f", total));
		lblResumenHeader.setText("Carrito: " + totalUnidades + " art.  |  $" + String.format("%.2f", total));
		btnPaso2.setText("2. Mi Carrito (" + totalUnidades + ")");
	}

	/**
	 * Muestra un mensaje informativo temporal en la barra inferior y lo desvanece
	 * suavemente después de unos segundos. Si es un mensaje de error, permanece fijo.
	 */
	public void actualizarEstado(String mensaje) {
		if (mensaje != null && (mensaje.toLowerCase().contains("error")
				|| mensaje.toLowerCase().contains("sin conexión")
				|| mensaje.toLowerCase().contains("no hay conexión")
				|| mensaje.toLowerCase().contains("se perdió"))) {
			actualizarEstadoError(mensaje);
			return;
		}
		detenerDesvanecerEstado();
		lblEstado.setForeground(new Color(220, 220, 220));
		lblEstado.setText(mensaje);

		final Color colorInicial = new Color(220, 220, 220);
		final Color colorFondo = lblEstado.getParent() != null ? lblEstado.getParent().getBackground() : new Color(60, 63, 65);
		final int[] paso = { 0 };
		final int totalPasos = 12;

		timerDesvanecerEstado = new Timer(50, null);
		timerDesvanecerEstado.setInitialDelay(3500);
		timerDesvanecerEstado.addActionListener(new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent e) {
				paso[0]++;
				double t = (double) paso[0] / totalPasos;
				if (t >= 1.0) {
					lblEstado.setText(" ");
					lblEstado.setForeground(colorInicial);
					detenerDesvanecerEstado();
				} else {
					lblEstado.setForeground(mezclarColor(colorInicial, colorFondo, t));
				}
			}
		});
		timerDesvanecerEstado.start();
	}

	/**
	 * Muestra un mensaje de error persistente en la barra inferior hasta que se
	 * resuelva o llegue un nuevo aviso exitoso.
	 */
	public void actualizarEstadoError(String mensaje) {
		detenerDesvanecerEstado();
		lblEstado.setForeground(new Color(244, 67, 54));
		lblEstado.setText(mensaje);
	}

	private void detenerDesvanecerEstado() {
		if (timerDesvanecerEstado != null) {
			timerDesvanecerEstado.stop();
			timerDesvanecerEstado = null;
		}
	}

	public void mostrarTicketDigital(String contenidoTicket, String titulo) {
		JDialog dialogTicket = new JDialog(frame, titulo, true);
		dialogTicket.setSize(600, 580);
		dialogTicket.setLocationRelativeTo(frame);
		dialogTicket.getContentPane().setLayout(new BorderLayout());

		JTextArea txtRecibo = new JTextArea(contenidoTicket);
		txtRecibo.setEditable(false);
		txtRecibo.setFont(new Font("Monospaced", Font.PLAIN, 13));
		txtRecibo.setBackground(new Color(253, 253, 230));
		txtRecibo.setForeground(Color.BLACK);
		txtRecibo.setBorder(new EmptyBorder(20, 20, 20, 20));

		dialogTicket.getContentPane().add(new JScrollPane(txtRecibo), BorderLayout.CENTER);

		JButton btnCerrar = new JButton("Entendido");
		btnCerrar.setBackground(COLOR_VERDE);
		btnCerrar.setForeground(Color.WHITE);
		btnCerrar.setFont(new Font("SansSerif", Font.BOLD, 14));
		btnCerrar.setPreferredSize(new Dimension(0, 45));
		btnCerrar.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				dialogTicket.dispose();
			}
		});

		dialogTicket.getContentPane().add(btnCerrar, BorderLayout.SOUTH);
		dialogTicket.setVisible(true);
	}

	private void mostrarVentanaHistorial() {
		JDialog dialogHistorial = new JDialog(frame, "Historial de Tickets Locales", true);
		dialogHistorial.setSize(500, 400);
		dialogHistorial.setLocationRelativeTo(frame);
		dialogHistorial.getContentPane().setLayout(new BorderLayout(10, 10));

		String[] columnas = { "Archivo de Ticket", "Folio Detectado" };
		DefaultTableModel modeloTabla = new DefaultTableModel(columnas, 0) {
			@Override
			public boolean isCellEditable(int row, int column) {
				return false;
			}
		};

		JTable tablaTickets = new JTable(modeloTabla);
		tablaTickets.setRowHeight(25);
		tablaTickets.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
		tablaTickets.getTableHeader().setReorderingAllowed(false);
		tablaTickets.getTableHeader().setResizingAllowed(false);

		File carpetaTickets = new File("tickets");
		if (carpetaTickets.exists() && carpetaTickets.isDirectory()) {
			File[] archivos = carpetaTickets.listFiles(new FilenameFilter() {
				@Override
				public boolean accept(File dir, String name) {
					return name.startsWith("Ticket_") && name.endsWith(".txt");
				}
			});
			if (archivos != null) {
				for (File archivo : archivos) {
					String nombre = archivo.getName();
					String folio = nombre.replace("Ticket_", "").replace(".txt", "");
					modeloTabla.addRow(new Object[] { nombre, "Folio #" + folio });
				}
			}
		}

		if (modeloTabla.getRowCount() == 0) {
			modeloTabla.addRow(new Object[] { "No se encontraron tickets hoy", "-" });
			tablaTickets.setEnabled(false);
		}

		dialogHistorial.getContentPane().add(new JScrollPane(tablaTickets), BorderLayout.CENTER);

		JButton btnCargar = new JButton("Ver Contenido del Ticket");
		btnCargar.setFont(new Font("SansSerif", Font.BOLD, 14));
		btnCargar.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				int filaSeleccionada = tablaTickets.getSelectedRow();
				if (filaSeleccionada == -1 || !tablaTickets.isEnabled()) {
					JOptionPane.showMessageDialog(dialogHistorial, "Selecciona un ticket válido de la lista.");
					return;
				}

				String nombreArchivo = (String) modeloTabla.getValueAt(filaSeleccionada, 0);
				File archivoTicket = new File("tickets/" + nombreArchivo);

				StringBuilder contenido = new StringBuilder();
				try (BufferedReader br = new BufferedReader(new FileReader(archivoTicket))) {
					String linea;
					while ((linea = br.readLine()) != null) {
						contenido.append(linea).append("\n");
					}
					mostrarTicketDigital(contenido.toString(), "Visualizador de Ticket: " + nombreArchivo);
				} catch (Exception ex) {
					JOptionPane.showMessageDialog(dialogHistorial, "Error al abrir el archivo: " + ex.getMessage());
				}
			}
		});

		dialogHistorial.getContentPane().add(btnCargar, BorderLayout.SOUTH);
		dialogHistorial.setVisible(true);
	}
}
