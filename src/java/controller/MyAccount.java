package controller;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import hibernate.Address;
import hibernate.City;
import hibernate.HibernateUtil;
import hibernate.User;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import model.PasswordUtil;
import model.Util;
import org.hibernate.Criteria;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.hibernate.criterion.Order;
import org.hibernate.criterion.Restrictions;

@WebServlet(name = "MyAccount", urlPatterns = {"/MyAccount"})
public class MyAccount extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        Gson gson = new Gson();
        HttpSession ses = request.getSession(false);

        if (ses == null || ses.getAttribute("user") == null) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json");
            response.getWriter().write("{\"status\":false,\"message\":\"Session expired\"}");
            return;
        }

        User user = (User) ses.getAttribute("user");
        JsonObject responseObject = new JsonObject();
        responseObject.addProperty("status", true);
        responseObject.addProperty("firstName", user.getFirst_name());
        responseObject.addProperty("lastName", user.getLast_name());
        responseObject.addProperty("email", user.getEmail());
        responseObject.addProperty("since", new SimpleDateFormat("MMM yyyy").format(user.getCreated_at()));

        Session s = null;
        try {
            SessionFactory sf = HibernateUtil.getSessionFactory();
            s = sf.openSession();
            Criteria c = s.createCriteria(Address.class);
            c.add(Restrictions.eq("user.id", user.getId()));
            c.addOrder(Order.desc("id"));
            List<Address> addresses = c.list();

            JsonArray addressArray = new JsonArray();
            for (Address address : addresses) {
                JsonObject addressJson = new JsonObject();
                addressJson.addProperty("id", address.getId());
                addressJson.addProperty("lineOne", address.getLineOne());
                addressJson.addProperty("lineTwo", address.getLineTwo());
                addressJson.addProperty("postalCode", address.getPostalCode());
                addressJson.addProperty("mobile", address.getMobile());

                if (address.getCity() != null) {
                    JsonObject cityJson = new JsonObject();
                    cityJson.addProperty("id", address.getCity().getId());
                    cityJson.addProperty("name", address.getCity().getName());
                    addressJson.add("city", cityJson);
                }
                addressArray.add(addressJson);
            }
            responseObject.add("addressList", addressArray);
        } finally {
            if (s != null) {
                s.close();
            }
        }

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(gson.toJson(responseObject));
    }

    @Override
    protected void doPut(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        Gson gson = new Gson();
        JsonObject responseObject = new JsonObject();
        responseObject.addProperty("status", false);

        HttpSession ses = request.getSession(false);
        if (ses == null || ses.getAttribute("user") == null) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json");
            response.getWriter().write("{\"status\":false,\"message\":\"Session expired\"}");
            return;
        }

        JsonObject userData;
        try {
            userData = gson.fromJson(request.getReader(), JsonObject.class);
        } catch (RuntimeException e) {
            userData = null;
        }

        String firstName = stringValue(userData, "firstName").trim();
        String lastName = stringValue(userData, "lastName").trim();
        String mobile = Util.normalizeMobile(stringValue(userData, "mobile"));
        String lineOne = stringValue(userData, "lineOne").trim();
        String lineTwo = stringValue(userData, "lineTwo").trim();
        String postalCode = stringValue(userData, "postalCode").trim();
        int cityId = intValue(userData, "cityId");
        String currentPassword = stringValue(userData, "currentPassword");
        String newPassword = stringValue(userData, "newPassword");
        String confirmPassword = stringValue(userData, "confirmPassword");
        boolean changingPassword = !newPassword.isEmpty() || !confirmPassword.isEmpty();

        User sessionUser = (User) ses.getAttribute("user");
        Session s = null;
        Transaction tx = null;

        try {
            SessionFactory sf = HibernateUtil.getSessionFactory();
            s = sf.openSession();
            tx = s.beginTransaction();

            User dbUser = (User) s.get(User.class, sessionUser.getId());
            if (dbUser == null) {
                responseObject.addProperty("message", "Your account no longer exists");
            } else if (firstName.isEmpty() || firstName.length() > 45) {
                responseObject.addProperty("message", "First name is required (maximum 45 characters)");
            } else if (lastName.isEmpty() || lastName.length() > 45) {
                responseObject.addProperty("message", "Last name is required (maximum 45 characters)");
            } else if (mobile == null) {
                responseObject.addProperty("message", "Enter a valid mobile number (07XXXXXXXX or +947XXXXXXXX)");
            } else if (lineOne.isEmpty()) {
                responseObject.addProperty("message", "Enter address line one");
            } else if (lineTwo.isEmpty()) {
                responseObject.addProperty("message", "Enter address line two");
            } else if (!Util.isCodeValid(postalCode)) {
                responseObject.addProperty("message", "Enter a valid 5-digit postal code");
            } else if (cityId <= 0) {
                responseObject.addProperty("message", "Select a city");
            } else if (changingPassword && currentPassword.isEmpty()) {
                responseObject.addProperty("message", "Enter your current password to change it");
            } else if (changingPassword && !Util.isPasswordValid(newPassword)) {
                responseObject.addProperty("message", "The password must contain at least one uppercase letter, "
                        + "one lowercase letter, one number and one special character, and be at least 8 characters long.");
            } else if (changingPassword && !newPassword.equals(confirmPassword)) {
                responseObject.addProperty("message", "Confirmed password does not match the new password");
            } else if (changingPassword && !PasswordUtil.verify(currentPassword, dbUser.getPassword())) {
                responseObject.addProperty("message", "Current password is incorrect");
            } else if (changingPassword && PasswordUtil.verify(newPassword, dbUser.getPassword())) {
                responseObject.addProperty("message", "The new password cannot be the same as the current password!");
            } else {
                City city = (City) s.get(City.class, cityId);
                if (city == null) {
                    responseObject.addProperty("message", "Select a valid city");
                } else {
                    dbUser.setFirst_name(firstName);
                    dbUser.setLast_name(lastName);
                    if (changingPassword) {
                        dbUser.setPassword(PasswordUtil.hash(newPassword));
                    }

                    Criteria addressCriteria = s.createCriteria(Address.class);
                    addressCriteria.add(Restrictions.eq("user.id", dbUser.getId()));
                    addressCriteria.addOrder(Order.desc("id"));
                    List<Address> addresses = addressCriteria.list();

                    Address address;
                    if (addresses.isEmpty()) {
                        address = new Address();
                        address.setUser(dbUser);
                        s.save(address);
                    } else {
                        address = addresses.get(0);
                    }
                    address.setFirstName(firstName);
                    address.setLastName(lastName);
                    address.setMobile(mobile);
                    address.setLineOne(lineOne);
                    address.setLineTwo(lineTwo);
                    address.setPostalCode(postalCode);
                    address.setCity(city);
                    s.update(dbUser);

                    tx.commit();
                    ses.setAttribute("user", dbUser);
                    responseObject.addProperty("status", true);
                    responseObject.addProperty("message", "Profile updated successfully!");
                }
            }

            if (!responseObject.get("status").getAsBoolean() && tx.isActive()) {
                tx.rollback();
            }
        } catch (Exception e) {
            if (tx != null && tx.isActive()) {
                tx.rollback();
            }
            responseObject.addProperty("message", "Error updating profile");
            e.printStackTrace();
        } finally {
            HibernateUtil.endTransaction(tx);
            if (s != null) {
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

    private static int intValue(JsonObject object, String key) {
        if (object == null || !object.has(key) || object.get(key).isJsonNull()) {
            return 0;
        }
        try {
            return object.get(key).getAsInt();
        } catch (RuntimeException e) {
            try {
                return Integer.parseInt(object.get(key).getAsString());
            } catch (RuntimeException ignored) {
                return 0;
            }
        }
    }
}
