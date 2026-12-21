package controller;

import com.google.gson.Gson;
import hibernate.HibernateUtil;
import hibernate.User;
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

@WebServlet(name = "GetUsers", urlPatterns = {"/GetUsers"})
public class GetUsers extends HttpServlet {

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

            Criteria countCriteria = session.createCriteria(User.class);
            countCriteria.setProjection(Projections.rowCount());
            Long totalObj = (Long) countCriteria.uniqueResult();
            long total = totalObj == null ? 0 : totalObj;

            int lastPage = (int) Math.max(1, (total + pageSize - 1) / pageSize);
            if (page > lastPage) {
                page = lastPage;
            }

            // Legacy Criteria API
            Criteria criteria = session.createCriteria(User.class);
            criteria.addOrder(Order.desc("created_at"));
            criteria.addOrder(Order.desc("id"));
            criteria.setFirstResult((page - 1) * pageSize);
            criteria.setMaxResults(pageSize);

            List<User> users = criteria.list();

            if (users != null && !users.isEmpty()) {
                List<Map<String, String>> userList = new ArrayList<>();
                SimpleDateFormat dateFormat = new SimpleDateFormat("MMM dd, yyyy");
                
                for (User user : users) {
                    Map<String, String> userMap = new HashMap<>();
                    userMap.put("id", String.valueOf(user.getId()));
                    userMap.put("first_name", user.getFirst_name());
                    userMap.put("last_name", user.getLast_name());
                    userMap.put("email", user.getEmail());
                    userMap.put("createdAt", dateFormat.format(user.getCreated_at()));
                    userList.add(userMap);
                }
                
                map.put("status", true);
                map.put("users", userList);
            } else {
                map.put("status", false);
                map.put("message", "No users found");
            }
            map.put("currentPage", page);
            map.put("total", total);

        } catch (Exception e) {
            map.put("status", false);
            map.put("message", "Error fetching users");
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