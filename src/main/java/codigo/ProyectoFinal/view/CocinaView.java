package codigo.ProyectoFinal.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.EventQueue;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Toolkit;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.swing.DefaultListModel;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;

import com.formdev.flatlaf.FlatDarkLaf;

/**
 * Monitor de Cocina (Patrón Observer).
 * Muestra las órdenes en los 3 estados del Patrón State con cuenta regresiva
 * en vivo (5s / 15s) y actualización automática en tiempo real.
 */
public class CocinaView {

    private static final Color COLOR_AZUL = new Color(33, 150, 243);
    private static final Color COLOR_NARANJA = new Color(255, 152, 0);
    private static final Color COLOR_VERDE = new Color(76, 175, 80);

    private JFrame frame;
    private DefaultListModel<String> modeloPendientes;
    private DefaultListModel<String> modeloPreparacion;
    private DefaultListModel<String> modeloListos;
    private JLabel lblConexion;

    // Mapas folio -> segundos restantes para mostrar cuenta regresiva en vivo
    private final Map<String, Integer> pendientesSegundos = new LinkedHashMap<>();
    private final Map<String, Integer> preparacionSegundos = new LinkedHashMap<>();

    public static void main(String[] args) {
        try { FlatDarkLaf.setup(); } catch (Exception ex) {}
        EventQueue.invokeLater(() -> {
            try {
                CocinaView window = new CocinaView();
                window.frame.setVisible(true);
            } catch (Exception e) {
                e.printStackTrace();
            }
        });
    }

    public CocinaView() {
        initialize();
        iniciarTemporizadorCuentaRegresiva();
        conectarAlServidor();
    }

    private void initialize() {
        frame = new JFrame("MeyMey - Monitor de Cocina");
        frame.setBounds(100, 100, 1050, 620);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.getContentPane().setLayout(new BorderLayout(0, 8));

        JPanel panelColumnas = new JPanel(new GridLayout(1, 3, 12, 0));
        panelColumnas.setBorder(new EmptyBorder(10, 12, 0, 12));

        // Columna 1: Pendiente (5s)
        JPanel panelPend = new JPanel(new BorderLayout(0, 6));
        JLabel lblPend = new JLabel("1. PENDIENTE", SwingConstants.CENTER);
        lblPend.setFont(new Font("SansSerif", Font.BOLD, 24));
        lblPend.setForeground(COLOR_AZUL);
        panelPend.add(lblPend, BorderLayout.NORTH);

        modeloPendientes = new DefaultListModel<>();
        JList<String> listaPendientes = new JList<>(modeloPendientes);
        listaPendientes.setFont(new Font("SansSerif", Font.BOLD, 28));
        listaPendientes.setForeground(COLOR_AZUL);
        panelPend.add(new JScrollPane(listaPendientes), BorderLayout.CENTER);

        // Columna 2: En preparación (15s)
        JPanel panelPrep = new JPanel(new BorderLayout(0, 6));
        JLabel lblPrep = new JLabel("2. EN PREPARACIÓN", SwingConstants.CENTER);
        lblPrep.setFont(new Font("SansSerif", Font.BOLD, 24));
        lblPrep.setForeground(COLOR_NARANJA);
        panelPrep.add(lblPrep, BorderLayout.NORTH);

        modeloPreparacion = new DefaultListModel<>();
        JList<String> listaPrep = new JList<>(modeloPreparacion);
        listaPrep.setFont(new Font("SansSerif", Font.BOLD, 28));
        listaPrep.setForeground(COLOR_NARANJA);
        panelPrep.add(new JScrollPane(listaPrep), BorderLayout.CENTER);

        // Columna 3: Entregado
        JPanel panelListos = new JPanel(new BorderLayout(0, 6));
        JLabel lblListos = new JLabel("3. ENTREGADO", SwingConstants.CENTER);
        lblListos.setFont(new Font("SansSerif", Font.BOLD, 24));
        lblListos.setForeground(COLOR_VERDE);
        panelListos.add(lblListos, BorderLayout.NORTH);

        modeloListos = new DefaultListModel<>();
        JList<String> listaListos = new JList<>(modeloListos);
        listaListos.setFont(new Font("SansSerif", Font.BOLD, 28));
        listaListos.setForeground(COLOR_VERDE);
        panelListos.add(new JScrollPane(listaListos), BorderLayout.CENTER);

        panelColumnas.add(panelPend);
        panelColumnas.add(panelPrep);
        panelColumnas.add(panelListos);
        frame.getContentPane().add(panelColumnas, BorderLayout.CENTER);

        lblConexion = new JLabel("Conectando al servidor...", SwingConstants.CENTER);
        lblConexion.setFont(new Font("SansSerif", Font.PLAIN, 13));
        lblConexion.setForeground(new Color(180, 180, 180));
        lblConexion.setBorder(new EmptyBorder(4, 12, 8, 12));
        frame.getContentPane().add(lblConexion, BorderLayout.SOUTH);
    }

