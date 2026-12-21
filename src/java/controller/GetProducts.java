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

@WebServlet(name = "GetProducts", urlPatterns = {"/GetProducts"})
public class GetProducts extends HttpServlet {

    protected void processRequest(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        Map<String, Object> map = new HashMap<>();
        Gson gson = new Gson();
        Session session = null;

        try {
            session = HibernateUtil.getSessionFactory().openSession();

            // Pagination setup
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

            Criteria countCriteria = session.createCriteria(Product.class);
            countCriteria.setProjection(Projections.rowCount());
            Long totalObj = (Long) countCriteria.uniqueResult();
            long total = totalObj == null ? 0 : totalObj;

            int lastPage = (int) Math.max(1, (total + pageSize - 1) / pageSize);
            if (page > lastPage) {
                page = lastPage;
            }

            Criteria criteria = session.createCriteria(Product.class);
            criteria.addOrder(Order.desc("created_at"));
            criteria.addOrder(Order.desc("id"));

            // Apply pagination
            criteria.setFirstResult((page - 1) * pageSize);
            criteria.setMaxResults(pageSize);

            List<Product> products = criteria.list();

            for (Product p : products) {
                if (p.getColor() != null) p.getColor().getValue();
                if (p.getStorage() != null) p.getStorage().getValue();
                if (p.getStatus() != null) p.getStatus().getValue();
                if (p.getModel() != null) {
                    p.getModel().getName();
                    if (p.getModel().getBrand() != null) p.getModel().getBrand().getName();
                }
                // Never expose the seller's/adder's account (and password hash).
                p.setUser(null);
            }

            if (!products.isEmpty()) {
                map.put("status", true);
                map.put("products", products);
            } else {
                map.put("status", false);
                map.put("message", "No products found");
            }
            map.put("currentPage", page);
            map.put("total", total);

        } catch (Exception e) {
            map.put("status", false);
            map.put("message", "Error fetching products");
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