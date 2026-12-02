package codigo.ProyectoFinal.model.strategy;

import java.io.Serializable;

/**
 * Interfaz para definir estrategias de descuento.
 */
public interface Descuento extends Serializable {
    double aplicarDescuento(double precio);
}