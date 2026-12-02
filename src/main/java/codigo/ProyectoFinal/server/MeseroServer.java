package codigo.ProyectoFinal.server;

import java.io.EOFException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;

import codigo.ProyectoFinal.model.Orden;
import codigo.ProyectoFinal.service.RestauranteService;

/**
 * Clase Multihilo
 */
public class MeseroServer implements Runnable {
    
    private Socket socketKiosco;
    private RestauranteService restaurante;
    
    /* * CONSTRUCTOR: Recibe el socket específico del cliente que se acaba de conectar 
     * (ya sea un kiosco o el panel de administración) y la referencia al servicio global 
     * del restaurante para poder interactuar con la base de datos.
     */
    public MeseroServer(Socket socketKiosco, RestauranteService restaurante) {
        this.socketKiosco = socketKiosco;
        this.restaurante = restaurante;
    }
    
    /*
     * MÉTODO run(): Es el punto de entrada del hilo secundario. Aquí se abren los canales 
     * de lectura/escritura de objetos y se maneja la comunicación continua con el cliente.
     * Su trabajo principal es escuchar peticiones en bucle infinito sin detener al servidor central.
     */
    @Override
    public void run() {
        ObjectOutputStream out = null;
        ObjectInputStream in = null;
        
        try {
            out = new ObjectOutputStream(socketKiosco.getOutputStream());
            in = new ObjectInputStream(socketKiosco.getInputStream());
            
            // Escucha la primera petición para identificar qué tipo de cliente es
            Object primerPeticion = in.readObject();
            
            /* * CONTROL DE MONITOR DE COCINA: Si el que se conecta manda el texto de cocina, 
             * el servidor guarda su canal de salida en una lista especial del restaurante 
             * para enviarle notificaciones en tiempo real y lo deja en un bucle de espera.
             */
            if (primerPeticion instanceof String && primerPeticion.equals("CONECTAR_MONITOR_COCINA")) {
                System.out.println("Monitor de Cocina conectado.");
                this.restaurante.agregarMonitor(out);
                while (true) { 
                    in.readObject(); 
                }
            }
            
            // Si no fue la cocina, procesa la primera petición normal (Kiosco o Admin)
            procesarPeticion(primerPeticion, out, in);
            
            while (true) {
                Object peticion = in.readObject();
                procesarPeticion(peticion, out, in);
            }
            
        } catch (EOFException e) {
            System.out.println("Cliente desconectado limpiamente.");
        } catch (Exception e) {
            System.out.println("Conexión interrumpida con el cliente.");
        } finally {
            try {
                if (in != null) {
                    in.close();
                }
                if (out != null) {
                    out.close();
                }
                if (socketKiosco != null) {
                    socketKiosco.close();
                }
            } catch (Exception e) {
                System.out.println("Error al cerrar la conexion del Mesero: " + e.getMessage());
            }
        }
    }
    
    /*
     * MÉTODO PROCESAR PETICIÓN: Es el "cerebro logístico" del mesero virtual. Examina qué tipo 
     * de objeto llegó desde la red (un texto o un objeto Orden completo) y ejecuta la acción adecuada.
     */
    private void procesarPeticion(Object peticion, ObjectOutputStream out, ObjectInputStream in) {
        try {
        	/*
             * CASO TEXTO (Comandos de control): Si el cliente mandó un String, el mesero revisa 
             * palabra por palabra mediante condicionales qué reporte o información necesita y le 
             * regresa la respuesta serializada desde la base de datos de manera inmediata.
             */
            if (peticion instanceof String) {
                String comando = (String) peticion;
                
                if (comando.equals("SOLICITAR_MENU")) {
                    out.writeObject(this.restaurante.getMenu());
                    out.flush();
                }
                else if (comando.equals("SOLICITAR_REPORTE")) {
                    out.writeObject(this.restaurante.obtenerReporteVentas());
                    out.flush();
                } 
                else if (comando.startsWith("RASTREAR:")) {
                    String[] partes = comando.split(":", 2);
                    if (partes.length < 2) {
                        out.writeObject("Folio inválido. Ingresa un número de orden válido.");
                    } else {
                        try {
                            int idBuscado = Integer.parseInt(partes[1].trim());
                            out.writeObject(this.restaurante.consultarPedido(idBuscado));
                        } catch (NumberFormatException nfe) {
                            out.writeObject("Folio inválido. Ingresa solo números enteros.");
                        }
                    }
                    out.flush();
                }
                // Comandos del panel gerencial (Dashboard)
                else if (comando.equals("SOLICITAR_ESTADOS")) {
                    out.writeObject(this.restaurante.obtenerPedidosPorEstado());
                    out.flush();
                }
                else if (comando.equals("SOLICITAR_TOP_PRODUCTOS")) {
                    out.writeObject(this.restaurante.obtenerTopProductos());
                    out.flush();
                }
                else if (comando.equals("SOLICITAR_RECIENTES")) {
                    out.writeObject(this.restaurante.obtenerPedidosRecientes());
                    out.flush();
                }
                else {
                    out.writeObject("ERROR:Comando no reconocido: " + comando);
                    out.flush();
                }
            }
            
            /*
             * CASO OBJETO ORDEN (Venta Nueva): Si lo que llegó por el cable no es texto, sino un 
             * objeto tipo 'Orden', significa que el Kiosco acaba de mandar un carrito de compras confirmado. 
             * El mesero la inserta en SQLite y le regresa al usuario un mensaje de éxito con su Folio generado.
             */
            else if (peticion instanceof Orden) {
                Orden orden = (Orden) peticion;
                int folio = this.restaurante.registrarOrden(orden);
                
                if (folio != -1) {
                    out.writeObject("¡Orden procesada exitosamente! Tu número de ticket es: #" + folio);
                } else {
                    out.writeObject("Error de sistema al registrar la orden.");
                }
                out.flush();
            }
        } catch (Exception e) {
            System.out.println("Error interno procesando petición: " + e.getMessage());
        } 
    }
}