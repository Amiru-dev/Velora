package controller;

import com.google.gson.Gson;
import hibernate.HibernateUtil;
import hibernate.Orders;
import hibernate.OrderItems;
import java.io.IOException;
import java.io.PrintWriter;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import org.hibernate.Criteria;
import org.hibernate.Session;
import org.hibernate.criterion.Order;
import org.hibernate.criterion.Projections;
import org.hibernate.criterion.Restrictions;

@WebServlet(name = "GetOrders", urlPatterns = {"/GetOrders"})
public class GetOrders extends HttpServlet {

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

            Criteria countCriteria = session.createCriteria(Orders.class);
            countCriteria.setProjection(Projections.rowCount());
            Long totalObj = (Long) countCriteria.uniqueResult();
            long total = totalObj == null ? 0 : totalObj;

            int lastPage = (int) Math.max(1, (total + pageSize - 1) / pageSize);
            if (page > lastPage) {
                page = lastPage;
            }

            // Criteria: get all orders sorted by createdAt descending
            Criteria orderCriteria = session.createCriteria(Orders.class);
            orderCriteria.addOrder(Order.desc("createdAt"));
            orderCriteria.addOrder(Order.desc("id"));
            orderCriteria.setFirstResult((page - 1) * pageSize);
            orderCriteria.setMaxResults(pageSize);
            List orders = orderCriteria.list();

            if (orders != null && !orders.isEmpty()) {
                List<Map<String, Object>> orderList = new ArrayList<>();

                for (Object obj : orders) {
                    Orders order = (Orders) obj;

                    Map<String, Object> orderMap = new HashMap<>();
                    orderMap.put("id", order.getId());
                    orderMap.put("createdAt", new SimpleDateFormat("MMM dd, yyyy").format(order.getCreatedAt()));

                    Criteria itemCriteria = session.createCriteria(OrderItems.class);
                    itemCriteria.add(Restrictions.eq("orders.id", order.getId()));
                    List items = itemCriteria.list();

                    List<Map<String, Object>> productList = new ArrayList<>();
                    for (Object itemObj : items) {
                        OrderItems item = (OrderItems) itemObj;

                        Map<String, Object> productMap = new HashMap<>();
                        productMap.put("title", item.getProduct().getTitle());
                        productMap.put("quantity", item.getQty());
                        productMap.put("status", item.getOrderStatus().getValue());

                        productList.add(productMap);
                    }

                    orderMap.put("products", productList);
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
            map.put("message", "Error fetching orders");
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
