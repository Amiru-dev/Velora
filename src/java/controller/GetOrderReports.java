package controller;

import com.google.gson.Gson;
import hibernate.HibernateUtil;
import hibernate.Orders;
import hibernate.OrderItems;
import hibernate.User;
import org.hibernate.Session;
import org.hibernate.Criteria;
import org.hibernate.FetchMode;
import org.hibernate.criterion.Order;
import org.hibernate.criterion.Projections;
import org.hibernate.criterion.Restrictions;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.text.SimpleDateFormat;
import java.util.*;

@WebServlet(name = "GetOrderReports", urlPatterns = {"/GetOrderReports"})
public class GetOrderReports extends HttpServlet {

    protected void processRequest(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        Map<String, Object> map = new HashMap<>();
        Gson gson = new Gson();
        Session session = null;

        try {
            session = HibernateUtil.getSessionFactory().openSession();

            // Pagination setup (same page size as the Product Report)
            int page = 1;
            String pageParam = request.getParameter("page");
            if (pageParam != null) {
                try {
                    page = Integer.parseInt(pageParam.trim());
                } catch (NumberFormatException ignored) {
                    page = 1;
                }
            }
            if (page < 1) {
                page = 1;
            }
            int pageSize = 8;

            Long totalObj = (Long) session.createQuery("select count(o) from Orders o").uniqueResult();
            long total = totalObj == null ? 0 : totalObj;

            int lastPage = (int) Math.max(1, (total + pageSize - 1) / pageSize);
            if (page > lastPage) {
                page = lastPage;
            }

            Criteria ordersCriteria = session.createCriteria(Orders.class, "o");
            ordersCriteria.setFetchMode("user", FetchMode.JOIN);
            ordersCriteria.addOrder(Order.desc("createdAt"));
            ordersCriteria.addOrder(Order.desc("id"));
            ordersCriteria.setFirstResult((page - 1) * pageSize);
            ordersCriteria.setMaxResults(pageSize);
            List<Orders> orders = ordersCriteria.list();

            if (orders != null && !orders.isEmpty()) {
                List<Map<String, Object>> orderList = new ArrayList<>();
                SimpleDateFormat dateFormat = new SimpleDateFormat("MMM dd, yyyy");

                for (Orders order : orders) {
                    Map<String, Object> orderMap = new HashMap<>();
                    orderMap.put("id", order.getId());
                    orderMap.put("createdAt", order.getCreatedAt());

                    // Add user information
                    User user = order.getUser();
                    Map<String, String> userMap = new HashMap<>();
                    userMap.put("first_name", user.getFirst_name());
                    userMap.put("last_name", user.getLast_name());
                    orderMap.put("user", userMap);

                    Criteria itemsCriteria = session.createCriteria(OrderItems.class, "oi");
                    itemsCriteria.setFetchMode("product", FetchMode.JOIN);
                    itemsCriteria.setFetchMode("orderStatus", FetchMode.JOIN);
                    itemsCriteria.add(Restrictions.eq("orders.id", order.getId()));
                    List<OrderItems> items = itemsCriteria.list();

                    List<Map<String, Object>> productsList = new ArrayList<>();
                    for (OrderItems item : items) {
                        Map<String, Object> productMap = new HashMap<>();
                        productMap.put("title", item.getProduct().getTitle());
                        productMap.put("quantity", item.getQty());
                        productMap.put("status", item.getOrderStatus().getValue());
                        productsList.add(productMap);
                    }

                    orderMap.put("products", productsList);
                    orderList.add(orderMap);
                }

                map.put("status", true);
                map.put("orders", orderList);
            } else {
                map.put("status", false);
                map.put("message", "No orders found");
            }
            map.put("currentPage", page);
            map.put("total", total);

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
