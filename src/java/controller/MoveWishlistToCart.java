package controller;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import hibernate.Cart;
import hibernate.HibernateUtil;
import hibernate.Product;
import hibernate.User;
import hibernate.Wishlist;
import java.io.IOException;
import java.util.List;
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

@WebServlet(name = "MoveWishlistToCart", urlPatterns = {"/MoveWishlistToCart"})
public class MoveWishlistToCart extends HttpServlet {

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

        Session s = null;
        Transaction tx = null;

        try {
            SessionFactory sf = HibernateUtil.getSessionFactory();
            s = sf.openSession();
            tx = s.beginTransaction();

            // Re-fetch user from the current session to avoid detached entity issues
            User dbUser = (User) s.get(User.class, user.getId());
            if (dbUser == null) {
                responseObject.addProperty("message", "Your account no longer exists");
                tx.rollback();
                write(response, gson, responseObject);
                return;
            }

            // Load wishlist items for this user
            Criteria wishlistCriteria = s.createCriteria(Wishlist.class);
            wishlistCriteria.add(Restrictions.eq("user.id", dbUser.getId()));
            List<Wishlist> wishlistItems = wishlistCriteria.list();

            int moved = 0;
            for (Wishlist wishItem : wishlistItems) {
                Product product = wishItem.getProduct();
                if (product == null || product.getStatus() == null
                        || !"Active".equalsIgnoreCase(product.getStatus().getValue())) {
                    continue;
                }

                // Check if already in cart
                Criteria cartCriteria = s.createCriteria(Cart.class);
                cartCriteria.add(Restrictions.eq("user.id", dbUser.getId()));
                cartCriteria.add(Restrictions.eq("product.id", product.getId()));
                Cart existingCart = (Cart) cartCriteria.uniqueResult();

                if (existingCart == null) {
                    Cart cart = new Cart();
                    cart.setQty(1);
                    cart.setUser(dbUser);
                    cart.setProduct(product);
                    s.save(cart);
                    moved++;
                }

                // Remove from wishlist
                s.delete(wishItem);
            }

            tx.commit();
            responseObject.addProperty("status", true);
            responseObject.addProperty("message", moved + " item(s) moved to cart");
        } catch (Exception e) {
            if (tx != null && tx.isActive()) {
                tx.rollback();
            }
            responseObject.addProperty("message", "Unable to move items to cart");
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
