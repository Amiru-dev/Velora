package controller;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import model.AdminAuth;
import model.SessionUtil;
import model.Util;

@WebServlet(name = "AdminSignIn", urlPatterns = {"/AdminSignIn"})
public class AdminSignIn extends HttpServlet {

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

        String email = stringValue(credentials, "email").trim();
        String password = stringValue(credentials, "password");

        if (email.isEmpty() || !Util.isEmailValid(email)) {
            responseObject.addProperty("message", "Please enter a valid email!");
        } else if (password.isEmpty() || password.length() > 200) {
            responseObject.addProperty("message", "Invalid credentials!");
        } else if (!AdminAuth.isValid(email, password)) {
            responseObject.addProperty("message", "Invalid credentials!");
        } else {
            SessionUtil.rotate(request);
            request.getSession(true).setAttribute("isAdmin", true);
            responseObject.addProperty("status", true);
            responseObject.addProperty("message", "Admin signed in");
        }

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(gson.toJson(responseObject));
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        boolean isAdmin = request.getSession(false) != null
                && Boolean.TRUE.equals(request.getSession(false).getAttribute("isAdmin"));
        response.setStatus(isAdmin ? HttpServletResponse.SC_OK : HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json");
        response.getWriter().write("{\"status\":" + isAdmin + "}");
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
