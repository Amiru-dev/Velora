package controller;

import com.google.gson.Gson;
import hibernate.HibernateUtil;
import hibernate.Model;
import hibernate.OrderItems;
import hibernate.Orders;
import hibernate.Product;
import hibernate.User;
import java.io.IOException;
import java.io.PrintWriter;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import org.hibernate.Session;

/**
 * Admin dashboard aggregates. Admin-only (see {@link model.AdminApiFilter}).
 */
@WebServlet(name = "GetDashboard", urlPatterns = {"/GetDashboard"})
public class GetDashboard extends HttpServlet {

    private static final int RECENT_ORDER_LIMIT = 5;
    private static final int SALES_MONTHS = 12;

    protected void processRequest(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        Map<String, Object> map = new HashMap<>();
        Gson gson = new Gson();
        Session session = null;

        try {
            session = HibernateUtil.getSessionFactory().openSession();

            long totalProducts = count(session, "select count(p) from Product p");
            long totalUsers = count(session, "select count(u) from User u");
            long totalOrders = count(session, "select count(o) from Orders o");

            // Build the last 12 month buckets (oldest first) so months without
            // sales are still shown as zero on the chart.
            Map<String, Double> monthlyBuckets = new LinkedHashMap<>();
            Map<String, String> monthlyLabels = new HashMap<>();
            Calendar cal = Calendar.getInstance();
            cal.set(Calendar.DAY_OF_MONTH, 1);
            cal.set(Calendar.HOUR_OF_DAY, 0);
            cal.set(Calendar.MINUTE, 0);
            cal.set(Calendar.SECOND, 0);
            cal.set(Calendar.MILLISECOND, 0);
            cal.add(Calendar.MONTH, -(SALES_MONTHS - 1));
            SimpleDateFormat keyFormat = new SimpleDateFormat("yyyy-MM");
            SimpleDateFormat labelFormat = new SimpleDateFormat("MMM yy");
            for (int i = 0; i < SALES_MONTHS; i++) {
                String key = keyFormat.format(cal.getTime());
                monthlyBuckets.put(key, 0.0);
                monthlyLabels.put(key, labelFormat.format(cal.getTime()));
                cal.add(Calendar.MONTH, 1);
            }

            // Group order items by order once for totals, status and line sums.
            List<OrderItems> allItems = session.createQuery("select oi from OrderItems oi").list();
            Map<Integer, List<OrderItems>> itemsByOrder = new HashMap<>();
            for (OrderItems item : allItems) {
                Orders order = item.getOrders();
                if (order == null) {
                    continue;
                }
                List<OrderItems> list = itemsByOrder.get(order.getId());
                if (list == null) {
                    list = new ArrayList<>();
                    itemsByOrder.put(order.getId(), list);
                }
                list.add(item);
            }

            List<Orders> allOrders = session.createQuery(
                    "select o from Orders o order by o.createdAt desc, o.id desc").list();

            double totalIncome = 0.0;
            List<Map<String, Object>> recentOrders = new ArrayList<>();
            SimpleDateFormat dateFormat = new SimpleDateFormat("MMM dd, yyyy");

            for (Orders order : allOrders) {
                List<OrderItems> items = itemsByOrder.get(order.getId());
                double subtotal = 0.0;
                double delivery = 0.0;
                boolean deliverySet = false;
                Set<String> statuses = new LinkedHashSet<>();

                if (items != null) {
                    for (OrderItems item : items) {
                        subtotal += effectiveUnitPrice(item) * item.getQty();
                        if (!deliverySet && item.getDeliveryTypes() != null) {
                            delivery = item.getDeliveryTypes().getPrice();
                            deliverySet = true;
                        }
                        statuses.add(statusValue(item));
                    }
                }

                double orderTotal = subtotal + delivery;
                String status = summarizeStatus(statuses);

                // Only paid/delivered orders count as realized income.
                if (isPaidStatus(status)) {
                    totalIncome += orderTotal;
                    if (order.getCreatedAt() != null) {
                        String key = keyFormat.format(order.getCreatedAt());
                        Double current = monthlyBuckets.get(key);
                        if (current != null) {
                            monthlyBuckets.put(key, current + orderTotal);
                        }
                    }
                }

                if (recentOrders.size() < RECENT_ORDER_LIMIT) {
                    User user = order.getUser();
                    String customer = "";
                    if (user != null) {
                        customer = ((user.getFirst_name() != null ? user.getFirst_name() : "") + " "
                                + (user.getLast_name() != null ? user.getLast_name() : "")).trim();
                    }
                    Map<String, Object> orderMap = new HashMap<>();
                    orderMap.put("id", order.getId());
                    orderMap.put("customer", customer.isEmpty() ? "Unknown" : customer);
                    orderMap.put("createdAt", order.getCreatedAt() != null ? dateFormat.format(order.getCreatedAt()) : "");
                    orderMap.put("amount", orderTotal);
                    orderMap.put("status", status);
                    recentOrders.add(orderMap);
                }
            }

            List<Map<String, Object>> monthlySales = new ArrayList<>();
            for (Map.Entry<String, Double> entry : monthlyBuckets.entrySet()) {
                Map<String, Object> month = new HashMap<>();
                month.put("month", monthlyLabels.get(entry.getKey()));
                month.put("amount", entry.getValue());
                monthlySales.add(month);
            }

            // Product mix by brand (Product -> Model -> Brand).
            List<Product> products = session.createQuery("select p from Product p").list();
            Map<String, Integer> brandCounts = new HashMap<>();
            for (Product product : products) {
                String brandName = "Other";
                Model model = product.getModel();
                if (model != null && model.getBrand() != null
                        && model.getBrand().getName() != null
                        && !model.getBrand().getName().trim().isEmpty()) {
                    brandName = model.getBrand().getName().trim();
                }
                Integer count = brandCounts.get(brandName);
                brandCounts.put(brandName, count == null ? 1 : count + 1);
            }

            List<Map<String, Object>> categories = new ArrayList<>();
            for (Map.Entry<String, Integer> entry : brandCounts.entrySet()) {
                Map<String, Object> category = new HashMap<>();
                category.put("name", entry.getKey());
                category.put("count", entry.getValue());
                categories.add(category);
            }
            Collections.sort(categories, new Comparator<Map<String, Object>>() {
                @Override
                public int compare(Map<String, Object> a, Map<String, Object> b) {
                    int byCount = ((Integer) b.get("count")).compareTo((Integer) a.get("count"));
                    if (byCount != 0) {
                        return byCount;
                    }
                    return String.valueOf(a.get("name")).compareToIgnoreCase(String.valueOf(b.get("name")));
                }
            });

            map.put("status", true);
            map.put("totalIncome", totalIncome);
            map.put("totalOrders", totalOrders);
            map.put("totalProducts", totalProducts);
            map.put("totalUsers", totalUsers);
            map.put("monthlySales", monthlySales);
            map.put("categories", categories);
            map.put("recentOrders", recentOrders);

        } catch (Exception e) {
            map.put("status", false);
            map.put("message", "Error loading dashboard");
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

    private static long count(Session session, String hql) {
        Long value = (Long) session.createQuery(hql).uniqueResult();
        return value == null ? 0L : value;
    }

    private static double effectiveUnitPrice(OrderItems item) {
        if (item.getUnitPrice() > 0) {
            return item.getUnitPrice();
        }
        return item.getProduct() != null ? item.getProduct().getPrice() : 0.0;
    }

    private static String statusValue(OrderItems item) {
        if (item.getOrderStatus() != null && item.getOrderStatus().getValue() != null
                && !item.getOrderStatus().getValue().trim().isEmpty()) {
            return item.getOrderStatus().getValue().trim();
        }
        return "Pending";
    }

    private static boolean isPaidStatus(String status) {
        return "Paid".equalsIgnoreCase(status) || "Delivered".equalsIgnoreCase(status);
    }

    private static String summarizeStatus(Set<String> statuses) {
        if (statuses.isEmpty()) {
            return "Pending";
        }
        boolean hasPending = false;
        boolean hasPaid = false;
        boolean hasDelivered = false;
        String first = null;
        for (String status : statuses) {
            if (first == null) {
                first = status;
            }
            if ("Pending".equalsIgnoreCase(status)) {
                hasPending = true;
            } else if ("Paid".equalsIgnoreCase(status)) {
                hasPaid = true;
            } else if ("Delivered".equalsIgnoreCase(status)) {
                hasDelivered = true;
            }
        }
        if (hasPending) {
            return "Pending";
        }
        if (hasPaid) {
            return "Paid";
        }
        if (hasDelivered && statuses.size() == 1) {
            return "Delivered";
        }
        return first;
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
