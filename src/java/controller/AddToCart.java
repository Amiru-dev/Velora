package controller;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import hibernate.Cart;
import hibernate.HibernateUtil;
import hibernate.Product;
import hibernate.User;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import model.Util;
import org.hibernate.Criteria;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.hibernate.criterion.Restrictions;

@WebServlet(name = "AddToCart", urlPatterns = {"/AddToCart"})
public class AddToCart extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        String prId = request.getParameter("prId");
        String qtyText = request.getParameter("qty");

        Gson gson = new Gson();
        JsonObject responseObject = new JsonObject();
        responseObject.addProperty("status", false);

        if (!Util.isInteger(prId) || !Util.isInteger(qtyText)) {
            responseObject.addProperty("message", "Invalid product or quantity");
            write(response, gson, responseObject);
            return;
        }

        int productId = Integer.parseInt(prId);
        int qty = Integer.parseInt(qtyText);
        if (qty < 1) {
            responseObject.addProperty("message", "Quantity must be at least 1");
            write(response, gson, responseObject);
            return;
        }

        SessionFactory sf = HibernateUtil.getSessionFactory();
        Session s = null;
        Transaction tr = null;

        try {
            s = sf.openSession();
            tr = s.beginTransaction();

            Product product = (Product) s.get(Product.class, productId);
            if (product == null || product.getStatus() == null
                    || !"Active".equalsIgnoreCase(product.getStatus().getValue())) {
                responseObject.addProperty("message", "Product not found");
            } else {
                User sessionUser = (User) request.getSession().getAttribute("user");
                User user = sessionUser == null ? null : (User) s.get(User.class, sessionUser.getId());
                if (user != null) {
                    Criteria criteria = s.createCriteria(Cart.class);
                    criteria.add(Restrictions.eq("user.id", user.getId()));
                    criteria.add(Restrictions.eq("product.id", product.getId()));
                    Cart cart = (Cart) criteria.uniqueResult();

                    int newQty = (cart == null ? 0 : cart.getQty()) + qty;
                    if (newQty > product.getQty()) {
                        responseObject.addProperty("message", "Insufficient stock for this product");
                    } else if (cart == null) {
                        cart = new Cart();
                        cart.setQty(qty);
                        cart.setUser(user);
                        cart.setProduct(product);
                        s.save(cart);
                        tr.commit();
                        responseObject.addProperty("status", true);
                        responseObject.addProperty("message", "Product added to the cart");
                    } else {
                        cart.setQty(newQty);
                        s.update(cart);
                        tr.commit();
                        responseObject.addProperty("status", true);
                        responseObject.addProperty("message", "Product cart updated");
                    }
                } else {
                    HttpSession session = request.getSession(true);
                    // A logged-in user whose row disappeared is treated as a guest.
                    List<Cart> sessionCarts = (List<Cart>) session.getAttribute("sessionCart");
                    if (sessionCarts == null) {
                        sessionCarts = new ArrayList<>();
                        session.setAttribute("sessionCart", sessionCarts);
                    }

                    Cart existing = null;
                    for (Cart cart : sessionCarts) {
                        if (cart.getProduct() != null && cart.getProduct().getId() == productId) {
                            existing = cart;
                            break;
                        }
                    }

                    int newQty = (existing == null ? 0 : existing.getQty()) + qty;
                    if (newQty > product.getQty()) {
                        responseObject.addProperty("message", "Insufficient stock for this product");
                    } else if (existing == null) {
                        Cart cart = new Cart();
                        cart.setId(nextSessionCartId(session));
                        cart.setQty(qty);
                        cart.setUser(null);
                        cart.setProduct(product);
                        sessionCarts.add(cart);
                        responseObject.addProperty("status", true);
                        responseObject.addProperty("message", "Product added to the cart");
                    } else {
                        existing.setQty(newQty);
                        responseObject.addProperty("status", true);
                        responseObject.addProperty("message", "Product cart updated");
                    }

                    // Nothing was written to the database on the guest path.
                    // End the transaction anyway: an open transaction would be
                    // handed back to the connection pool still active, freezing
                    // that connection's read snapshot.
                    tr.rollback();
                }
            }

            if (!responseObject.get("status").getAsBoolean() && tr.isActive()) {
                tr.rollback();
            }
        } catch (Exception e) {
            if (tr != null && tr.isActive()) {
                tr.rollback();
            }
            responseObject.addProperty("message", "Unable to add the product to the cart");
            e.printStackTrace();
        } finally {
            // Safety net: never return a connection to the pool with an open
            // transaction. Hibernate's built-in pool does not reset connection
            // state, so a leftover transaction would permanently freeze that
            // connection's read snapshot and make later reads return stale rows.
            HibernateUtil.endTransaction(tr);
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

    private static int nextSessionCartId(HttpSession session) {
        Integer current = (Integer) session.getAttribute("sessionCartSequence");
        int next = current == null ? -1 : current - 1;
        session.setAttribute("sessionCartSequence", next);
        return next;
    }

    private static void write(HttpServletResponse response, Gson gson, JsonObject object) throws IOException {
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(gson.toJson(object));
    }
}
