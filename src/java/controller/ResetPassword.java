package controller;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import hibernate.HibernateUtil;
import hibernate.PasswordReset;
import hibernate.User;
import java.io.IOException;
import java.util.Date;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import model.PasswordResetUtil;
import model.PasswordUtil;
import model.Util;
import org.hibernate.Criteria;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.hibernate.criterion.Restrictions;

@WebServlet(name = "ResetPassword", urlPatterns = {"/ResetPassword"})
public class ResetPassword extends HttpServlet {

    private static final String INVALID_LINK_MESSAGE
            = "This password reset link is invalid or has expired. Please request a new one.";

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Gson gson = new Gson();
        JsonObject responseObject = new JsonObject();
        responseObject.addProperty("status", false);

        String token = request.getParameter("token");
        if (token == null || token.trim().isEmpty()) {
            responseObject.addProperty("message", INVALID_LINK_MESSAGE);
        } else {
            SessionFactory sessionFactory = HibernateUtil.getSessionFactory();
            Session s = sessionFactory.openSession();
            try {
                PasswordReset reset = findReset(s, token.trim());
                if (reset == null || isExpired(reset)) {
                    responseObject.addProperty("message", INVALID_LINK_MESSAGE);
                } else {
                    responseObject.addProperty("status", true);
                    responseObject.addProperty("message", "1");
                }
            } catch (Exception e) {
                responseObject.addProperty("message", "Unable to verify the reset link. Please try again.");
                e.printStackTrace();
            } finally {
                s.close();
            }
        }

        writeJson(response, gson, responseObject);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Gson gson = new Gson();
        JsonObject responseObject = new JsonObject();
        responseObject.addProperty("status", false);

        JsonObject payload;
        try {
            payload = gson.fromJson(request.getReader(), JsonObject.class);
        } catch (RuntimeException e) {
            payload = null;
        }

        String token = stringValue(payload, "token").trim();
        String password = stringValue(payload, "password");
        String confirmPassword = stringValue(payload, "confirmPassword");

        if (token.isEmpty()) {
            responseObject.addProperty("message", INVALID_LINK_MESSAGE);
        } else if (!Util.isPasswordValid(password)) {
            responseObject.addProperty("message", "The password must contain at least one uppercase letter, "
                    + "one lowercase letter, one number and one special character, and be at least 8 characters long.");
        } else if (!password.equals(confirmPassword)) {
            responseObject.addProperty("message", "Passwords do not match.");
        } else {
            SessionFactory sessionFactory = HibernateUtil.getSessionFactory();
            Session s = sessionFactory.openSession();
            Transaction tr = null;
            try {
                tr = s.beginTransaction();
                PasswordReset reset = findReset(s, token);
                if (reset == null) {
                    responseObject.addProperty("message", INVALID_LINK_MESSAGE);
                } else if (isExpired(reset)) {
                    s.delete(reset);
                    responseObject.addProperty("message", INVALID_LINK_MESSAGE);
                } else {
                    User user = reset.getUser();
                    if (user == null) {
                        s.delete(reset);
                        responseObject.addProperty("message", INVALID_LINK_MESSAGE);
                    } else {
                        user.setPassword(PasswordUtil.hash(password));
                        s.update(user);
                        // Single use: invalidate every outstanding reset link for this account.
                        s.createQuery("delete from PasswordReset where user.id = :userId")
                                .setInteger("userId", user.getId())
                                .executeUpdate();
                        responseObject.addProperty("status", true);
                        responseObject.addProperty("message",
                                "Password reset successful. You can now sign in with your new password.");
                    }
                }
                tr.commit();
            } catch (Exception e) {
                if (tr != null && tr.isActive()) {
                    try {
                        tr.rollback();
                    } catch (RuntimeException ignored) {
                    }
                }
                responseObject.addProperty("status", false);
                responseObject.addProperty("message", "Password reset failed. Please try again.");
                e.printStackTrace();
            } finally {
                HibernateUtil.endTransaction(tr);
                s.close();
            }
        }

        writeJson(response, gson, responseObject);
    }

    private static PasswordReset findReset(Session s, String token) {
        Criteria criteria = s.createCriteria(PasswordReset.class);
        criteria.add(Restrictions.eq("tokenHash", PasswordResetUtil.hashToken(token)));
        criteria.setMaxResults(1);
        List<PasswordReset> resets = criteria.list();
        return resets.isEmpty() ? null : resets.get(0);
    }

    private static boolean isExpired(PasswordReset reset) {
        return reset.getExpiresAt() == null || reset.getExpiresAt().before(new Date());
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

    private static void writeJson(HttpServletResponse response, Gson gson, JsonObject object) throws IOException {
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(gson.toJson(object));
    }
}
