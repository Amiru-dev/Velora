package controller;

import com.google.gson.Gson;
import hibernate.HibernateUtil;
import hibernate.Product;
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

@WebServlet(name = "Search", urlPatterns = {"/Search"})
public class Search extends HttpServlet {

    private static final int ACTIVE_STATUS_ID = 2;
    private static final int DEFAULT_LIMIT = 20;
    private static final int MAX_LIMIT = 50;
    private static final int MAX_TERM_LENGTH = 100;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String searchTerm = request.getParameter("term");
        if (searchTerm != null) {
            searchTerm = searchTerm.trim();
        }

        int limit = DEFAULT_LIMIT;
        String limitParam = request.getParameter("limit");
        if (limitParam != null) {
            try {
                limit = Math.min(MAX_LIMIT, Math.max(1, Integer.parseInt(limitParam)));
            } catch (NumberFormatException ignored) {
                limit = DEFAULT_LIMIT;
            }
        }

        SessionFactory sf = HibernateUtil.getSessionFactory();
        Session session = null;

        try {
            session = sf.openSession();
            Criteria criteria = session.createCriteria(Product.class);

            if (searchTerm != null && !searchTerm.isEmpty()
                    && searchTerm.length() <= MAX_TERM_LENGTH) {
                criteria.add(Restrictions.ilike("title", "%" + searchTerm + "%"));
            }
            // Never expose pending/rejected products through search.
            criteria.add(Restrictions.eq("status.id", ACTIVE_STATUS_ID));
            criteria.addOrder(Order.desc("id"));
            criteria.setMaxResults(limit);

            List<Product> products = criteria.list();
            for (Product product : products) {
                // The seller entity contains the password hash; never serialise it.
                product.setUser(null);
            }

            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            response.getWriter().write(new Gson().toJson(products));
        } finally {
            if (session != null) {
                session.close();
            }
        }
    }
}
