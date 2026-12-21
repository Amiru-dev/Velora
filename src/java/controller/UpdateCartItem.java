package controller;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import hibernate.Cart;
import hibernate.HibernateUtil;
import hibernate.Product;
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

@WebServlet(name = "UpdateCartItem", urlPatterns = {"/UpdateCartItem"})
public class UpdateCartItem extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        Gson gson = new Gson();
        JsonObject responseObject = new JsonObject();
        responseObject.addProperty("status", false);

        int cartId;
        int qty;
        try {
            cartId = Integer.parseInt(request.getParameter("cartId"));
            qty = Integer.parseInt(request.getParameter("qty"));
        } catch (Exception e) {
            responseObject.addProperty("message", "Invalid cart ID or quantity");
            write(response, gson, responseObject);
            return;
        }

        if (qty < 1) {
            responseObject.addProperty("message", "Quantity must be at least 1");
            write(response, gson, responseObject);
            return;
        }

        User user = (User) request.getSession().getAttribute("user");
        SessionFactory sf = HibernateUtil.getSessionFactory();
        Session s = null;
        Transaction tx = null;

        try {
            s = sf.openSession();
            tx = s.beginTransaction();

            if (user != null) {
                Cart cart = (Cart) s.get(Cart.class, cartId);
                if (cart == null || cart.getUser() == null || cart.getUser().getId() != user.getId()) {
                    responseObject.addProperty("message", "Cart item not found");
                } else if (cart.getProduct() != null && qty > cart.getProduct().getQty()) {
                    responseObject.addProperty("message", "Insufficient stock for this product");
                } else {
                    cart.setQty(qty);
                    s.update(cart);
                    tx.commit();
                    responseObject.addProperty("status", true);
                    responseObject.addProperty("message", "Quantity updated successfully");
                }
            } else {
                List<Cart> sessionCarts = (List<Cart>) request.getSession().getAttribute("sessionCart");
                if (sessionCarts == null) {
                    responseObject.addProperty("message", "Cart not found in session");
                } else {
                    Cart target = null;
                    for (Cart cart : sessionCarts) {
                        if (cart.getId() == cartId) {
                            target = cart;
                            break;
                        }
                    }

                    if (target == null) {
                        responseObject.addProperty("message", "Cart item not found");
                    } else {
                        Product product = (Product) s.get(Product.class, target.getProduct().getId());
                        if (product == null || product.getStatus() == null
                                || !"Active".equalsIgnoreCase(product.getStatus().getValue())) {
                            responseObject.addProperty("message", "This product is no longer available");
                        } else if (qty > product.getQty()) {
                            responseObject.addProperty("message", "Insufficient stock for this product");
                        } else {
                            target.setQty(qty);
                            responseObject.addProperty("status", true);
                            responseObject.addProperty("message", "Quantity updated successfully");
                        }
                    }
                }
            }

            if (!responseObject.get("status").getAsBoolean() && tx.isActive()) {
                tx.rollback();
            }
        } catch (Exception e) {
            if (tx != null && tx.isActive()) {
                tx.rollback();
            }
            responseObject.addProperty("message", "Unable to update the cart item");
            e.printStackTrace();
        } finally {
            HibernateUtil.endTransaction(tx);
            if (s != null) {
                s.close();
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
