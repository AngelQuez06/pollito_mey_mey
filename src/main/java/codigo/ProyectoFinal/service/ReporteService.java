package codigo.ProyectoFinal.service;

import codigo.ProyectoFinal.dao.ConexionDB;

/**
 * Módulo de Reportes: Encapsula la lógica de generación de informes
 * financieros consultando al DAO.
 */
public class ReporteService {

    public String obtenerReporteVentas() {
        // Accedemos a la instancia única del DAO
        return ConexionDB.getdbUnico().generarCorteDeCaja();
    } 
}