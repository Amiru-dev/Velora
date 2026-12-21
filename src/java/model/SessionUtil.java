package model;

import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;

/**
 * Prevents session fixation by replacing the container session while keeping
 * its attributes (for example the guest cart).
 */
public final class SessionUtil {

    private SessionUtil() {
    }

    public static void rotate(HttpServletRequest request) {
        HttpSession existing = request.getSession(false);
        if (existing == null) {
            request.getSession(true);
            return;
        }

        Map<String, Object> attributes = new LinkedHashMap<>();
        Enumeration<String> names = existing.getAttributeNames();
        while (names != null && names.hasMoreElements()) {
            String name = names.nextElement();
            attributes.put(name, existing.getAttribute(name));
        }

        existing.invalidate();
        HttpSession fresh = request.getSession(true);
        for (Map.Entry<String, Object> entry : attributes.entrySet()) {
            try {
                fresh.setAttribute(entry.getKey(), entry.getValue());
            } catch (IllegalStateException ignored) {
                // Attribute value is not serializable/bindable; skip it.
            }
        }
    }

    public static Map<String, Object> snapshot(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return Collections.emptyMap();
        }
        Map<String, Object> attributes = new LinkedHashMap<>();
        Enumeration<String> names = session.getAttributeNames();
        while (names != null && names.hasMoreElements()) {
            String name = names.nextElement();
            attributes.put(name, session.getAttribute(name));
        }
        return attributes;
    }
}
