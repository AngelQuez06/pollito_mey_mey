package codigo.ProyectoFinal.model.strategy;

public class DescuentoEstudiante implements Descuento {
	
	/**
	 * Descuento de estudiante
	 */
	@Override
    public double aplicarDescuento(double precio) { 
    	return precio * 0.85; 
    }
}