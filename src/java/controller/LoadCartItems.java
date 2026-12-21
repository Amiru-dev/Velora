package controller;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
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
import org.hibernate.Criteria;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.criterion.Restrictions;

@WebServlet(name = "LoadCartItems", urlPatterns = {"/LoadCartItems"})
public class LoadCartItems extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        Gson gson = new Gson();
        JsonObject responseObject = new JsonObject();
        responseObject.addProperty("status", true);

        User user = (User) request.getSession().getAttribute("user");
        JsonArray cartArray = new JsonArray();

        if (user != null) {
            Session s = null;
            try {
                SessionFactory sf = HibernateUtil.getSessionFactory();
                s = sf.openSession();
                Criteria criteria = s.createCriteria(Cart.class);
                criteria.add(Restrictions.eq("user.id", user.getId()));
                List<Cart> cartList = criteria.list();
                for (Cart cart : cartList) {
                    cartArray.add(toJson(cart));
                }
            } finally {
                if (s != null) {
                    s.close();
                }
            }
        } else {
            List<Cart> sessionCarts = (List<Cart>) request.getSession().getAttribute("sessionCart");
            if (sessionCarts != null) {
                for (Cart cart : sessionCarts) {
                    cartArray.add(toJson(cart));
                }
            }
        }

        responseObject.add("cartItems", cartArray);
        if (cartArray.size() == 0) {
            responseObject.addProperty("message", "Your cart is empty...");
        }

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(gson.toJson(responseObject));
    }

    private static JsonObject toJson(Cart cart) {
        JsonObject cartJson = new JsonObject();
        cartJson.addProperty("id", cart.getId());
        cartJson.addProperty("qty", cart.getQty());

        JsonObject productJson = new JsonObject();
        if (cart.getProduct() != null) {
            productJson.addProperty("id", cart.getProduct().getId());
            productJson.addProperty("title", cart.getProduct().getTitle());
            productJson.addProperty("price", cart.getProduct().getPrice());
        }
        cartJson.add("product", productJson);
        return cartJson;
    }
}
