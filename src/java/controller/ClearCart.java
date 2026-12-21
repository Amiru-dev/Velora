package controller;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import hibernate.HibernateUtil;
import hibernate.User;
import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import org.hibernate.Query;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;

@WebServlet(name = "ClearCart", urlPatterns = {"/ClearCart"})
public class ClearCart extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        JsonObject json = new JsonObject();
        Gson gson = new Gson();
        HttpSession httpSession = request.getSession(false);

        try {
            User user = httpSession == null ? null : (User) httpSession.getAttribute("user");

            if (user != null) {
                SessionFactory sf = HibernateUtil.getSessionFactory();
                Session hibernateSession = null;
                Transaction tx = null;
                try {
                    hibernateSession = sf.openSession();
                    tx = hibernateSession.beginTransaction();
                    Query query = hibernateSession.createQuery("DELETE FROM Cart WHERE user = :user");
                    query.setParameter("user", user);
                    query.executeUpdate();
                    tx.commit();
                } catch (Exception e) {
                    if (tx != null && tx.isActive()) {
                        tx.rollback();
                    }
                    throw e;
                } finally {
                    HibernateUtil.endTransaction(tx);
                    if (hibernateSession != null) {
                        hibernateSession.close();
                    }
                }
            }

            // Always clear the guest cart too.
            if (httpSession != null) {
                httpSession.removeAttribute("sessionCart");
            }

            json.addProperty("status", true);
            json.addProperty("message", "Cart cleared successfully");
        } catch (Exception e) {
            json.addProperty("status", false);
            json.addProperty("message", "Error clearing cart");
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            e.printStackTrace();
        }

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(gson.toJson(json));
    }
}
