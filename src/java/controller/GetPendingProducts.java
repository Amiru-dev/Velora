package controller;

import com.google.gson.Gson;
import hibernate.HibernateUtil;
import hibernate.Product;
import java.io.IOException;
import java.io.PrintWriter;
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

@WebServlet(name = "GetPendingProducts", urlPatterns = {"/GetPendingProducts"})
public class GetPendingProducts extends HttpServlet {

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

            // Count first so a page past the end falls back to the last page.
            Criteria countCriteria = session.createCriteria(Product.class);
            countCriteria.add(Restrictions.eq("status.id", 1));
            countCriteria.setProjection(Projections.rowCount());
            Long totalObj = (Long) countCriteria.uniqueResult();
            long total = totalObj == null ? 0 : totalObj;

            int lastPage = (int) Math.max(1, (total + pageSize - 1) / pageSize);
            if (page > lastPage) {
                page = lastPage;
            }

            // Criteria query: Get products where status.id = 1
            Criteria criteria = session.createCriteria(Product.class);
            criteria.add(Restrictions.eq("status.id", 1));  // Join + condition
            criteria.addOrder(Order.desc("created_at"));
            criteria.addOrder(Order.desc("id"));
            criteria.setFirstResult((page - 1) * pageSize);
            criteria.setMaxResults(pageSize);

            List<Product> products = criteria.list();

            if (products != null && !products.isEmpty()) {
                for (Product product : products) {
                    // Never expose the seller's account (and password hash).
                    product.setUser(null);
                }
                map.put("status", true);
                map.put("products", products);
            } else {
                map.put("status", false);
                map.put("message", "No pending products found");
            }
            map.put("currentPage", page);
            map.put("total", total);

        } catch (Exception e) {
            map.put("status", false);
            map.put("message", "Error fetching pending products");
            e.printStackTrace();
        } finally {
            if (session != null) {
                session.close();  // Important to close manually here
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