package controller;

import com.itextpdf.text.Document;
import com.itextpdf.text.DocumentException;
import com.itextpdf.text.Element;
import com.itextpdf.text.Font;
import com.itextpdf.text.FontFactory;
import com.itextpdf.text.Paragraph;
import com.itextpdf.text.Phrase;
import com.itextpdf.text.pdf.PdfPCell;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfWriter;
import hibernate.HibernateUtil;
import hibernate.User;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import org.hibernate.Session;
import org.hibernate.criterion.CriteriaSpecification;
import org.hibernate.criterion.Order;
import org.hibernate.Criteria;

@WebServlet(name = "GenerateUserReport", urlPatterns = {"/GenerateUserReport"})
public class GenerateUserReport extends HttpServlet {

    protected void processRequest(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        response.setContentType("application/pdf");
        response.setHeader("Content-Disposition", "attachment; filename=\"user_report.pdf\"");
        
        Session session = null;
        Document document = new Document();
        ByteArrayOutputStream baos = new ByteArrayOutputStream();

        try {
            PdfWriter.getInstance(document, baos);
            document.open();
            
            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18);
            Paragraph title = new Paragraph("Velora Users Report", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            title.setSpacingAfter(20f);
            document.add(title);
            
            Font dateFont = FontFactory.getFont(FontFactory.HELVETICA, 12);
            String reportDate = new SimpleDateFormat("MMM dd, yyyy HH:mm").format(new Date());
            Paragraph date = new Paragraph("Generated on: " + reportDate, dateFont);
            date.setAlignment(Element.ALIGN_CENTER);
            date.setSpacingAfter(20f);
            document.add(date);
            
            PdfPTable table = new PdfPTable(5);
            table.setWidthPercentage(100);
            table.setSpacingBefore(10f);
            table.setSpacingAfter(10f);
            
            Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12);
            addTableHeader(table, "User ID", headerFont);
            addTableHeader(table, "First Name", headerFont);
            addTableHeader(table, "Last Name", headerFont);
            addTableHeader(table, "Email", headerFont);
            addTableHeader(table, "Registration Date", headerFont);
            
            session = HibernateUtil.getSessionFactory().openSession();

            Criteria criteria = session.createCriteria(User.class);
            criteria.addOrder(Order.desc("created_at"));
            criteria.setResultTransformer(CriteriaSpecification.DISTINCT_ROOT_ENTITY);
            List<User> users = criteria.list();
            
            Font contentFont = FontFactory.getFont(FontFactory.HELVETICA, 10);
            SimpleDateFormat dateFormat = new SimpleDateFormat("MMM dd, yyyy");
            
            for (User user : users) {
                addTableRow(table, String.valueOf(user.getId()), contentFont);
                addTableRow(table, user.getFirst_name(), contentFont);
                addTableRow(table, user.getLast_name(), contentFont);
                addTableRow(table, user.getEmail(), contentFont);
                addTableRow(table, dateFormat.format(user.getCreated_at()), contentFont);
            }
            
            Font summaryFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12);
            Paragraph summary = new Paragraph("Total Users: " + users.size(), summaryFont);
            summary.setAlignment(Element.ALIGN_RIGHT);
            summary.setSpacingBefore(20f);
            document.add(summary);
            
            document.add(table);
            document.close();
            
            response.setContentLength(baos.size());
            OutputStream os = response.getOutputStream();
            baos.writeTo(os);
            os.flush();
            
        } catch (DocumentException | IOException e) {
            e.printStackTrace();
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, 
                "Error generating user report: " + e.getMessage());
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
