package controller;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import hibernate.Address;
import hibernate.City;
import hibernate.DeliveryTypes;
import hibernate.HibernateUtil;
import hibernate.OrderItems;
import hibernate.Orders;
import hibernate.Product;
import hibernate.User;
import java.io.IOException;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import model.Util;
import org.hibernate.Query;
import org.hibernate.Session;
import org.hibernate.SessionFactory;

@WebServlet("/GetInvoiceDetails")
public class GetInvoiceDetails extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        Gson gson = new Gson();
        JsonObject result = new JsonObject();
        result.addProperty("status", false);

        HttpSession httpSession = request.getSession(false);
        User sessionUser = httpSession == null ? null : (User) httpSession.getAttribute("user");
        if (sessionUser == null) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            result.addProperty("message", "Please sign in to view this invoice");
            response.getWriter().write(gson.toJson(result));
            return;
        }

        String orderId = request.getParameter("order_id");
        String digits = orderId == null ? "" : orderId.replaceAll("\\D", "");
        if (!Util.isInteger(digits)) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.setContentType("application/json");
            result.addProperty("message", "Invalid order ID");
            response.getWriter().write(gson.toJson(result));
            return;
        }

        Session session = null;
        try {
            SessionFactory sf = HibernateUtil.getSessionFactory();
            session = sf.openSession();

            Orders order = (Orders) session.get(Orders.class, Integer.valueOf(digits));
            if (order == null) {
                response.setStatus(HttpServletResponse.SC_NOT_FOUND);
                result.addProperty("message", "Order not found");
            } else if (order.getUser() == null
                    || (order.getUser().getId() != sessionUser.getId()
                    && !Boolean.TRUE.equals(httpSession.getAttribute("isAdmin")))) {
                // Prevent insecure direct object references: only the buyer
                // (or an administrator) may read an invoice.
                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                result.addProperty("message", "You are not allowed to view this invoice");
            } else {
                Query itemQuery = session.createQuery(
                        "SELECT oi FROM OrderItems oi JOIN FETCH oi.product WHERE oi.orders = :order");
                itemQuery.setParameter("order", order);
                List<OrderItems> items = itemQuery.list();

                if (items.isEmpty()) {
                    response.setStatus(HttpServletResponse.SC_NOT_FOUND);
                    result.addProperty("message", "Order has no items");
                } else {
                    User user = order.getUser();
                    Address address = order.getAddress();
                    City city = address == null ? null : address.getCity();

                    JsonObject orderJson = new JsonObject();
                    orderJson.addProperty("id", String.format("%05d", order.getId()));
                    orderJson.addProperty("created_at",
                            order.getCreatedAt() != null ? order.getCreatedAt().toString() : "");

                    JsonObject userJson = new JsonObject();
                    userJson.addProperty("id", user.getId());
                    userJson.addProperty("first_name", user.getFirst_name());
                    userJson.addProperty("last_name", user.getLast_name());
                    userJson.addProperty("email", user.getEmail());

                    JsonObject addressJson = new JsonObject();
                    if (address != null) {
                        addressJson.addProperty("line_1", address.getLineOne());
                        addressJson.addProperty("line_2",
                                address.getLineTwo() != null ? address.getLineTwo() : "");
                        addressJson.addProperty("postal_code", address.getPostalCode());
                        addressJson.addProperty("mobile", address.getMobile());
                    }

                    JsonObject cityJson = new JsonObject();
                    cityJson.addProperty("name", city != null ? city.getName() : "");

                    JsonArray itemsArray = new JsonArray();
                    double subTotal = 0.0;
                    double shipping = 0.0;
                    boolean shippingSet = false;
                    String status = "Pending";

                    for (OrderItems item : items) {
                        Product product = item.getProduct();
                        double unitPrice = item.getUnitPrice() > 0
                                ? item.getUnitPrice()
                                : (product != null ? product.getPrice() : 0.0);
                        double lineTotal = unitPrice * item.getQty();
                        subTotal += lineTotal;

                        if (!shippingSet && item.getDeliveryTypes() != null) {
                            shipping = item.getDeliveryTypes().getPrice();
                            shippingSet = true;
                        }
                        if (item.getOrderStatus() != null) {
                            status = item.getOrderStatus().getValue();
                        }

                        JsonObject itemJson = new JsonObject();
                        itemJson.addProperty("qty", item.getQty());
                        itemJson.addProperty("unit_price", unitPrice);
                        itemJson.addProperty("line_total", lineTotal);

                        JsonObject productJson = new JsonObject();
                        productJson.addProperty("title", product != null ? product.getTitle() : "Unavailable product");
                        productJson.addProperty("price", unitPrice);

                        itemJson.add("product", productJson);
                        itemsArray.add(itemJson);
                    }

                    orderJson.addProperty("status", status);

                    result.add("order", orderJson);
                    result.add("user", userJson);
                    result.add("address", addressJson);
                    result.add("city", cityJson);
                    result.add("items", itemsArray);
                    result.addProperty("subtotal", subTotal);
                    result.addProperty("shipping", shipping);
                    result.addProperty("total", subTotal + shipping);
                    result.addProperty("status", true);
                }
            }
        } catch (Exception e) {
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            result.addProperty("status", false);
            result.addProperty("message", "Unable to load this invoice");
            e.printStackTrace();
        } finally {
            if (session != null) {
                session.close();
            }
        }

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(gson.toJson(result));
    }
}
