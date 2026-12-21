package controller;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import hibernate.Address;
import hibernate.Cart;
import hibernate.City;
import hibernate.DeliveryTypes;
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
import org.hibernate.criterion.Order;
import org.hibernate.criterion.Restrictions;

@WebServlet(name = "LoadCheckOutData", urlPatterns = {"/LoadCheckOutData"})
public class LoadCheckOutData extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        Gson gson = new Gson();
        JsonObject responseObject = new JsonObject();
        responseObject.addProperty("status", false);

        User sessionUser = (User) request.getSession().getAttribute("user");
        if (sessionUser == null) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json");
            response.getWriter().write("{\"status\":false,\"message\":\"Session expired\"}");
            return;
        }

        Session s = null;
        try {
            SessionFactory sf = HibernateUtil.getSessionFactory();
            s = sf.openSession();

            // Current shipping address (latest one).
            Criteria addressCriteria = s.createCriteria(Address.class);
            addressCriteria.add(Restrictions.eq("user.id", sessionUser.getId()));
            addressCriteria.addOrder(Order.desc("id"));
            List<Address> addresses = addressCriteria.list();

            if (!addresses.isEmpty()) {
                Address address = addresses.get(0);
                JsonObject addressJson = new JsonObject();
                addressJson.addProperty("lineOne", address.getLineOne());
                addressJson.addProperty("lineTwo", address.getLineTwo());
                addressJson.addProperty("postalCode", address.getPostalCode());
                addressJson.addProperty("mobile", address.getMobile());

                JsonObject addressUser = new JsonObject();
                addressUser.addProperty("first_name", sessionUser.getFirst_name());
                addressUser.addProperty("last_name", sessionUser.getLast_name());
                addressJson.add("user", addressUser);

                if (address.getCity() != null) {
                    JsonObject cityJson = new JsonObject();
                    cityJson.addProperty("id", address.getCity().getId());
                    cityJson.addProperty("name", address.getCity().getName());
                    addressJson.add("city", cityJson);
                }
                responseObject.add("userAddress", addressJson);
            }

            Criteria cityCriteria = s.createCriteria(City.class);
            cityCriteria.addOrder(Order.asc("name"));
            responseObject.add("cityList", gson.toJsonTree(cityCriteria.list()));

            // Cart items - always return an array, even when empty.
            Criteria cartCriteria = s.createCriteria(Cart.class);
            cartCriteria.add(Restrictions.eq("user.id", sessionUser.getId()));
            List<Cart> cartList = cartCriteria.list();

            JsonArray carts = new JsonArray();
            for (Cart cart : cartList) {
                JsonObject cartJson = new JsonObject();
                cartJson.addProperty("id", cart.getId());
                cartJson.addProperty("qty", cart.getQty());

                JsonObject productJson = new JsonObject();
                productJson.addProperty("id", cart.getProduct().getId());
                productJson.addProperty("title", cart.getProduct().getTitle());
                productJson.addProperty("price", cart.getProduct().getPrice());
                cartJson.add("product", productJson);
                carts.add(cartJson);
            }
            responseObject.add("cartList", carts);
            if (cartList.isEmpty()) {
                responseObject.addProperty("message", "empty-cart");
            }

            Criteria deliveryCriteria = s.createCriteria(DeliveryTypes.class);
            deliveryCriteria.addOrder(Order.asc("id"));
            responseObject.add("deliveryTypes", gson.toJsonTree(deliveryCriteria.list()));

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