    private void iniciarTemporizadorCuentaRegresiva() {
        Timer timer = new Timer(1000, e -> {
            boolean cambioPend = false;
            for (Map.Entry<String, Integer> entry : pendientesSegundos.entrySet()) {
                if (entry.getValue() > 0) {
                    entry.setValue(entry.getValue() - 1);
                    cambioPend = true;
                }
            }
            if (cambioPend) {
                refrescarLista(modeloPendientes, pendientesSegundos);
            }

            boolean cambioPrep = false;
            for (Map.Entry<String, Integer> entry : preparacionSegundos.entrySet()) {
                if (entry.getValue() > 0) {
                    entry.setValue(entry.getValue() - 1);
                    cambioPrep = true;
                }
            }
            if (cambioPrep) {
                refrescarLista(modeloPreparacion, preparacionSegundos);
            }
        });
        timer.setRepeats(true);
        timer.start();
    }

    private void refrescarLista(DefaultListModel<String> modelo, Map<String, Integer> mapa) {
        modelo.clear();
        for (Map.Entry<String, Integer> entry : mapa.entrySet()) {
            modelo.addElement("Ticket #" + entry.getKey() + " (" + entry.getValue() + "s)");
        }
    }

    private void conectarAlServidor() {
        Thread hilo = new Thread(() -> {
            while (true) {
                Socket socket = null;
                ObjectOutputStream out = null;
                ObjectInputStream in = null;

                try {
                    SwingUtilities.invokeLater(() -> {
                        lblConexion.setText("Conectando con el servidor en puerto 40103...");
                        lblConexion.setForeground(COLOR_NARANJA);
                    });
                    socket = new Socket("localhost", 40103);
                    out = new ObjectOutputStream(socket.getOutputStream());
                    in = new ObjectInputStream(socket.getInputStream());

                    out.writeObject("CONECTAR_MONITOR_COCINA");
                    out.flush();

                    SwingUtilities.invokeLater(() -> {
                        lblConexion.setText("Conectado en tiempo real al servidor");
                        lblConexion.setForeground(COLOR_VERDE);
                    });

                    while (true) {
                        String aviso = (String) in.readObject();
                        String[] partes = aviso.split(":", 2);
                        if (partes.length < 2) {
                            continue;
                        }
                        String folio = partes[1].trim();

                        SwingUtilities.invokeLater(() -> {
                            if (aviso.startsWith("PENDIENTE:")) {
                                pendientesSegundos.put(folio, 5);
                                refrescarLista(modeloPendientes, pendientesSegundos);
                            } else if (aviso.startsWith("PREPARANDO:")) {
                                pendientesSegundos.remove(folio);
                                refrescarLista(modeloPendientes, pendientesSegundos);
                                preparacionSegundos.put(folio, 15);
                                refrescarLista(modeloPreparacion, preparacionSegundos);
                            } else if (aviso.startsWith("LISTO:")) {
                                Toolkit.getDefaultToolkit().beep();
                                pendientesSegundos.remove(folio);
                                preparacionSegundos.remove(folio);
                                refrescarLista(modeloPendientes, pendientesSegundos);
                                refrescarLista(modeloPreparacion, preparacionSegundos);
                                String ticketListo = "Ticket #" + folio;
                                if (!modeloListos.contains(ticketListo)) {
                                    modeloListos.addElement(ticketListo);
                                }
                            }
                        });
                    }
                } catch (Exception e) {
                    System.out.println("Error de red en el monitor: " + e.getMessage());
                    SwingUtilities.invokeLater(() -> {
                        lblConexion.setText("Desconectado del servidor. Reintentando en 3s...");
                        lblConexion.setForeground(new Color(244, 67, 54));
                    });
                } finally {
                    try {
                        if (in != null) in.close();
                        if (out != null) out.close();
                        if (socket != null) socket.close();
                    } catch (Exception ex) {}
                }

                try {
                    Thread.sleep(3000);
                } catch (InterruptedException ie) {
                    break;
                }
            }
        });
        hilo.setDaemon(true);
        hilo.start();
    }
}
