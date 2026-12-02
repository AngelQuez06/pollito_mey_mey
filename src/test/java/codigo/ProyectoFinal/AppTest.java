package codigo.ProyectoFinal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import codigo.ProyectoFinal.model.Orden;
import codigo.ProyectoFinal.model.Producto;
import codigo.ProyectoFinal.model.decorator.AgrandarCombo;
import codigo.ProyectoFinal.model.decorator.ExtraQueso;
import codigo.ProyectoFinal.model.strategy.DescuentoEstudiante;

/**
 * Pruebas unitarias del modelo y patrones POO.
 */
public class AppTest {

    @Test
    public void testCarritoAgregarAcumularYEditar() {
        Orden orden = new Orden(0);
        Producto hamburguesa = new Producto(1, "Hamburguesa de pollo", "Clásica", 100.0, "Antojitos");

        orden.agregarProducto(hamburguesa, 2);
        orden.agregarProducto(hamburguesa, 1);
        assertEquals(1, orden.getItems().size());
        assertEquals(3, orden.getItems().get(0).getCantidad());
        assertEquals(300.0, orden.calcularTotal(), 0.001);

        Producto conQueso = new ExtraQueso(new Producto(1, "Hamburguesa de pollo", "Clásica", 100.0, "Antojitos"));
        orden.agregarProducto(conQueso, 1);
        assertEquals(2, orden.getItems().size());
        assertEquals(415.0, orden.calcularTotal(), 0.001);

        assertTrue(orden.actualizarCantidad(0, 1));
        assertEquals(215.0, orden.calcularTotal(), 0.001);

        assertTrue(orden.eliminarProducto(0));
        assertEquals(1, orden.getItems().size());
        assertFalse(orden.eliminarProducto(5));

        orden.vaciar();
        assertTrue(orden.getItems().isEmpty());
    }

    @Test
    public void testDescuentoYDecoradores() {
        Producto pollo = new Producto(2, "Tiras de pollo", "Crujientes", 100.0, "Pollo");
        pollo.setDescuento(new DescuentoEstudiante());
        assertEquals(85.0, pollo.getPrecioBase(), 0.001);

        Producto agrandadoConQueso = new AgrandarCombo(new ExtraQueso(pollo));
        assertEquals("Tiras de pollo + Queso (Agrandado)", agrandadoConQueso.getNombre());
        assertEquals(125.0, agrandadoConQueso.getPrecioBase(), 0.001);
    }

    @Test
    public void testPatronStateOrden() {
        Orden orden = new Orden(10);
        assertEquals("Pendiente", orden.getEstadoNombre());

        // No debe entregarse si sigue pendiente
        orden.entregar();
        assertEquals("Pendiente", orden.getEstadoNombre());

        orden.procesar();
        assertEquals("En preparación", orden.getEstadoNombre());

        orden.entregar();
        assertEquals("Entregado", orden.getEstadoNombre());

        // No debe regresar a preparación una vez entregado
        orden.procesar();
        assertEquals("Entregado", orden.getEstadoNombre());
    }
}
