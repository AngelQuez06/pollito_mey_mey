package codigo.ProyectoFinal.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

import codigo.ProyectoFinal.model.state.Estado;
import codigo.ProyectoFinal.model.state.EstadoPendiente;

/**
 * Administra la lista de productos y el ciclo de vida (Patrón State).
 */
public class Orden implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    private int id;
    private Estado estado; 
    private List<DetalleOrden> items;
    
    public Orden(int id) {
        this.id = id;
        this.items = new ArrayList<>();
        this.estado = new EstadoPendiente();
    }
    
    /* Método agregarProducto: Es el que organiza la bandeja. Cuando agregas un platillo, primero revisa si ya lo habías pedido antes 
     * (por ejemplo, si ya tenías una hamburguesa y pides otra). Si ya existía, solo le suma la nueva cantidad al mismo renglón; si es un platillo nuevo, crea una línea nueva en la lista. 
     * Así evita tener renglones repetidos del mismo producto.
     */
    public void agregarProducto(Producto nuevoProducto, int cantidad) {
        if (nuevoProducto == null || cantidad <= 0) {
            return;
        }

        // Recorremos el carrito para ver si ya existe EXACTAMENTE el mismo producto
        for (DetalleOrden detalle : items) {
            String nombreExistente = detalle.getProducto().getNombre();
            String nombreNuevo = nuevoProducto.getNombre();
            boolean mismoNombre = nombreExistente != null && nombreExistente.equals(nombreNuevo);

            // Comparamos el precio con tolerancia para saber si tienen descuentos o extras diferentes
            double precioExistente = detalle.getProducto().getPrecioBase();
            double precioNuevo = nuevoProducto.getPrecioBase();
            boolean mismoPrecio = Math.abs(precioExistente - precioNuevo) < 0.001;

            // Si se llama igual Y cuesta lo mismo, lo acumulamos en el mismo renglón
            if (mismoNombre && mismoPrecio) {
                detalle.setCantidad(detalle.getCantidad() + cantidad);
                return; // Salimos para no duplicarlo
            }
        }

        // Si no existe, o si tiene un descuento/extra diferente, lo agregamos como renglón nuevo
        items.add(new DetalleOrden(nuevoProducto, cantidad));
    }

    /**
     * Elimina una línea específica del carrito según su índice.
     */
    public boolean eliminarProducto(int indice) {
        if (indice < 0 || indice >= items.size()) {
            return false;
        }
        items.remove(indice);
        return true;
    }

    /**
     * Actualiza la cantidad de una línea del carrito. Si la nueva cantidad es 0 o menor, la elimina.
     */
    public boolean actualizarCantidad(int indice, int nuevaCantidad) {
        if (indice < 0 || indice >= items.size()) {
            return false;
        }
        if (nuevaCantidad <= 0) {
            items.remove(indice);
            return true;
        }
        items.get(indice).setCantidad(nuevaCantidad);
        return true;
    }

    /**
     * Vacía todos los productos del carrito.
     */
    public void vaciar() {
        items.clear();
    }
    
    /* Método calcularTotal: Es el "cajero automático" interno de la orden. Recorre todos los productos que llevas en la lista, le pide a cada uno su subtotal 
     * (que ya contempla si lleva extras del Decorator o descuentos del Strategy) 
     * y los va sumando para darte el precio final a pagar.
     */
    public double calcularTotal() { 
        double total = 0;
        for (DetalleOrden item: items) {
            total += item.calcularSubtotal();
        }
        return total;
    }

    public int getId() { 
    	return id; 
    }
    
    public void setId(int id) { 
    	this.id = id; 
    }
    
    public List<DetalleOrden> getItems() { 
    	return items; 
    }

    // Métodos del Patrón State
    public void procesar() { 
    	estado.procesar(this); 
    }
    
    public void entregar() { 
    	estado.entregar(this); 
    }
    
    public void setEstado(Estado e) { 
    	this.estado = e; 
    }
    
    public String getEstadoNombre() { 
    	return this.estado.getNombreEstado(); 
    }
    
    
}