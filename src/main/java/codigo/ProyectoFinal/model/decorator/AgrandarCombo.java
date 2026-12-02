package codigo.ProyectoFinal.model.decorator;
import codigo.ProyectoFinal.model.Producto;

/* Decorador: AgrandarCombo */
public class AgrandarCombo extends ProductoExtra {
	
    public AgrandarCombo(Producto p) { 
    	super(p); 
    }

    @Override
    public String getNombre() { 
    	return productoEnvuelto.getNombre() + " (Agrandado)"; 
    }
    
    @Override
    public double getPrecioBase() { 
    	return productoEnvuelto.getPrecioBase() + 25.00; 
    }
}