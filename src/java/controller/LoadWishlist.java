package controller;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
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
import org.hibernate.criterion.Order;
import org.hibernate.criterion.Restrictions;

@WebServlet(name = "LoadWishlist", urlPatterns = {"/LoadWishlist"})
public class LoadWishlist extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        Gson gson = new Gson();
        JsonObject responseObject = new JsonObject();
        responseObject.addProperty("status", false);

        User user = (User) request.getSession(false).getAttribute("user");
        if (user == null) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json");
            response.getWriter().write("{\"status\":false,\"message\":\"Session expired\"}");
            return;
        }

        Session s = null;
        try {
            SessionFactory sf = HibernateUtil.getSessionFactory();
            s = sf.openSession();

            Criteria criteria = s.createCriteria(Wishlist.class);
            criteria.add(Restrictions.eq("user.id", user.getId()));
            criteria.addOrder(Order.desc("id"));
            List<Wishlist> wishlist = criteria.list();

            JsonArray items = new JsonArray();
            for (Wishlist item : wishlist) {
                Product product = item.getProduct();
                if (product == null || product.getStatus() == null
                        || !"Active".equalsIgnoreCase(product.getStatus().getValue())) {
                    continue;
                }
                JsonObject itemJson = new JsonObject();
                itemJson.addProperty("id", item.getId());
                itemJson.addProperty("productId", product.getId());
                itemJson.addProperty("title", product.getTitle());
                itemJson.addProperty("price", product.getPrice());
                items.add(itemJson);
            }

            responseObject.add("items", items);
            responseObject.addProperty("status", true);
        } finally {
            if (s != null) {
                s.close();
            }
        }

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(gson.toJson(responseObject));
    }
}
