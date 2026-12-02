package codigo.ProyectoFinal.model.decorator;

import codigo.ProyectoFinal.model.Producto;
import codigo.ProyectoFinal.model.strategy.Descuento;

/**
 * Clase base para decorar productos.
 * Mantiene una referencia al producto original.
 */
public abstract class ProductoExtra extends Producto {
    private static final long serialVersionUID = 1L;
    protected Producto productoEnvuelto;

    public ProductoExtra(Producto productoEnvuelto) {
        super(productoEnvuelto.getId(), productoEnvuelto.getNombre(), 
              productoEnvuelto.getDescripcion(), productoEnvuelto.getPrecioBase(), 
              productoEnvuelto.getCategoria());
        this.productoEnvuelto = productoEnvuelto;
    }

    @Override
    public void setDescuento(Descuento d) {
        if (productoEnvuelto != null) {
            productoEnvuelto.setDescuento(d);
        }
        super.setDescuento(d);
    }

    @Override
    public Descuento getDescuento() {
        return productoEnvuelto != null ? productoEnvuelto.getDescuento() : super.getDescuento();
    }
    
    @Override
    public abstract String getNombre();
    @Override
    public abstract double getPrecioBase();
}