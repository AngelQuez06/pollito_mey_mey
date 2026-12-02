package codigo.ProyectoFinal.model.state;

import codigo.ProyectoFinal.model.Orden;

/**
 * Estado inicial. La orden está esperando ser enviada a cocina.
 */
public class EstadoPendiente implements Estado {
    
    private static final long serialVersionUID = 1L;

    @Override
    public void procesar(Orden orden) {
        System.out.println("Orden #" + orden.getId() + " enviada a cocina.");
        orden.setEstado(new EstadoEnPreparacion()); 
    }

    @Override
    public void entregar(Orden orden) {
        System.out.println("Error: No puedes entregar una orden pendiente.");
    }

    @Override
    public String getNombreEstado() { 
        return "Pendiente"; 
    }
}