package controller;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import hibernate.HibernateUtil;
import hibernate.User;
import java.io.IOException;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import model.PasswordUtil;
import model.SessionUtil;
import model.Util;
import org.hibernate.Criteria;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.hibernate.criterion.Order;
import org.hibernate.criterion.Restrictions;

@WebServlet(name = "SignIn", urlPatterns = {"/SignIn"})
public class SignIn extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        Gson gson = new Gson();
        JsonObject responseObject = new JsonObject();
        responseObject.addProperty("status", false);

        JsonObject credentials;
        try {
            credentials = gson.fromJson(request.getReader(), JsonObject.class);
        } catch (RuntimeException e) {
            credentials = null;
        }

        String email = stringValue(credentials, "email").trim().toLowerCase();
        String password = stringValue(credentials, "password");

        if (email.isEmpty()) {
            responseObject.addProperty("message", "Email can not be empty!");
        } else if (!Util.isEmailValid(email)) {
            responseObject.addProperty("message", "Please enter a valid email!");
        } else if (password.isEmpty() || password.length() > 200) {
            responseObject.addProperty("message", "Invalid credentials!");
        } else {
            SessionFactory sessionFactory = HibernateUtil.getSessionFactory();
            Session s = sessionFactory.openSession();
            Transaction tr = null;

            try {
                Criteria criteria = s.createCriteria(User.class);
                criteria.add(Restrictions.eq("email", email));
                criteria.addOrder(Order.asc("id"));
                List<User> users = criteria.list();
                User user = users.isEmpty() ? null : users.get(0);

                if (user == null || !PasswordUtil.verify(password, user.getPassword())) {
                    // Deliberately identical for unknown email and wrong password.
                    responseObject.addProperty("message", "Invalid credentials!");
                } else {
                    // Transparently upgrade legacy plaintext passwords.
                    if (PasswordUtil.needsUpgrade(user.getPassword())) {
                        tr = s.beginTransaction();
                        user.setPassword(PasswordUtil.hash(password));
                        s.update(user);
                        tr.commit();
                    }

                    SessionUtil.rotate(request);
                    HttpSession ses = request.getSession(true);

                    if (!"Verified".equals(user.getVerification())) {
                        ses.setAttribute("email", email);
                        responseObject.addProperty("status", true);
                        responseObject.addProperty("message", "1");
                    } else {
                        ses.setAttribute("user", user);
                        CheckSessionCart.mergeSessionCart(request, user);
                        responseObject.addProperty("status", true);
                        responseObject.addProperty("message", "2");
                    }
                }
            } catch (Exception e) {
                if (tr != null) {
                    tr.rollback();
                }
                responseObject.addProperty("message", "Sign in failed. Please try again.");
                e.printStackTrace();
            } finally {
                HibernateUtil.endTransaction(tr);
                s.close();
            }
        }

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(gson.toJson(responseObject));
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        JsonObject responseObject = new JsonObject();
        HttpSession session = request.getSession(false);
        boolean signedIn = session != null && session.getAttribute("user") != null;
        responseObject.addProperty("status", signedIn);
        responseObject.addProperty("message", signedIn ? "2" : "0");

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(new Gson().toJson(responseObject));
    }

    private static String stringValue(JsonObject object, String key) {
        if (object == null || !object.has(key) || object.get(key).isJsonNull()) {
            return "";
        }
        try {
            return object.get(key).getAsString();
        } catch (RuntimeException e) {
            return "";
        }
    }
}
