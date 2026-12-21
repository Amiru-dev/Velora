package controller;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import hibernate.HibernateUtil;
import hibernate.Product;
import hibernate.Status;
import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import model.Util;
import org.hibernate.Session;
import org.hibernate.Transaction;

/**
 * Admin-only endpoint (see {@link model.AdminApiFilter}).
 */
@WebServlet(name = "ApproveProduct", urlPatterns = {"/ApproveProduct"})
public class ApproveProduct extends HttpServlet {

    private static final int APPROVED_STATUS_ID = 2;

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        Gson gson = new Gson();
        JsonObject result = new JsonObject();
        result.addProperty("status", false);

        String productIdParam = request.getParameter("id");
        if (!Util.isInteger(productIdParam)) {
            result.addProperty("message", "Product ID is required");
            write(response, gson, result);
            return;
        }

        Session session = null;
        Transaction transaction = null;
        try {
            session = HibernateUtil.getSessionFactory().openSession();
            transaction = session.beginTransaction();

            Product product = (Product) session.get(Product.class, Integer.valueOf(productIdParam));
            Status approvedStatus = (Status) session.get(Status.class, APPROVED_STATUS_ID);

            if (product == null) {
                result.addProperty("message", "Product not found");
            } else if (approvedStatus == null) {
                result.addProperty("message", "Approved status not configured");
            } else {
                product.setStatus(approvedStatus);
                session.update(product);
                transaction.commit();
                result.addProperty("status", true);
                result.addProperty("message", "Product approved successfully");
            }
        } catch (Exception e) {
            if (transaction != null && transaction.isActive()) {
                transaction.rollback();
            }
            result.addProperty("message", "Unable to approve the product");
            e.printStackTrace();
        } finally {
            HibernateUtil.endTransaction(transaction);
            if (session != null) {
                session.close();
            }
        }

        write(response, gson, result);
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setStatus(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
        response.setContentType("application/json");
        response.getWriter().write("{\"status\":false,\"message\":\"Use POST\"}");
    }

    private static void write(HttpServletResponse response, Gson gson, JsonObject object) throws IOException {
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(gson.toJson(object));
    }
}
