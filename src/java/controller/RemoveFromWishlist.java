package controller;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import hibernate.HibernateUtil;
import hibernate.User;
import hibernate.Wishlist;
import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import org.hibernate.Criteria;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.hibernate.criterion.Restrictions;

@WebServlet(name = "RemoveFromWishlist", urlPatterns = {"/RemoveFromWishlist"})
public class RemoveFromWishlist extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        Gson gson = new Gson();
        JsonObject responseObject = new JsonObject();
        responseObject.addProperty("status", false);

        User user = (User) request.getSession(false).getAttribute("user");
        if (user == null) {
            responseObject.addProperty("message", "Please sign in to use the wishlist");
            write(response, gson, responseObject);
            return;
        }

        String itemIdParam = request.getParameter("itemId");
        if (itemIdParam == null || !itemIdParam.matches("\\d+")) {
            responseObject.addProperty("message", "Invalid wishlist item ID");
            write(response, gson, responseObject);
            return;
        }

        int itemId = Integer.parseInt(itemIdParam);
        Session s = null;
        Transaction tx = null;

        try {
            SessionFactory sf = HibernateUtil.getSessionFactory();
            s = sf.openSession();
            tx = s.beginTransaction();

            Criteria criteria = s.createCriteria(Wishlist.class);
            criteria.add(Restrictions.eq("id", itemId));
            criteria.add(Restrictions.eq("user.id", user.getId()));
            Wishlist item = (Wishlist) criteria.uniqueResult();

            if (item == null) {
                responseObject.addProperty("message", "Wishlist item not found");
            } else {
                s.delete(item);
                tx.commit();
                responseObject.addProperty("status", true);
                responseObject.addProperty("message", "Removed from wishlist");
            }
        } catch (Exception e) {
            if (tx != null && tx.isActive()) {
                tx.rollback();
            }
            responseObject.addProperty("message", "Unable to remove from wishlist");
            e.printStackTrace();
        } finally {
            HibernateUtil.endTransaction(tx);
            if (s != null) {
                s.close();
            }
        }

        write(response, gson, responseObject);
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
