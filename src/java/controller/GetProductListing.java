package controller;

import com.google.gson.Gson;
import hibernate.HibernateUtil;
import hibernate.Product;
import hibernate.User;
import org.hibernate.*;
import org.hibernate.criterion.Restrictions;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import java.io.IOException;
import java.io.PrintWriter;
import java.text.SimpleDateFormat;
import java.util.*;

@WebServlet(name = "GetProductListing", urlPatterns = {"/GetProductListing"})
public class GetProductListing extends HttpServlet {

    protected void processRequest(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        Map<String, Object> map = new HashMap<>();
        Gson gson = new Gson();
        Session session = null;

        try {
            session = HibernateUtil.getSessionFactory().openSession();

            // Get logged-in user from session
            HttpSession httpSession = request.getSession();
            User user = (User) httpSession.getAttribute("user");

            if (user == null) {
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                map.put("status", false);
                map.put("message", "User not logged in");
                response.getWriter().print(gson.toJson(map));
                return;
            }

            Criteria criteria = session.createCriteria(Product.class);
            criteria.add(Restrictions.eq("user.id", user.getId()));
            criteria.setFetchMode("status", FetchMode.JOIN);
            criteria.addOrder(org.hibernate.criterion.Order.desc("created_at"));
            
            List<Product> products = criteria.list();

            if (products != null && !products.isEmpty()) {
                List<Map<String, Object>> productList = new ArrayList<>();
                SimpleDateFormat dateFormat = new SimpleDateFormat("MMMM dd, yyyy");

                for (Product product : products) {
                    Map<String, Object> productMap = new HashMap<>();
                    productMap.put("id", product.getId());
                    productMap.put("title", product.getTitle());
                    productMap.put("price", product.getPrice());
                    productMap.put("quantity", product.getQty());
                    productMap.put("date", dateFormat.format(product.getCreated_at()));
                    productMap.put("status", product.getStatus() != null ? product.getStatus().getValue() : "Unknown");
                    
                    productList.add(productMap);
                }

                map.put("status", true);
                map.put("products", productList);
            } else {
                map.put("status", false);
                map.put("message", "No products found");
            }

        } catch (Exception e) {
            map.put("status", false);
            map.put("message", "Error fetching product listing");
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