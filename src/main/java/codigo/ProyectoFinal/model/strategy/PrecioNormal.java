package codigo.ProyectoFinal.model.strategy;

public class PrecioNormal implements Descuento {
	
	/**
	 * Precio original
	 */
	@Override
    public double aplicarDescuento(double precio) { 
    	return precio; 
    }
}