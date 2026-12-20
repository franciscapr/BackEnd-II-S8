package com.petsalud.reportes.service;

import com.petsalud.reportes.client.CitaClient;
import com.petsalud.reportes.client.VentaClient;
import com.petsalud.reportes.dto.VentaDto;
import java.math.BigDecimal;
import java.text.Normalizer;
import java.time.YearMonth;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class TendenciasService {
    public record Mes(String periodo, long compras, BigDecimal ingresos) {}
    public record Demanda(String servicio, long solicitudes) {}
    public record Resumen(List<Mes> comprasMensuales, List<Demanda> serviciosMasSolicitados) {}

    private final VentaClient ventas;
    private final CitaClient citas;

    public TendenciasService(VentaClient ventas, CitaClient citas) {
        this.ventas = ventas;
        this.citas = citas;
    }

    public Resumen generar(String token) {
        Map<YearMonth, List<VentaDto>> grupos = ventas.obtenerVentas(token).stream()
                .collect(Collectors.groupingBy(v -> YearMonth.from(v.fecha()),
                        TreeMap::new, Collectors.toList()));
        List<Mes> meses = grupos.entrySet().stream().map(e -> new Mes(
                e.getKey().toString(), e.getValue().size(), e.getValue().stream()
                .map(VentaDto::total).reduce(BigDecimal.ZERO, BigDecimal::add))).toList();

        Map<String, Long> conteo = citas.listar(token).stream()
                .filter(c -> !"Cancelada".equalsIgnoreCase(c.estado()))
                .collect(Collectors.groupingBy(c -> categoria(c.motivo()), Collectors.counting()));
        List<Demanda> ranking = conteo.entrySet().stream()
                .map(e -> new Demanda(e.getKey(), e.getValue()))
                .sorted(Comparator.comparingLong(Demanda::solicitudes).reversed()
                        .thenComparing(Demanda::servicio)).toList();
        return new Resumen(meses, ranking);
    }

    // Un motivo puede contener información clínica. Solo se publican categorías.
    private String categoria(String motivo) {
        String m = Normalizer.normalize(Objects.toString(motivo, ""), Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "").toLowerCase(Locale.ROOT);
        if (m.contains("vacun")) return "Vacunación";
        if (m.contains("desparasit")) return "Desparasitación";
        if (m.contains("esteriliz") || m.contains("castracion")) return "Esterilización";
        if (m.contains("cirug") || m.contains("quirurg")) return "Cirugía";
        if (m.contains("laboratorio") || m.contains("examen")) return "Laboratorio";
        if (m.contains("peluquer") || m.contains("bano")) return "Peluquería y baño";
        if (m.contains("control")) return "Control";
        if (m.contains("consulta")) return "Consulta";
        return "Otros";
    }
}
