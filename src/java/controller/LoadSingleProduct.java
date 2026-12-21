package controller;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import hibernate.HibernateUtil;
import hibernate.Model;
import hibernate.Product;
import java.io.IOException;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import model.Util;
import org.hibernate.Criteria;
import org.hibernate.FlushMode;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.criterion.Restrictions;

@WebServlet(name = "LoadSingleProduct", urlPatterns = {"/LoadSingleProduct"})
public class LoadSingleProduct extends HttpServlet {

    private static final int ACTIVE_STATUS_ID = 2;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        Gson gson = new Gson();
        JsonObject responseObject = new JsonObject();
        responseObject.addProperty("status", false);

        String productId = request.getParameter("id");
        if (Util.isInteger(productId)) {
            SessionFactory sf = HibernateUtil.getSessionFactory();
            Session s = null;
            try {
                s = sf.openSession();
                s.setFlushMode(FlushMode.MANUAL);

                Product product = (Product) s.get(Product.class, Integer.valueOf(productId));
                if (product == null || product.getStatus() == null
                        || !"Active".equalsIgnoreCase(product.getStatus().getValue())) {
                    responseObject.addProperty("message", "Product Not Found!");
                } else {
                    Criteria modelCriteria = s.createCriteria(Model.class);
                    modelCriteria.add(Restrictions.eq("brand", product.getModel().getBrand()));
                    List<Model> modelList = modelCriteria.list();

                    Criteria similarCriteria = s.createCriteria(Product.class);
                    similarCriteria.add(Restrictions.in("model", modelList));
                    similarCriteria.add(Restrictions.ne("id", product.getId()));
                    similarCriteria.add(Restrictions.eq("status.id", ACTIVE_STATUS_ID));
                    similarCriteria.setMaxResults(6);
                    List<Product> productList = similarCriteria.list();

                    product.setUser(null);
                    for (Product similar : productList) {
                        similar.setUser(null);
                    }

                    responseObject.add("product", gson.toJsonTree(product));
                    responseObject.add("productList", gson.toJsonTree(productList));
                    responseObject.addProperty("status", true);
                }
            } catch (Exception e) {
                responseObject.addProperty("message", "Product Not Found!");
            } finally {
                if (s != null) {
                    s.close();
                }
            }
        }

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(gson.toJson(responseObject));
    }
}
