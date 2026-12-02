package codigo.ProyectoFinal.model.state;

import codigo.ProyectoFinal.model.Orden;

/**
 * Estado final. La orden ha sido completada exitosamente.
 */
public class EstadoEntregado implements Estado {
    
    private static final long serialVersionUID = 1L;

    @Override
    public void procesar(Orden orden) {
        System.out.println("La orden #" + orden.getId() + " ya fue entregada, no puede regresar.");
    }

    @Override
    public void entregar(Orden orden) {
        System.out.println("La orden #" + orden.getId() + " ya fue entregada previamente.");
    }

    @Override
    public String getNombreEstado() { 
        return "Entregado"; 
    }
}