package com.helamiel.helamiel.controller;

import com.helamiel.helamiel.model.Ruta;
import com.helamiel.helamiel.service.RutaService;
import org.junit.jupiter.api.Test;
import org.springframework.ui.ConcurrentModel;
import org.springframework.ui.Model;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RutaControllerTest {

    @Test
    void inicioShouldReturnIndexViewAndPopulateModel() {
        RutaService service = mock(RutaService.class);
        RutaController controller = new RutaController(service);
        Model model = new ConcurrentModel();
        List<Ruta> rutas = List.of(new Ruta("A", "B", 10.0));

        when(service.listar()).thenReturn(rutas);

        String view = controller.inicio(model);

        assertEquals("index", view);
        assertSame(rutas, model.getAttribute("rutas"));
        assertNotNull(model.getAttribute("ruta"));
        assertTrue(model.getAttribute("ruta") instanceof Ruta);
        verify(service, times(1)).listar();
    }

    @Test
    void guardarShouldRedirectToRootAfterSaving() {
        RutaService service = mock(RutaService.class);
        RutaController controller = new RutaController(service);
        Ruta ruta = new Ruta("Pozos", "Panama", 180.0);
        BindingResult bindingResult = new BeanPropertyBindingResult(ruta, "ruta");
        RedirectAttributesModelMap redirectAttributes = new RedirectAttributesModelMap();

        String view = controller.guardar(ruta, bindingResult, new ConcurrentModel(), redirectAttributes);

        assertEquals("redirect:/", view);
        verify(service, times(1)).guardar(ruta);
        assertEquals("La ruta se guardó correctamente.",
                redirectAttributes.getFlashAttributes().get("mensajeExito"));
    }

    @Test
    void guardarShouldRedisplayRouteAndErrorsWhenBindingFails() {
        RutaService service = mock(RutaService.class);
        RutaController controller = new RutaController(service);
        Ruta ruta = new Ruta("", "Panama", 0.0);
        BindingResult bindingResult = new BeanPropertyBindingResult(ruta, "ruta");
        bindingResult.rejectValue("origen", "NotBlank", "El origen es obligatorio.");
        bindingResult.rejectValue("distancia", "DecimalMin", "La distancia debe ser mayor que cero.");
        Model model = new ConcurrentModel();
        when(service.listar()).thenReturn(List.of());

        String view = controller.guardar(ruta, bindingResult, model, new RedirectAttributesModelMap());

        assertEquals("index", view);
        assertSame(ruta, model.getAttribute("ruta"));
        assertEquals("Revisa los datos de la ruta.", model.getAttribute("mensajeError"));
        assertNotNull(model.getAttribute("rutas"));
        verify(service, never()).guardar(any());
        verify(service).listar();
    }
}
