package codigo.ProyectoFinal.model.state;

import codigo.ProyectoFinal.model.Orden;

/**
 * Estado intermedio. La orden está siendo procesada.
 */
public class EstadoEnPreparacion implements Estado {
    
    private static final long serialVersionUID = 1L;

    @Override
    public void procesar(Orden orden) {
        System.out.println("La orden #" + orden.getId() + " ya está en preparación.");
    }

    @Override
    public void entregar(Orden orden) {
        System.out.println("Orden #" + orden.getId() + " lista para entrega.");
        orden.setEstado(new EstadoEntregado()); 
    }

    @Override
    public String getNombreEstado() { 
        return "En preparación"; 
    }
}