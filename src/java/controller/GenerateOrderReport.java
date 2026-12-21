package controller;

import com.itextpdf.text.*;
import com.itextpdf.text.pdf.*;
import hibernate.HibernateUtil;
import hibernate.Orders;
import hibernate.OrderItems;
import org.hibernate.*;
import org.hibernate.criterion.Order;
import org.hibernate.criterion.Restrictions;
import org.hibernate.FetchMode;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import java.io.*;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

@WebServlet(name = "GenerateOrderReport", urlPatterns = {"/GenerateOrderReport"})
public class GenerateOrderReport extends HttpServlet {

    protected void processRequest(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("application/pdf");
        response.setHeader("Content-Disposition", "attachment; filename=\"order_report.pdf\"");

        Session session = null;
        Document document = new Document();
        ByteArrayOutputStream baos = new ByteArrayOutputStream();

        try {
            // Initialize PDF writer
            PdfWriter.getInstance(document, baos);
            document.open();

            // Add title
            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18);
            Paragraph title = new Paragraph("Velora Orders Report", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            title.setSpacingAfter(20f);
            document.add(title);

            // Add report date
            Font dateFont = FontFactory.getFont(FontFactory.HELVETICA, 12);
            String reportDate = new SimpleDateFormat("MMM dd, yyyy HH:mm").format(new Date());
            Paragraph date = new Paragraph("Generated on: " + reportDate, dateFont);
            date.setAlignment(Element.ALIGN_CENTER);
            date.setSpacingAfter(20f);
            document.add(date);

            // Create table with 4 columns
            PdfPTable table = new PdfPTable(4);
            table.setWidthPercentage(100);
            table.setSpacingBefore(10f);
            table.setSpacingAfter(10f);

            // Table headers
            Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12);
            addTableHeader(table, "Order ID", headerFont);
            addTableHeader(table, "Customer", headerFont);
            addTableHeader(table, "Products", headerFont);
            addTableHeader(table, "Date", headerFont);

            // Open Hibernate session
            session = HibernateUtil.getSessionFactory().openSession();

            // Legacy Criteria to get Orders with Users
            Criteria orderCriteria = session.createCriteria(Orders.class)
                    .setFetchMode("user", FetchMode.JOIN)
                    .setResultTransformer(Criteria.DISTINCT_ROOT_ENTITY)
                    .addOrder(Order.desc("createdAt"));

            @SuppressWarnings("unchecked")
            List<Orders> orders = orderCriteria.list();

            // Font for table content
            Font contentFont = FontFactory.getFont(FontFactory.HELVETICA, 10);
            SimpleDateFormat dateFormat = new SimpleDateFormat("MMM dd, yyyy");

            for (Orders order : orders) {
                String formattedOrderId = "#" + String.format("%03d", order.getId());

                String customerName = order.getUser().getFirst_name() + " " +
                                      order.getUser().getLast_name();

                // Get OrderItems using legacy Criteria
                Criteria itemsCriteria = session.createCriteria(OrderItems.class)
                        .setFetchMode("product", FetchMode.JOIN)
                        .setFetchMode("orderStatus", FetchMode.JOIN)
                        .add(Restrictions.eq("orders.id", order.getId()));

                @SuppressWarnings("unchecked")
                List<OrderItems> items = itemsCriteria.list();

                StringBuilder productsList = new StringBuilder();
                for (OrderItems item : items) {
                    productsList.append(item.getProduct().getTitle())
                            .append(" (Qty: ")
                            .append(item.getQty())
                            .append(", Status: ")
                            .append(item.getOrderStatus().getValue())
                            .append(")\n");
                }

                addTableRow(table, formattedOrderId, contentFont);
                addTableRow(table, customerName, contentFont);
                addTableRow(table, productsList.toString(), contentFont);
                addTableRow(table, dateFormat.format(order.getCreatedAt()), contentFont);
            }

            // Add summary
            Font summaryFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12);
            Paragraph summary = new Paragraph("Total Orders: " + orders.size(), summaryFont);
            summary.setAlignment(Element.ALIGN_RIGHT);
            summary.setSpacingBefore(20f);
            document.add(summary);

            document.add(table);
            document.close();

            // Write PDF to response
            response.setContentLength(baos.size());
            OutputStream os = response.getOutputStream();
            baos.writeTo(os);
            os.flush();

        } catch (DocumentException | IOException e) {
            e.printStackTrace();
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "Error generating order report: " + e.getMessage());
        } finally {
            if (document.isOpen()) {
                document.close();
            }
            if (session != null) {
                session.close();
            }
        }
    }

    private void addTableHeader(PdfPTable table, String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        cell.setPadding(5f);
        table.addCell(cell);
    }

    private void addTableRow(PdfPTable table, String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setPadding(5f);
        table.addCell(cell);
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        processRequest(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        processRequest(request, response);
    }
}
