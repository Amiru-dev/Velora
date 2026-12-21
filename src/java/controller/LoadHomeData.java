package controller;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import hibernate.Brand;
import hibernate.HibernateUtil;
import hibernate.Product;
import hibernate.Status;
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

@WebServlet(name = "LoadHomeData", urlPatterns = {"/LoadHomeData"})
public class LoadHomeData extends HttpServlet {

    private static final int ACTIVE_STATUS_ID = 2;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        Gson gson = new Gson();
        JsonObject responseObject = new JsonObject();
        responseObject.addProperty("status", false);

        SessionFactory sf = HibernateUtil.getSessionFactory();
        Session s = null;

        try {
            s = sf.openSession();

            Criteria brandCriteria = s.createCriteria(Brand.class);
            responseObject.add("brandList", gson.toJsonTree(brandCriteria.list()));

            Criteria productCriteria = s.createCriteria(Product.class);
            productCriteria.addOrder(Order.desc("id"));
            productCriteria.add(Restrictions.eq("status.id", ACTIVE_STATUS_ID));
            productCriteria.setMaxResults(8);

            List<Product> productList = productCriteria.list();
            for (Product product : productList) {
                product.setUser(null);
            }

            responseObject.add("productList", gson.toJsonTree(productList));
            responseObject.addProperty("status", true);
        } finally {
            if (s != null) {
                s.close();
            }
        }

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(gson.toJson(responseObject));
    }
}
