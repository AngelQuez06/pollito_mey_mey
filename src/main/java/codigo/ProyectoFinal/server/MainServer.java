package codigo.ProyectoFinal.server;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

import codigo.ProyectoFinal.service.RestauranteService;

/**
 * Inicializa el ServerSocket y se queda a la escucha activa de 
 * conexiones entrantes, delegando cada cliente a un hilo (Mesero) independiente.
 */
public class MainServer {
	
	public static void main(String[] args) {
		RestauranteService miRestaurante = new RestauranteService();
		ServerSocket server = null;
		
		try {
			server = new ServerSocket(40103);
			System.out.println("\nServidor Pollito Mey Mey iniciado en el puerto 40103...");
			
			// Ciclo infinito aceptando clientes
			while (true) {
				Socket socketKiosco = server.accept();
				MeseroServer miMesero = new MeseroServer(socketKiosco, miRestaurante);
				new Thread(miMesero).start(); 
			}
			
		} catch (IOException e) {
			System.out.println("\nError crítico de servidor: " + e.getMessage());
		} finally {
		    try {
		        if (server != null) {
		            server.close();
		        }
		    } catch (IOException e) {
		        System.out.println("Error cerrando el puerto del servidor.");
		    }
		}
	}
}