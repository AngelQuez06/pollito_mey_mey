package codigo.ProyectoFinal.model.state;

import java.io.Serializable;

import codigo.ProyectoFinal.model.Orden;

/**
 * Interfaz para el patron State. 
 * Define las acciones que cambian el ciclo de vida de una Orden.
 */
public interface Estado extends Serializable {
    void procesar(Orden orden);
    void entregar(Orden orden);
    String getNombreEstado();
}