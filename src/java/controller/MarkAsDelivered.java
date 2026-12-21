package controller;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import hibernate.HibernateUtil;
import hibernate.OrderItems;
import hibernate.OrderStatus;
import java.io.IOException;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import model.Util;
import org.hibernate.Criteria;
import org.hibernate.Session;
import org.hibernate.Transaction;
import org.hibernate.criterion.Restrictions;

/**
 * Admin-only endpoint (see {@link model.AdminApiFilter}).
 */
@WebServlet(name = "MarkAsDelivered", urlPatterns = {"/MarkAsDelivered"})
public class MarkAsDelivered extends HttpServlet {

    private static final int DELIVERED_STATUS_ID = 2;

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        Gson gson = new Gson();
        JsonObject result = new JsonObject();
        result.addProperty("status", false);

        String orderIdParam = request.getParameter("id");
        if (!Util.isInteger(orderIdParam)) {
            result.addProperty("message", "Order ID is required");
            write(response, gson, result);
            return;
        }

        Session session = null;
        Transaction transaction = null;
        try {
            session = HibernateUtil.getSessionFactory().openSession();
            transaction = session.beginTransaction();

            OrderStatus deliveredStatus = (OrderStatus) session.get(OrderStatus.class, DELIVERED_STATUS_ID);
            if (deliveredStatus == null) {
                result.addProperty("message", "Delivered status not configured");
            } else {
                Criteria criteria = session.createCriteria(OrderItems.class);
                criteria.createAlias("orders", "o");
                criteria.add(Restrictions.eq("o.id", Integer.valueOf(orderIdParam)));
                List<OrderItems> orderItems = criteria.list();

                if (orderItems.isEmpty()) {
                    result.addProperty("message", "No items found for this order");
                } else {
                    for (OrderItems item : orderItems) {
                        item.setOrderStatus(deliveredStatus);
                        session.update(item);
                    }
                    transaction.commit();
                    result.addProperty("status", true);
                    result.addProperty("message", "Order marked as delivered");
                }
            }
        } catch (Exception e) {
            if (transaction != null && transaction.isActive()) {
                transaction.rollback();
            }
            result.addProperty("message", "Unable to update the order");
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
