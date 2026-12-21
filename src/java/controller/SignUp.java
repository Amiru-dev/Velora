package controller;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import hibernate.HibernateUtil;
import hibernate.User;
import java.io.IOException;
import java.util.Date;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import model.Mail;
import model.PasswordUtil;
import model.Util;
import org.hibernate.Criteria;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.hibernate.criterion.Restrictions;

@WebServlet(name = "SignUp", urlPatterns = {"/SignUp"})
public class SignUp extends HttpServlet {

    private static final long VERIFICATION_VALIDITY_MS = 15L * 60L * 1000L;

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        Gson gson = new Gson();
        JsonObject responseObject = new JsonObject();
        responseObject.addProperty("status", false);

        JsonObject user;
        try {
            user = gson.fromJson(request.getReader(), JsonObject.class);
        } catch (RuntimeException e) {
            user = null;
        }

        String firstName = stringValue(user, "firstName");
        String lastName = stringValue(user, "lastName");
        String email = stringValue(user, "email").trim().toLowerCase();
        String password = stringValue(user, "password");

        if (user == null) {
            responseObject.addProperty("message", "Invalid request");
        } else if (firstName.isEmpty() || firstName.length() > 45) {
            responseObject.addProperty("message", "First name is required (maximum 45 characters)");
        } else if (lastName.isEmpty() || lastName.length() > 45) {
            responseObject.addProperty("message", "Last name is required (maximum 45 characters)");
        } else if (!Util.isEmailValid(email)) {
            responseObject.addProperty("message", "Please enter a valid email!");
        } else if (!Util.isPasswordValid(password)) {
            responseObject.addProperty("message", "The password must contain at least one uppercase letter, "
                    + "one lowercase letter, one number and one special character, and be at least 8 characters long.");
        } else {
            SessionFactory sessionFactory = HibernateUtil.getSessionFactory();
            Session s = sessionFactory.openSession();
            Transaction tr = null;
            try {
                tr = s.beginTransaction();

                Criteria criteria = s.createCriteria(User.class);
                criteria.add(Restrictions.eq("email", email));
                List<User> existing = criteria.list();
                if (!existing.isEmpty()) {
                    responseObject.addProperty("message", "User with this Email already exists!!");
                } else {
                    String verificationCode = Util.generateCode();
                    long expiresAt = System.currentTimeMillis() + VERIFICATION_VALIDITY_MS;

                    User newUser = new User();
                    newUser.setFirst_name(firstName);
                    newUser.setLast_name(lastName);
                    newUser.setEmail(email);
                    newUser.setPassword(PasswordUtil.hash(password));
                    newUser.setVerification(verificationCode + "|" + expiresAt);
                    newUser.setCreated_at(new Date());
                    s.save(newUser);
                    tr.commit();

                    final String mailBody = buildVerificationEmail(verificationCode);
                    final String recipient = email;
                    final String codeForLog = verificationCode;
                    new Thread(() -> {
                        boolean sent = Mail.sendMail(recipient, "Velora - Verification", mailBody);
                        if (!sent) {
                            // Development fallback: the app remains usable without SMTP.
                            System.out.println("Velora verification code for " + recipient + ": " + codeForLog);
                        }
                    }, "velora-mailer").start();

                    HttpSession ses = request.getSession(true);
                    ses.setAttribute("email", email);
                    responseObject.addProperty("status", true);
                    responseObject.addProperty("message", "Registration successful. Please check your email for the verification code.");
                }
            } catch (Exception e) {
                if (tr != null) {
                    tr.rollback();
                }
                responseObject.addProperty("message", "Registration failed. Please try again.");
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

    private static String buildVerificationEmail(String verificationCode) {
        return "<!DOCTYPE html>\n"
                + "<html lang=\"en\"><head><meta charset=\"UTF-8\"><title>Verification Code</title></head>\n"
                + "<body style=\"font-family:Arial,sans-serif;background:#f4f4f4;padding:20px;margin:0;\">\n"
                + "<table width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" style=\"max-width:600px;margin:auto;background:#fff;border-radius:8px;overflow:hidden;box-shadow:0 4px 12px rgba(0,0,0,.1);\">\n"
                + "<tr><td style=\"background:#007bff;padding:20px;text-align:center;color:#fff;\"><h1 style=\"margin:0;font-size:24px;\">Verify Your Email</h1></td></tr>\n"
                + "<tr><td style=\"padding:30px;text-align:center;\">\n"
                + "<p style=\"font-size:16px;color:#333;\">Hello,</p>\n"
                + "<p style=\"font-size:16px;color:#333;\">Use the following verification code to complete your sign-up:</p>\n"
                + "<p style=\"font-size:32px;font-weight:bold;color:#007bff;margin:30px 0;\"><strong>"
                + verificationCode + "</strong></p>\n"
                + "<p style=\"font-size:14px;color:#666;\">This code expires in 15 minutes.</p>\n"
                + "</td></tr>\n"
                + "<tr><td style=\"background:#f8f8f8;padding:20px;text-align:center;font-size:12px;color:#999;\">&copy; 2025 Velora</td></tr>\n"
                + "</table></body></html>";
    }
}
