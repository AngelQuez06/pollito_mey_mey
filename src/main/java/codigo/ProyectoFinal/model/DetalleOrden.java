package codigo.ProyectoFinal.model;

import java.io.Serializable;

/**
 * Representa un producto dentro de una orden.
 */
public class DetalleOrden implements Serializable {

    private static final long serialVersionUID = 1L;
    
    private Producto producto;
    private int cantidad;
    
    public DetalleOrden(Producto producto, int cantidad) {
        this.producto = producto;
        setCantidad(cantidad);
    }
    
    public Producto getProducto() { 
    	return producto; 
    }
    
    public int getCantidad() { 
    	return cantidad; 
    }
    
    /**
     * Método setCantidad: Evitar negativos y ceros en las cuentas, minimo 1
     */
    
    public void setCantidad(int c) {
    	if (c <= 0) {
    		this.cantidad = 1;
    		return;	
    	}
    
    	this.cantidad = c;
    }
    
    public double calcularSubtotal() {
        if (producto == null) {
            return 0.0;
        }
        return producto.getPrecioBase() * cantidad;
    }
}