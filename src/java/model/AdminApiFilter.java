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
 * Protects every admin-only JSON/PDF endpoint.  The previous implementation
 * only guarded admin.html, leaving the APIs open to anonymous callers.
 */
@WebFilter(urlPatterns = {
    "/GetDashboard",
    "/GetUsers",
    "/GetOrders",
    "/GetOrderReports",
    "/GetPendingProducts",
    "/GetProducts",
    "/ApproveProduct",
    "/RejectProduct",
    "/SaveProduct",
    "/LoadProdcutData",
    "/MarkAsDelivered",
    "/GenerateUserReport",
    "/GenerateProductReport",
    "/GenerateOrderReport"
})
public class AdminApiFilter implements Filter {

    @Override
    public void init(FilterConfig filterConfig) throws ServletException {
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;
        HttpSession session = req.getSession(false);
        boolean isAdmin = session != null && Boolean.TRUE.equals(session.getAttribute("isAdmin"));

        if (isAdmin) {
            res.setHeader("Cache-Control", "no-store");
            chain.doFilter(request, response);
        } else {
            res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            res.setContentType("application/json");
            res.setCharacterEncoding("UTF-8");
            res.getWriter().write("{\"status\":false,\"message\":\"Admin authentication required\"}");
        }
    }

    @Override
    public void destroy() {
    }
}
