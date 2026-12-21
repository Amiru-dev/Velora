package controller;

import com.google.gson.Gson;
import hibernate.HibernateUtil;
import hibernate.Orders;
import hibernate.OrderItems;
import hibernate.User;
import org.hibernate.*;
import org.hibernate.criterion.Order;
import org.hibernate.criterion.Restrictions;
import org.hibernate.FetchMode;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import java.io.*;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@WebServlet(name = "GetOrderHistory", urlPatterns = {"/GetOrderHistory"})
public class GetOrderHistory extends HttpServlet {

    protected void processRequest(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        Map<String, Object> map = new HashMap<>();
        Gson gson = new Gson();
        Session session = null;

        try {
            session = HibernateUtil.getSessionFactory().openSession();

            // Get logged-in user ID from session
            HttpSession httpSession = request.getSession();
            // Get logged-in user from session
            User user = (User) httpSession.getAttribute("user");
            if (user == null) {
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                map.put("status", false);
                map.put("message", "User not logged in");
                response.getWriter().print(gson.toJson(map));
                return;
            }
            Integer userId = user.getId();

            Criteria ordersCriteria = session.createCriteria(Orders.class, "o");
            ordersCriteria.add(Restrictions.eq("user.id", userId)); // Filter by user
            ordersCriteria.setFetchMode("user", FetchMode.JOIN);
            ordersCriteria.addOrder(Order.desc("createdAt"));
            List<Orders> orders = ordersCriteria.list();

            if (orders != null && !orders.isEmpty()) {
                List<Map<String, Object>> orderList = new ArrayList<>();
                SimpleDateFormat dateFormat = new SimpleDateFormat("MMM dd, yyyy");

                for (Orders order : orders) {
                    Map<String, Object> orderMap = new HashMap<>();
                    orderMap.put("id", order.getId());
                    orderMap.put("createdAt", dateFormat.format(order.getCreatedAt()));

                    Criteria itemsCriteria = session.createCriteria(OrderItems.class, "oi");
                    itemsCriteria.setFetchMode("product", FetchMode.JOIN);
                    itemsCriteria.setFetchMode("orderStatus", FetchMode.JOIN);
                    itemsCriteria.add(Restrictions.eq("orders.id", order.getId()));
                    List<OrderItems> items = itemsCriteria.list();

                    List<Map<String, Object>> productsList = new ArrayList<>();
                    double orderTotal = 0.0;
                    double shipping = 0.0;
                    boolean shippingSet = false;

                    for (OrderItems item : items) {
                        Map<String, Object> productMap = new HashMap<>();
                        double currentPrice = item.getProduct() != null ? item.getProduct().getPrice() : 0.0;
                        double unitPrice = item.getUnitPrice() > 0 ? item.getUnitPrice() : currentPrice;
                        productMap.put("title", item.getProduct() != null
                                ? item.getProduct().getTitle() : "Unavailable product");
                        productMap.put("quantity", item.getQty());
                        productMap.put("price", unitPrice);
                        productMap.put("status", item.getOrderStatus() != null
                                ? item.getOrderStatus().getValue() : "Pending");
                        productsList.add(productMap);

                        // Calculate order total from the price captured at order time.
                        orderTotal += unitPrice * item.getQty();

                        if (!shippingSet && item.getDeliveryTypes() != null) {
                            shipping = item.getDeliveryTypes().getPrice();
                            shippingSet = true;
                        }
                    }

                    orderMap.put("products", productsList);
                    orderMap.put("subtotal", orderTotal);
                    orderMap.put("shipping", shipping);
                    orderMap.put("total", orderTotal + shipping);
                    orderList.add(orderMap);
                }

                map.put("status", true);
                map.put("orders", orderList);

            } else {
                map.put("status", false);
                map.put("message", "No orders found");
            }

        } catch (Exception e) {
            map.put("status", false);
            map.put("message", "Error fetching order reports");
            e.printStackTrace();
        } finally {
            if (session != null) {
                session.close();
            }
        }

        try (PrintWriter out = response.getWriter()) {
            out.print(gson.toJson(map));
        }
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        processRequest(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        processRequest(request, response);
    }
}
