package com.helamiel.helamiel.service;

import com.helamiel.helamiel.model.Pedido;
import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public final class DocumentoVentas {
    private static final Color BERRY = new Color(168,8,72);
    private static final Color INK = new Color(57,24,44);
    private static final Color ROSE = new Color(255,239,245);
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final Locale CO = Locale.forLanguageTag("es-CO");
    private final ByteArrayOutputStream out = new ByteArrayOutputStream();
    private final Document doc = new Document(PageSize.A4,40,40,44,54);

    private DocumentoVentas(String titulo, String referencia) {
        PdfWriter writer = PdfWriter.getInstance(doc,out);
        writer.setPageEvent(new PdfPageEventHelper() {
            @Override public void onEndPage(PdfWriter w,Document d) {
                ColumnText.showTextAligned(w.getDirectContent(), Element.ALIGN_LEFT,
                    texto("HELAMIEL    /    Demostración · Sin validez fiscal",9,false,INK),40,28,0);
                ColumnText.showTextAligned(w.getDirectContent(), Element.ALIGN_RIGHT,
                    texto("Página " + w.getPageNumber(),9,false,INK),555,28,0);
            }
        });
        doc.addTitle(titulo+" · Helamiel");
        doc.open();
        var cabecera = tabla(42,58);
        celda(cabecera,"Helamiel",24,true,Color.WHITE,BERRY,false);
        celda(cabecera,titulo,15,true,Color.WHITE,BERRY,true);
        doc.add(cabecera);
        parrafo(referencia,18,true,INK);
    }

    private static Phrase texto(String s,int size,boolean bold,Color color) {
        return new Phrase(s,new Font(Font.HELVETICA,size,bold ? Font.BOLD : Font.NORMAL,color));
    }

    private void parrafo(String s,int size,boolean bold,Color color) {
        var p = new Paragraph(texto(s,size,bold,color));
        p.setLeading(size*1.3f);
        p.setSpacingBefore(9);
        doc.add(p);
    }

    private static PdfPTable tabla(float... ancho) {
        var t = new PdfPTable(ancho);
        t.setWidthPercentage(100);
        t.setSplitLate(false);
        return t;
    }

    private static void celda(PdfPTable t,String s,int size,boolean bold,Color color,Color fondo,boolean derecha) {
        var c = new PdfPCell(texto(s,size,bold,color));
        c.setBackgroundColor(fondo);
        c.setBorder(Rectangle.NO_BORDER);
        c.setPadding(9);
        c.setVerticalAlignment(Element.ALIGN_MIDDLE);
        c.setHorizontalAlignment(derecha ? Element.ALIGN_RIGHT : Element.ALIGN_LEFT);
        t.addCell(c);
    }

    private static void fila(PdfPTable t,String... cols) {
        boolean head=t.size()==0;
        Color bg=head?INK:(t.size()%2==1?ROSE:Color.WHITE);
        for(int i=0;i<cols.length;i++)
            celda(t,cols[i],10,head,head?Color.WHITE:INK,bg,i>=cols.length-2);
        if(head) {t.setHeaderRows(1);t.setSpacingBefore(20);}
    }

    private static String cop(BigDecimal valor) {
        var formato=NumberFormat.getNumberInstance(CO);
        formato.setMaximumFractionDigits(2);
        return "$ "+formato.format(valor);
    }

    private byte[] cerrar(String concepto,BigDecimal monto) {
        var total=tabla(52,48);
        total.setSpacingBefore(12);
        celda(total,concepto,13,true,Color.WHITE,BERRY,false);
        celda(total,cop(monto)+" COP",15,true,Color.WHITE,BERRY,true);
        doc.add(total);
        parrafo("Proyecto de demostración. Este documento no acredita un pago real ni sustituye una factura electrónica.",9,false,INK);
        doc.close();
        return out.toByteArray();
    }

    public static byte[] factura(Pedido p) {
        var pdf=new DocumentoVentas("Factura de muestra","Pedido #"+p.getNumero());
        pdf.parrafo("Helamiel · Calle del Sorbete 12-34, Medellín · pedidos@helamiel.example",10,false,INK);
        pdf.parrafo(FECHA.format(p.fecha)+" · Hora de Colombia",10,false,INK);
        pdf.parrafo("Cliente: "+p.cliente,12,true,INK);
        pdf.parrafo(p.direccion==null ? "Recogida en tienda" : "Domicilio: "+p.direccion,10,false,INK);
        pdf.parrafo("Estado: "+p.estado+"   /   "+p.getPago(),11,true,BERRY);
        if(p.operacion!=null) pdf.parrafo("Operación simulada: "+p.operacion,9,false,INK);
        var tabla=tabla(42,11,23,24);
        fila(tabla,"Producto","Cant.","Precio unit.","Subtotal");
        for(var l:p.lineas) fila(tabla,l.nombre,String.valueOf(l.cantidad),cop(l.precio),
                cop(l.precio.multiply(BigDecimal.valueOf(l.cantidad))));
        pdf.doc.add(tabla);
        return pdf.cerrar(p.estado==Pedido.Estado.CANCELADO ? "Cancelado · Total original" : "Total del pedido",p.total);
    }

    public static byte[] reporte(VentasService.Informe informe,boolean mensual) {
        String titulo = informe.fecha().format(DateTimeFormatter.ofPattern(mensual?"MMMM yyyy":"d 'de' MMMM yyyy",CO));
        var pdf=new DocumentoVentas("Reporte de ventas",titulo);
        var r=informe.periodo(mensual);
        pdf.parrafo("Ventas: "+r.pedidos().size()+"     /     Unidades: "+r.unidades()+"     /     Promedio: "+cop(r.promedio()),12,true,BERRY);
        pdf.parrafo("Hora de Colombia · Pagos aprobados y pedidos cobrados al entregar. Se excluyen cancelaciones y pagos pendientes.",10,false,INK);
        var tabla=tabla(23,23,21,10,23);
        fila(tabla,"Fecha y hora","Pedido","Método","Uds.","Total COP");
        for(var p:r.pedidos()) fila(tabla,FECHA.format(p.getFechaVenta()),"#"+p.getNumero(),
                p.operacion==null?"Al recibir":"Tarjeta",String.valueOf(unidades(p)),cop(p.total));
        if(r.pedidos().isEmpty()) pdf.parrafo("No se registraron ventas en este período.",11,false,INK);
        else pdf.doc.add(tabla);
        return pdf.cerrar("Ventas del período",r.total());
    }

    private static long unidades(Pedido p) { return p.lineas.stream().mapToLong(l->l.cantidad).sum(); }

    public static byte[] csv(VentasService.Resumen r) {
        StringBuilder csv=new StringBuilder("\uFEFFFecha Colombia;Pedido;Método;Unidades;Total COP\r\n");
        for(var p:r.pedidos()) csv.append(FECHA.format(p.getFechaVenta())).append(";#").append(p.getNumero())
            .append(p.operacion==null?";Al recibir;":";Tarjeta;").append(unidades(p)).append(';')
            .append(p.total.toPlainString().replace('.',',')).append("\r\n");
        csv.append("Total;;;").append(r.unidades()).append(';').append(r.total().toPlainString().replace('.',',')).append("\r\n");
        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }
}
