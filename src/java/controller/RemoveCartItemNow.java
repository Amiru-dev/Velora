package controller;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import hibernate.Cart;
import hibernate.HibernateUtil;
import hibernate.User;
import java.io.IOException;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;

@WebServlet(name = "RemoveCartItemNow", urlPatterns = {"/RemoveCartItemNow"})
public class RemoveCartItemNow extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        Gson gson = new Gson();
        JsonObject responseObject = new JsonObject();
        responseObject.addProperty("status", false);

        int cartId;
        try {
            cartId = Integer.parseInt(request.getParameter("cartId"));
        } catch (Exception e) {
            responseObject.addProperty("message", "Invalid cart ID");
            write(response, gson, responseObject);
            return;
        }

        User user = (User) request.getSession().getAttribute("user");

        if (user != null) {
            SessionFactory sf = HibernateUtil.getSessionFactory();
            Session s = null;
            Transaction tx = null;
            try {
                s = sf.openSession();
                tx = s.beginTransaction();

                Cart cart = (Cart) s.get(Cart.class, cartId);
                if (cart != null && cart.getUser() != null && cart.getUser().getId() == user.getId()) {
                    s.delete(cart);
                    tx.commit();
                    responseObject.addProperty("status", true);
                    responseObject.addProperty("message", "Item removed from cart");
                } else {
                    responseObject.addProperty("message", "Cart item not found");
                }

                if (!responseObject.get("status").getAsBoolean() && tx.isActive()) {
                    tx.rollback();
                }
            } catch (Exception e) {
                if (tx != null && tx.isActive()) {
                    tx.rollback();
                }
                responseObject.addProperty("message", "Unable to remove the cart item");
                e.printStackTrace();
            } finally {
                HibernateUtil.endTransaction(tx);
                if (s != null) {
                    s.close();
                }
            }
        } else {
            List<Cart> sessionCarts = (List<Cart>) request.getSession().getAttribute("sessionCart");
            if (sessionCarts == null || sessionCarts.isEmpty()) {
                responseObject.addProperty("message", "Your cart is empty");
            } else {
                Cart target = null;
                for (Cart cart : sessionCarts) {
                    if (cart.getId() == cartId) {
                        target = cart;
                        break;
                    }
                }
                // Backwards compatibility for carts created before unique ids existed.
                if (target == null && cartId == 0 && sessionCarts.size() == 1) {
                    target = sessionCarts.get(0);
                }

                if (target != null) {
                    sessionCarts.remove(target);
                    request.getSession().setAttribute("sessionCart", sessionCarts);
                    responseObject.addProperty("status", true);
                    responseObject.addProperty("message", "Item removed from cart");
                } else {
                    responseObject.addProperty("message", "Cart item not found");
                }
            }
        }

        write(response, gson, responseObject);
    }

    private static void write(HttpServletResponse response, Gson gson, JsonObject object) throws IOException {
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(gson.toJson(object));
    }
}
