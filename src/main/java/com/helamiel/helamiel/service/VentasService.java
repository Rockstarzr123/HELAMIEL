package com.helamiel.helamiel.service;

import com.helamiel.helamiel.model.Pedido;
import com.helamiel.helamiel.repository.PedidoRepository;
import org.springframework.stereotype.Service;
import java.time.*;
import java.math.*;
import java.util.*;

@Service
public class VentasService {
    public static final ZoneId ZONA = ZoneId.of("America/Bogota");
    private final PedidoRepository pedidos;
    public VentasService(PedidoRepository pedidos) { this.pedidos = pedidos; }

    public record Resumen(List<Pedido> pedidos, BigDecimal total, long unidades, BigDecimal promedio) {
        public static Resumen de(List<Pedido> lista) {
            BigDecimal monto = lista.stream().map(p -> p.total).reduce(BigDecimal.ZERO,BigDecimal::add);
            long unidades = lista.stream().flatMap(p -> p.lineas.stream()).mapToLong(l -> l.cantidad).sum();
            return new Resumen(lista,monto,unidades,lista.isEmpty() ? BigDecimal.ZERO :
                    monto.divide(BigDecimal.valueOf(lista.size()),2,RoundingMode.HALF_UP));
        }
    }

    public record Informe(LocalDate fecha, Resumen dia, Resumen mes) {
        public Resumen periodo(boolean mensual) { return mensual ? mes : dia; }
    }

    public Informe informe(LocalDate fecha) {
        LocalDate inicio = fecha.withDayOfMonth(1);
        var mes = pedidos.ventas(inicio.atStartOfDay(),inicio.plusMonths(1).atStartOfDay());
        mes.sort(Comparator.comparing(Pedido::getFechaVenta).reversed());
        var dia = mes.stream().filter(p -> p.getFechaVenta().toLocalDate().equals(fecha)).toList();
        return new Informe(fecha,Resumen.de(dia),Resumen.de(mes));
    }
}
