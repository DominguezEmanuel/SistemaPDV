package com.sistemapdv.backend.service;

import com.sistemapdv.backend.dto.response.ProductoResponseDTO;
import com.sistemapdv.backend.exception.ResourceNotFoundException;
import org.openpdf.text.*;
import org.openpdf.text.pdf.PdfPCell;
import org.openpdf.text.pdf.PdfPTable;
import org.openpdf.text.pdf.PdfWriter;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class PdfService {

    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    public byte[] generarPdfProductos(List<ProductoResponseDTO> products) {

        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();

        Document document = new Document(PageSize.A4, 36, 36, 36, 36);

        try {
            PdfWriter.getInstance(document, outputStream);

            document.open();

            // Titulo
            Font fontTitle = new Font(Font.HELVETICA, 18, Font.BOLD);

            Paragraph title = new Paragraph("LISTADO DE PRODUCTOS", fontTitle);

            title.setAlignment(Element.ALIGN_CENTER);
            title.setSpacingAfter(10);

            document.add(title);

            // Fecha de generación
            Font informationFont = new Font(Font.HELVETICA, 9, Font.NORMAL);

            Paragraph fecha = new Paragraph(
                    "Fecha de generación: " +
                            LocalDateTime.now().format(FORMATO_FECHA),
                    informationFont);

            fecha.setSpacingAfter(10);

            document.add(fecha);

            // Cantidad de productos
            Paragraph numberProducts = new Paragraph(
                    "Total de productos exportados: " + products.size() + " productos",
                    informationFont
            );

            numberProducts.setSpacingAfter(10);

            document.add(numberProducts);

            // Tabla
            PdfPTable table = new PdfPTable(5);

            table.setWidthPercentage(100);

            table.setWidths(new float[]{
                    3.0f,
                    2.0f,
                    1.5f,
                    1.5f,
                    1.2f
            });

            // Encabezados
            agregarEncabezado(table, "Producto");
            agregarEncabezado(table, "Categoría");
            agregarEncabezado(table, "Minorista");
            agregarEncabezado(table, "Mayorista");
            agregarEncabezado(table, "Estado");

            for(ProductoResponseDTO product: products){
                agregarCelda(table, product.getNombre());

                agregarCelda(table, product.getCategoria().getNombre());

                agregarCelda(table, formatearPrecio(product.getPrecioMinorista()));

                agregarCelda(table, formatearPrecio(product.getPrecioMayorista()));

                agregarCelda(table, product.getActivo() ? "Activo" : "Inactivo");
            }

            document.add(table);

            document.close();

            return outputStream.toByteArray();

        } catch (DocumentException e) {
            throw new ResourceNotFoundException("Error al preparar el documento PDF");
        }
    }

    private void agregarEncabezado(PdfPTable table, String text){
        Font font = new Font(
                Font.HELVETICA,
                9,
                Font.BOLD
        );

        PdfPCell cell = new PdfPCell(
                new Phrase(text, font)
        );

        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        cell.setPadding(6);

        table.addCell(cell);
    }

    private void agregarCelda(PdfPTable table, String text){
        Font font = new Font(
                Font.HELVETICA,
                8,
                Font.NORMAL
        );

        PdfPCell cell = new PdfPCell(
                new Phrase(
                        text != null ? text : "",
                        font
                )
        );

        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        cell.setPadding(5);

        table.addCell(cell);
    }

    private String formatearPrecio(BigDecimal pryce){
        if(pryce == null){
            return "-";
        }

        return "$ " + pryce;
    }
}
