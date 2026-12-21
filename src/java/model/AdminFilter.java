package model;

import java.io.IOException;
import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.annotation.WebFilter;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

/**
 *
 * @author amiru
 */
@WebFilter(urlPatterns = {"/admin.html"})
public class AdminFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;
        HttpSession session = req.getSession(false);

        boolean isAdmin = (session != null) && Boolean.TRUE.equals(session.getAttribute("isAdmin"));

        if (isAdmin) {
            res.setHeader("Cache-Control", "no-cache, no-store, must-revalidate"); 
            res.setHeader("Pragma", "no-cache"); 
            res.setDateHeader("Expires", 0); 

            chain.doFilter(request, response);
        } else {
            res.sendRedirect("admin-sign-in.html");
        }
    }

    @Override
    public void init(FilterConfig filterConfig) throws ServletException {
        // Nothing to initialise.
    }

    @Override
    public void destroy() {
        // Nothing to clean up.
    }
}
