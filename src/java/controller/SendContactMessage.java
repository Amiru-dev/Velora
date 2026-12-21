package controller;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import model.AppConfig;
import model.Mail;
import model.Util;

@WebServlet(name = "SendContactMessage", urlPatterns = {"/SendContactMessage"})
public class SendContactMessage extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        Gson gson = new Gson();
        JsonObject responseObject = new JsonObject();
        responseObject.addProperty("status", false);

        JsonObject data;
        try {
            data = gson.fromJson(request.getReader(), JsonObject.class);
        } catch (RuntimeException e) {
            data = null;
        }

        String name = truncate(cleanHeader(stringValue(data, "name")), 100);
        String email = truncate(cleanHeader(stringValue(data, "email")).toLowerCase(), 254);
        String subject = truncate(cleanHeader(stringValue(data, "subject")), 150);
        String message = truncate(stringValue(data, "message").trim(), 3000);

        if (name.length() < 2) {
            responseObject.addProperty("message", "Please enter your name.");
        } else if (!Util.isEmailValid(email)) {
            responseObject.addProperty("message", "Please enter a valid email address.");
        } else if (message.length() < 10) {
            responseObject.addProperty("message", "Please write a message of at least 10 characters.");
        } else {
            String recipient = AppConfig.get("VELORA_SUPPORT_EMAIL", "");
            if (recipient == null || recipient.trim().isEmpty()) {
                recipient = AppConfig.mailUser();
            }

            String mailSubject = "Velora contact: " + (subject.isEmpty() ? "Website enquiry" : subject);
            String html = "<p><strong>From:</strong> " + escapeHtml(name) + " &lt;" + escapeHtml(email) + "&gt;</p>"
                    + "<p><strong>Subject:</strong> " + escapeHtml(subject.isEmpty() ? "Website enquiry" : subject) + "</p>"
                    + "<p><strong>Message:</strong></p>"
                    + "<p>" + escapeHtml(message).replace("\n", "<br>") + "</p>"
                    + "<p style=\"color:#888;\">Sent from the Velora contact form. Reply to this email to respond.</p>";

            boolean sent = recipient != null && !recipient.trim().isEmpty()
                    && Mail.sendMail(recipient.trim(), mailSubject, html, email);

            if (sent) {
                responseObject.addProperty("status", true);
                responseObject.addProperty("message", "Thank you, " + name + "! Your message has been sent. We will reply within 2 hours.");
            } else {
                responseObject.addProperty("message", "We could not send your message right now. Please email us at support@velora.lk.");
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

    private static String cleanHeader(String value) {
        return value == null ? "" : value.replaceAll("[\\r\\n]+", " ").trim();
    }

    private static String truncate(String value, int maxLength) {
        if (value == null) {
            return "";
        }
        return value.length() > maxLength ? value.substring(0, maxLength) : value;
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
