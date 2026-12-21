package controller;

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
import org.hibernate.Criteria;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.hibernate.criterion.Restrictions;

/**
 * Merges the guest (HttpSession) cart into the database cart after sign-in.
 */
@WebServlet(name = "CheckSessionCart", urlPatterns = {"/CheckSessionCart"})
public class CheckSessionCart extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        HttpSession httpSession = request.getSession(false);
        User user = httpSession == null ? null : (User) httpSession.getAttribute("user");
        response.setStatus(HttpServletResponse.SC_OK);
        if (user == null) {
            return;
        }
        mergeSessionCart(request, user);
    }

    /**
     * Merges guest cart items stored in the HttpSession into the signed-in
     * user's database cart. If the merge fails, the session cart is left
     * untouched so a later attempt can still move the items.
     */
    @SuppressWarnings("unchecked")
    public static void mergeSessionCart(HttpServletRequest request, User user) {
        HttpSession httpSession = request.getSession(false);
        if (httpSession == null || user == null) {
            return;
        }

        List<Cart> sessionCarts = (List<Cart>) httpSession.getAttribute("sessionCart");
        if (sessionCarts == null || sessionCarts.isEmpty()) {
            return;
        }

        SessionFactory sf = HibernateUtil.getSessionFactory();
        Session s = null;
        Transaction tr = null;
        boolean committed = false;

        try {
            s = sf.openSession();
            tr = s.beginTransaction();

            User dbUser = (User) s.get(User.class, user.getId());
            if (dbUser == null) {
                tr.rollback();
                return;
            }

            for (Cart guestCart : new ArrayList<>(sessionCarts)) {
                if (guestCart == null || guestCart.getProduct() == null || guestCart.getQty() < 1) {
                    continue;
                }

                Product product = (Product) s.get(Product.class, guestCart.getProduct().getId());
                if (product == null || product.getStatus() == null
                        || !"Active".equalsIgnoreCase(product.getStatus().getValue())) {
                    continue;
                }

                Criteria criteria = s.createCriteria(Cart.class);
                criteria.add(Restrictions.eq("user.id", dbUser.getId()));
                criteria.add(Restrictions.eq("product.id", product.getId()));
                Cart dbCart = (Cart) criteria.uniqueResult();

                if (dbCart == null) {
                    int qty = Math.min(guestCart.getQty(), product.getQty());
                    if (qty > 0) {
                        Cart cart = new Cart();
                        cart.setUser(dbUser);
                        cart.setProduct(product);
                        cart.setQty(qty);
                        s.save(cart);
                    }
                } else {
                    int qty = Math.min(dbCart.getQty() + guestCart.getQty(), product.getQty());
                    if (qty > 0 && qty != dbCart.getQty()) {
                        dbCart.setQty(qty);
                        dbCart.setUser(dbUser);
                        s.update(dbCart);
                    }
                }
            }

            tr.commit();
            committed = true;
        } catch (Exception e) {
            if (tr != null && tr.isActive()) {
                try {
                    tr.rollback();
                } catch (RuntimeException ignored) {
                }
            }
            e.printStackTrace();
        } finally {
            HibernateUtil.endTransaction(tr);
            if (s != null) {
                s.close();
            }
            if (committed) {
                httpSession.removeAttribute("sessionCart");
                httpSession.removeAttribute("sessionCartSequence");
            }
        }
    }
}
