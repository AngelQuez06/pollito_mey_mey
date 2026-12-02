package codigo.ProyectoFinal.model.decorator;

import codigo.ProyectoFinal.model.Producto;

/* Decorador: ExtraQueso */
public class ExtraQueso extends ProductoExtra {
	
    public ExtraQueso(Producto p) { super(p); }

    @Override
    public String getNombre() { 
    	return productoEnvuelto.getNombre() + " + Queso"; 
    }
    
    @Override
    public double getPrecioBase() { 
    	return productoEnvuelto.getPrecioBase() + 15.00; 
    }
}