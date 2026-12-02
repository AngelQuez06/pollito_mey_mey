package codigo.ProyectoFinal.model;

import java.io.Serializable;

import codigo.ProyectoFinal.model.strategy.Descuento;
import codigo.ProyectoFinal.model.strategy.PrecioNormal;

/**
 * Representa un producto del menú. 
 * Implementa Serializable para persistencia en sockets.
 */
public class Producto implements Serializable {  
    
    private static final long serialVersionUID = 1L;
    
    private int id;
    private String nombre;
    private String descripcion;
    private double precioBase;
    private String categoria;
    private Descuento descuento;
    
    public Producto(int id, String nombre, String descripcion, double precioBase, String categoria) {
        this.id = id;
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.precioBase = precioBase;
        this.categoria = categoria;
        this.descuento = new PrecioNormal();
    }

    // Getters y Setters concisos
    public int getId() { 
    	return id; 
    }
    
    public String getNombre() { 
    	return nombre; 
    }
    public String getDescripcion() { 
    	return descripcion; 
    }
    
    public String getCategoria() { 
    	return categoria; 
    }
    
    /* Método getPrecioBase: Con o sin descuento */
    public double getPrecioBase() { 
        return descuento.aplicarDescuento(precioBase); 
    }

    public void setPrecioBase(double precioBase) { 
    	this.precioBase = precioBase; 
    }
    public void setDescuento(Descuento d) { 
    	this.descuento = d; 
    }

	public Descuento getDescuento() {
		return descuento;
	}

	public void setId(int id) {
		this.id = id;
	}

	public void setNombre(String nombre) {
		this.nombre = nombre;
	}

	public void setDescripcion(String descripcion) {
		this.descripcion = descripcion;
	}

	public void setCategoria(String categoria) {
		this.categoria = categoria;
	}
    
    
}