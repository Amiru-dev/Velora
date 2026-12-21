package controller;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import hibernate.Brand;
import hibernate.Color;
import hibernate.HibernateUtil;
import hibernate.Model;
import hibernate.Product;
import hibernate.Quality;
import hibernate.Storage;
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

@WebServlet(name = "SearchProducts", urlPatterns = {"/SearchProducts"})
public class SearchProducts extends HttpServlet {

    private static final int MAX_RESULT = 6;
    private static final int MAX_UNPAGED_RESULT = 60;
    private static final int ACTIVE_ID = 2;
    private static final int MAX_TERM_LENGTH = 100;

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Gson gson = new Gson();
        JsonObject requestJson;
        try {
            requestJson = gson.fromJson(request.getReader(), JsonObject.class);
        } catch (RuntimeException e) {
            requestJson = null;
        }

        if (requestJson == null) {
            writeError(response, gson, "Invalid search request");
            return;
        }

        SessionFactory sf = HibernateUtil.getSessionFactory();
        Session s = null;
        try {
            s = sf.openSession();
            Criteria criteria = buildCriteria(s, requestJson, null);

            JsonObject responseObject = new JsonObject();
            responseObject.addProperty("allProductCount", criteria.list().size());

            int firstResult = intValue(requestJson, "firstResult", 0);
            if (firstResult < 0) {
                firstResult = 0;
            }
            criteria.setFirstResult(firstResult);
            criteria.setMaxResults(MAX_RESULT);

            List<Product> productList = criteria.list();
            stripSeller(productList);

            responseObject.add("productList", gson.toJsonTree(productList));
            responseObject.addProperty("status", true);
            write(response, gson, responseObject);
        } catch (Exception e) {
            e.printStackTrace();
            writeError(response, gson, "Unable to search products");
        } finally {
            if (s != null) {
                s.close();
            }
        }
    }

    /**
     * Used by search-results.html.  Returns all matching active products (up to
     * a sane maximum) for the requested term.
     */
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Gson gson = new Gson();
        String term = request.getParameter("term");
        term = term == null ? "" : term.trim();

        if (term.isEmpty() || term.length() > MAX_TERM_LENGTH) {
            writeError(response, gson, "Please enter a valid search term");
            return;
        }

        SessionFactory sf = HibernateUtil.getSessionFactory();
        Session s = null;
        try {
            s = sf.openSession();
            Criteria criteria = s.createCriteria(Product.class);
            criteria.add(Restrictions.ilike("title", "%" + term + "%"));
            criteria.add(Restrictions.eq("status.id", ACTIVE_ID));
            criteria.addOrder(Order.desc("id"));
            criteria.setMaxResults(MAX_UNPAGED_RESULT);

            List<Product> productList = criteria.list();
            stripSeller(productList);

            JsonObject responseObject = new JsonObject();
            responseObject.add("productList", gson.toJsonTree(productList));
            responseObject.addProperty("allProductCount", productList.size());
            responseObject.addProperty("status", true);
            write(response, gson, responseObject);
        } catch (Exception e) {
            e.printStackTrace();
            writeError(response, gson, "Unable to search products");
        } finally {
            if (s != null) {
                s.close();
            }
        }
    }

    private Criteria buildCriteria(Session s, JsonObject filters, String term) {
        Criteria criteria = s.createCriteria(Product.class);

        if (term != null && !term.isEmpty()) {
            criteria.add(Restrictions.ilike("title", "%" + term + "%"));
        }

        String brandName = stringValue(filters, "brandName");
        if (brandName != null && !brandName.isEmpty()) {
            Criteria brandCriteria = s.createCriteria(Brand.class);
            brandCriteria.add(Restrictions.eq("name", brandName));
            Brand brand = (Brand) brandCriteria.uniqueResult();
            if (brand == null) {
                return criteria.add(Restrictions.sqlRestriction("1 = 0"));
            }
            Criteria modelCriteria = s.createCriteria(Model.class);
            modelCriteria.add(Restrictions.eq("brand", brand));
            List<Model> modelList = modelCriteria.list();
            if (modelList.isEmpty()) {
                return criteria.add(Restrictions.sqlRestriction("1 = 0"));
            }
            criteria.add(Restrictions.in("model", modelList));
        }

        String conditionName = stringValue(filters, "conditionName");
        if (conditionName != null && !conditionName.isEmpty()) {
            Criteria qualityCriteria = s.createCriteria(Quality.class);
            qualityCriteria.add(Restrictions.eq("value", conditionName));
            Quality quality = (Quality) qualityCriteria.uniqueResult();
            if (quality == null) {
                return criteria.add(Restrictions.sqlRestriction("1 = 0"));
            }
            criteria.add(Restrictions.eq("quality", quality));
        }

        String colorName = stringValue(filters, "colorName");
        if (colorName != null && !colorName.isEmpty()) {
            Criteria colorCriteria = s.createCriteria(Color.class);
            colorCriteria.add(Restrictions.eq("value", colorName));
            Color color = (Color) colorCriteria.uniqueResult();
            if (color == null) {
                return criteria.add(Restrictions.sqlRestriction("1 = 0"));
            }
            criteria.add(Restrictions.eq("color", color));
        }

        String storageValue = stringValue(filters, "storageValue");
        if (storageValue != null && !storageValue.isEmpty()) {
            Criteria storageCriteria = s.createCriteria(Storage.class);
            storageCriteria.add(Restrictions.eq("value", storageValue));
            Storage storage = (Storage) storageCriteria.uniqueResult();
            if (storage == null) {
                return criteria.add(Restrictions.sqlRestriction("1 = 0"));
            }
            criteria.add(Restrictions.eq("storage", storage));
        }

        Double priceStart = doubleValue(filters, "priceStart");
        Double priceEnd = doubleValue(filters, "priceEnd");
        if (priceStart != null && priceEnd != null && priceStart >= 0 && priceEnd >= priceStart) {
            criteria.add(Restrictions.ge("price", priceStart));
            criteria.add(Restrictions.le("price", priceEnd));
        }

        String sortValue = stringValue(filters, "sortValue");
        if ("Sort by Latest".equals(sortValue)) {
            criteria.addOrder(Order.desc("id"));
        } else if ("Sort by Oldest".equals(sortValue)) {
            criteria.addOrder(Order.asc("id"));
        } else if ("Sort by Name".equals(sortValue)) {
            criteria.addOrder(Order.asc("title"));
        } else if ("Sort by Price".equals(sortValue)) {
            criteria.addOrder(Order.asc("price"));
        }

        // Only active products are ever visible to shoppers.
        criteria.add(Restrictions.eq("status.id", ACTIVE_ID));
        return criteria;
    }

    private static void stripSeller(List<Product> products) {
        for (Product product : products) {
            // Avoid leaking the seller's password hash through the entity graph.
            product.setUser(null);
        }
    }

    private static String stringValue(JsonObject object, String key) {
        if (object == null || !object.has(key) || object.get(key).isJsonNull()) {
            return null;
        }
        try {
            JsonElement element = object.get(key);
            String value = element.getAsString();
            return value == null ? null : value.trim();
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static int intValue(JsonObject object, String key, int defaultValue) {
        if (object == null || !object.has(key) || object.get(key).isJsonNull()) {
            return defaultValue;
        }
        try {
            return object.get(key).getAsInt();
        } catch (RuntimeException e) {
            return defaultValue;
        }
    }

    private static Double doubleValue(JsonObject object, String key) {
        if (object == null || !object.has(key) || object.get(key).isJsonNull()) {
            return null;
        }
        try {
            return object.get(key).getAsDouble();
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static void write(HttpServletResponse response, Gson gson, JsonObject object) throws IOException {
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(gson.toJson(object));
    }

    private static void writeError(HttpServletResponse response, Gson gson, String message) throws IOException {
        JsonObject object = new JsonObject();
        object.addProperty("status", false);
        object.addProperty("message", message);
        write(response, gson, object);
    }
}
