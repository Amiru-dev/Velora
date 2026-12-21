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
import model.SessionUtil;
import org.hibernate.Criteria;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.hibernate.criterion.Restrictions;

@WebServlet(name = "VerifyAccount", urlPatterns = {"/VerifyAccount"})
public class VerifyAccount extends HttpServlet {

    private static final int MAX_ATTEMPTS = 5;
    private static final String ATTEMPTS_KEY = "verificationAttempts";

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        Gson gson = new Gson();
        JsonObject responseObject = new JsonObject();
        responseObject.addProperty("status", false);

        HttpSession ses = request.getSession(false);
        if (ses == null || ses.getAttribute("email") == null) {
            responseObject.addProperty("message", "1");
        } else {
            String email = String.valueOf(ses.getAttribute("email"));

            JsonObject payload;
            try {
                payload = gson.fromJson(request.getReader(), JsonObject.class);
            } catch (RuntimeException e) {
                payload = null;
            }
            String code = payload != null && payload.has("verificationCode") && !payload.get("verificationCode").isJsonNull()
                    ? payload.get("verificationCode").getAsString().trim() : "";

            int attempts = ses.getAttribute(ATTEMPTS_KEY) == null ? 0 : (Integer) ses.getAttribute(ATTEMPTS_KEY);
            if (attempts >= MAX_ATTEMPTS) {
                responseObject.addProperty("message", "Too many invalid attempts. Please sign up again.");
            } else if (!code.matches("^\\d{4,6}$")) {
                recordFailure(ses, attempts);
                responseObject.addProperty("message", "Invalid verification code!");
            } else {
                SessionFactory sf = HibernateUtil.getSessionFactory();
                Session s = sf.openSession();
                Transaction tr = null;
                try {
                    Criteria criteria = s.createCriteria(User.class);
                    criteria.add(Restrictions.eq("email", email));
                    List<User> users = criteria.list();

                    if (users.isEmpty()) {
                        responseObject.addProperty("message", "1");
                    } else {
                        User user = users.get(0);
                        String stored = user.getVerification();
                        boolean verified = false;
                        boolean expired = false;

                        if ("Verified".equals(stored)) {
                            verified = true;
                        } else if (stored != null && stored.contains("|")) {
                            String[] parts = stored.split("\\|", 2);
                            if (parts.length == 2) {
                                try {
                                    long expiresAt = Long.parseLong(parts[1]);
                                    if (System.currentTimeMillis() > expiresAt) {
                                        expired = true;
                                    } else if (parts[0].equals(code)) {
                                        verified = true;
                                    }
                                } catch (NumberFormatException ignored) {
                                    verified = stored.equals(code);
                                }
                            }
                        } else {
                            // Legacy rows stored just the code.
                            verified = stored != null && stored.equals(code);
                        }

                        if (expired) {
                            responseObject.addProperty("message", "Verification code expired. Please sign up again.");
                        } else if (!verified) {
                            recordFailure(ses, attempts);
                            responseObject.addProperty("message", "Invalid verification code!");
                        } else {
                            if (!"Verified".equals(stored)) {
                                tr = s.beginTransaction();
                                user.setVerification("Verified");
                                s.update(user);
                                tr.commit();
                            }

                            ses.removeAttribute(ATTEMPTS_KEY);
                            ses.removeAttribute("email");
                            SessionUtil.rotate(request);
                            request.getSession(true).setAttribute("user", user);
                            CheckSessionCart.mergeSessionCart(request, user);

                            responseObject.addProperty("status", true);
                            responseObject.addProperty("message", "Verification successful");
                        }
                    }
                } catch (Exception e) {
                    if (tr != null) {
                        tr.rollback();
                    }
                    responseObject.addProperty("message", "Verification failed. Please try again.");
                    e.printStackTrace();
                } finally {
                    HibernateUtil.endTransaction(tr);
                    s.close();
                }
            }
        }

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(gson.toJson(responseObject));
    }

    private static void recordFailure(HttpSession session, int currentAttempts) {
        session.setAttribute(ATTEMPTS_KEY, currentAttempts + 1);
    }
}
