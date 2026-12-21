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
import model.AppConfig;
import model.Mail;
import model.PasswordResetUtil;
import model.Util;
import org.hibernate.Criteria;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.hibernate.criterion.Order;
import org.hibernate.criterion.Restrictions;

@WebServlet(name = "ForgotPassword", urlPatterns = {"/ForgotPassword"})
public class ForgotPassword extends HttpServlet {

    private static final String GENERIC_MESSAGE
            = "If an account with that email exists, a password reset link has been sent. Please check your inbox.";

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

        String email = stringValue(payload, "email").trim().toLowerCase();

        if (email.isEmpty() || !Util.isEmailValid(email)) {
            responseObject.addProperty("message", "Please enter a valid email address.");
        } else {
            SessionFactory sessionFactory = HibernateUtil.getSessionFactory();
            Session s = sessionFactory.openSession();
            Transaction tr = null;
            try {
                Criteria criteria = s.createCriteria(User.class);
                criteria.add(Restrictions.eq("email", email));
                criteria.addOrder(Order.asc("id"));
                criteria.setMaxResults(1);
                List<User> users = criteria.list();

                if (!users.isEmpty()) {
                    User user = users.get(0);
                    tr = s.beginTransaction();

                    s.createQuery("delete from PasswordReset where expiresAt < :now")
                            .setTimestamp("now", new Date())
                            .executeUpdate();
                    s.createQuery("delete from PasswordReset where user.id = :userId")
                            .setInteger("userId", user.getId())
                            .executeUpdate();

                    String token = PasswordResetUtil.generateToken();
                    long now = System.currentTimeMillis();

                    PasswordReset reset = new PasswordReset();
                    reset.setUser(user);
                    reset.setTokenHash(PasswordResetUtil.hashToken(token));
                    reset.setCreatedAt(new Date(now));
                    reset.setExpiresAt(new Date(now + PasswordResetUtil.RESET_VALIDITY_MS));
                    s.save(reset);
                    tr.commit();

                    final String resetUrl = AppConfig.baseUrl() + "/reset-password.html?token=" + token;
                    final String recipient = user.getEmail();
                    final String mailBody = buildResetEmail(resetUrl);
                    new Thread(() -> {
                        boolean sent = Mail.sendMail(recipient, "Velora - Password Reset", mailBody);
                        if (!sent) {
                            // Development fallback: the flow remains testable without SMTP.
                            System.out.println("Velora password reset link for " + recipient + ": " + resetUrl);
                        }
                    }, "velora-mailer").start();
                }

                // Always return the same answer so account existence is not revealed.
                responseObject.addProperty("status", true);
                responseObject.addProperty("message", GENERIC_MESSAGE);
            } catch (Exception e) {
                if (tr != null && tr.isActive()) {
                    try {
                        tr.rollback();
                    } catch (RuntimeException ignored) {
                    }
                }
                responseObject.addProperty("status", true);
                responseObject.addProperty("message", GENERIC_MESSAGE);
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

    private static String buildResetEmail(String resetUrl) {
        String safeUrl = escapeHtml(resetUrl);
        return "<!DOCTYPE html>\n"
                + "<html lang=\"en\"><head><meta charset=\"UTF-8\"><title>Reset Password</title></head>\n"
                + "<body style=\"font-family:Arial,sans-serif;background:#f4f4f4;padding:20px;margin:0;\">\n"
                + "<table width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" style=\"max-width:600px;margin:auto;background:#fff;border-radius:8px;overflow:hidden;box-shadow:0 4px 12px rgba(0,0,0,.1);\">\n"
                + "<tr><td style=\"background:#007bff;padding:20px;text-align:center;color:#fff;\"><h1 style=\"margin:0;font-size:24px;\">Reset Your Password</h1></td></tr>\n"
                + "<tr><td style=\"padding:30px;text-align:center;\">\n"
                + "<p style=\"font-size:16px;color:#333;\">Hello,</p>\n"
                + "<p style=\"font-size:16px;color:#333;\">We received a request to reset the password for your Velora account. Click the button below to choose a new password:</p>\n"
                + "<p style=\"margin:30px 0;\"><a href=\"" + safeUrl + "\" style=\"display:inline-block;padding:14px 28px;background:#007bff;color:#fff;text-decoration:none;border-radius:6px;font-size:16px;font-weight:bold;\">Reset Password</a></p>\n"
                + "<p style=\"font-size:14px;color:#666;\">This link expires in 30 minutes. If the button does not work, copy and paste this link into your browser:</p>\n"
                + "<p style=\"font-size:13px;color:#007bff;word-break:break-all;\">" + safeUrl + "</p>\n"
                + "<p style=\"font-size:14px;color:#666;\">If you did not request a password reset, you can safely ignore this email. Your password will not be changed.</p>\n"
                + "</td></tr>\n"
                + "<tr><td style=\"background:#f8f8f8;padding:20px;text-align:center;font-size:12px;color:#999;\">&copy; 2025 Velora</td></tr>\n"
                + "</table></body></html>";
    }

    private static String escapeHtml(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
