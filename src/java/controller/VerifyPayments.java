package controller;

import hibernate.Cart;
import hibernate.DeliveryTypes;
import hibernate.HibernateUtil;
import hibernate.OrderItems;
import hibernate.OrderStatus;
import hibernate.Orders;
import hibernate.Product;
import java.io.IOException;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import model.AppConfig;
import model.PayHere;
import org.hibernate.Criteria;
import org.hibernate.Query;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.hibernate.criterion.Restrictions;

/**
 * PayHere server-to-server notification endpoint.
 *
 * The order is created in CheckOut and only becomes paid after this callback
 * has been verified.  Stock is reduced and the cart is cleared here, never
 * before the payment succeeded.
 */
@WebServlet(name = "VerifyPayments", urlPatterns = {"/VerifyPayments"})
public class VerifyPayments extends HttpServlet {

    private static final int PAYHERE_SUCCESS = 2;

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        String merchantId = request.getParameter("merchant_id");
        String orderIdParam = request.getParameter("order_id");
        String amountParam = request.getParameter("payhere_amount");
        String currency = request.getParameter("payhere_currency");
        String statusCodeParam = request.getParameter("status_code");
        String md5sig = request.getParameter("md5sig");
        if (statusCodeParam != null) {
            statusCodeParam = statusCodeParam.trim();
        }

        if (isBlank(merchantId) || isBlank(orderIdParam) || isBlank(amountParam)
                || isBlank(currency) || isBlank(statusCodeParam) || isBlank(md5sig)) {
            badRequest(response, "Missing payment notification parameters");
            return;
        }

        if (!merchantId.equals(AppConfig.payhereMerchantId())) {
            badRequest(response, "Unknown merchant");
            return;
        }

        String secretHash = PayHere.generateMD5(AppConfig.payhereSecret());
        // PayHere signs: merchant_id + order_id + payhere_amount + payhere_currency
        // + status_code + strtoupper(md5(merchant_secret)). Omitting status_code
        // causes every real notification to fail verification.
        String expectedHash = PayHere.generateMD5(
                merchantId + orderIdParam + amountParam + currency + statusCodeParam + secretHash);
        if (!PayHere.matches(expectedHash, md5sig)) {
            badRequest(response, "Invalid payment signature");
            return;
        }

        int statusCode;
        try {
            statusCode = Integer.parseInt(statusCodeParam.trim());
        } catch (NumberFormatException e) {
            badRequest(response, "Invalid status code");
            return;
        }

        if (statusCode != PAYHERE_SUCCESS) {
            // Payment failed/cancelled: acknowledge so PayHere stops retrying.
            response.setStatus(HttpServletResponse.SC_OK);
            response.getWriter().write("OK");
            return;
        }

        String numericOrderId = orderIdParam.replaceAll("\\D", "");
        int orderId;
        try {
            orderId = Integer.parseInt(numericOrderId);
        } catch (NumberFormatException e) {
            badRequest(response, "Invalid order id");
            return;
        }

        double paidAmount;
        try {
            paidAmount = Double.parseDouble(amountParam.replace(",", "").trim());
        } catch (NumberFormatException e) {
            badRequest(response, "Invalid amount");
            return;
        }

        SessionFactory sf = HibernateUtil.getSessionFactory();
        Session session = null;
        Transaction tx = null;

        try {
            session = sf.openSession();
            tx = session.beginTransaction();

            Orders order = (Orders) session.get(Orders.class, orderId);
            if (order == null) {
                tx.rollback();
                badRequest(response, "Order not found");
                return;
            }

            Criteria itemCriteria = session.createCriteria(OrderItems.class);
            itemCriteria.add(Restrictions.eq("orders.id", orderId));
            List<OrderItems> items = itemCriteria.list();

            if (items.isEmpty()) {
                tx.rollback();
                badRequest(response, "Order has no items");
                return;
            }

            boolean alreadyHandled = true;
            double subTotal = 0.0;
            DeliveryTypes delivery = null;

            for (OrderItems item : items) {
                String status = item.getOrderStatus() != null ? item.getOrderStatus().getValue() : "";
                if (!"Paid".equalsIgnoreCase(status) && !"Delivered".equalsIgnoreCase(status)) {
                    alreadyHandled = false;
                }
                Product product = item.getProduct();
                if (product != null) {
                    subTotal += effectiveUnitPrice(item) * item.getQty();
                }
                if (delivery == null) {
                    delivery = item.getDeliveryTypes();
                }
            }

            if (alreadyHandled) {
                tx.commit();
                response.setStatus(HttpServletResponse.SC_OK);
                response.getWriter().write("OK");
                return;
            }

            double expectedAmount = subTotal + (delivery != null ? delivery.getPrice() : 0.0);
            if (Math.abs(expectedAmount - paidAmount) > 0.01) {
                tx.rollback();
                badRequest(response, "Payment amount does not match the order total");
                return;
            }

            OrderStatus paidStatus = findOrCreateStatus(session, "Paid");

            for (OrderItems item : items) {
                String status = item.getOrderStatus() != null ? item.getOrderStatus().getValue() : "";
                if ("Paid".equalsIgnoreCase(status) || "Delivered".equalsIgnoreCase(status)) {
                    continue;
                }

                item.setOrderStatus(paidStatus);
                session.update(item);

                Product product = item.getProduct();
                if (product != null) {
                    int remaining = Math.max(0, product.getQty() - item.getQty());
                    product.setQty(remaining);
                    session.update(product);

                    Query deleteCart = session.createQuery(
                            "delete from Cart where user = :user and product = :product");
                    deleteCart.setParameter("user", order.getUser());
                    deleteCart.setParameter("product", product);
                    deleteCart.executeUpdate();
                }
            }

            tx.commit();
            response.setStatus(HttpServletResponse.SC_OK);
            response.getWriter().write("OK");
        } catch (Exception e) {
            if (tx != null && tx.isActive()) {
                tx.rollback();
            }
            e.printStackTrace();
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            response.getWriter().write("Payment processing failed");
        } finally {
            HibernateUtil.endTransaction(tx);
            if (session != null) {
                session.close();
            }
        }
    }

    private static double effectiveUnitPrice(OrderItems item) {
        if (item.getUnitPrice() > 0) {
            return item.getUnitPrice();
        }
        return item.getProduct() != null ? item.getProduct().getPrice() : 0.0;
    }
    private static OrderStatus findOrCreateStatus(Session session, String value) {        Criteria criteria = session.createCriteria(OrderStatus.class);
        criteria.add(Restrictions.eq("value", value));
        OrderStatus status = (OrderStatus) criteria.uniqueResult();
        if (status == null) {
            status = new OrderStatus();
            status.setValue(value);
            session.save(status);
        }
        return status;
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private static void badRequest(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        response.setContentType("text/plain");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(message);
    }
}
