package controller;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import hibernate.Address;
import hibernate.Cart;
import hibernate.City;
import hibernate.DeliveryTypes;
import hibernate.HibernateUtil;
import hibernate.OrderItems;
import hibernate.OrderStatus;
import hibernate.Orders;
import hibernate.Product;
import hibernate.User;
import java.io.IOException;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import model.AppConfig;
import model.PayHere;
import model.Util;
import org.hibernate.Criteria;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.hibernate.criterion.Order;
import org.hibernate.criterion.Restrictions;

@WebServlet(name = "CheckOut", urlPatterns = {"/CheckOut"})
public class CheckOut extends HttpServlet {

    private static final int ORDER_PENDING = 1;
    private static final int WITHIN_COLOMBO = 1;
    private static final int OUT_OF_COLOMBO = 2;
    private static final int RATING_DEFAULT = 0;

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        Gson gson = new Gson();
        JsonObject responseObject = new JsonObject();
        responseObject.addProperty("status", false);

        User user = (User) request.getSession().getAttribute("user");
        if (user == null) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json");
            response.getWriter().write("{\"status\":false,\"message\":\"Session expired! Please log in again\"}");
            return;
        }

        JsonObject payload;
        try {
            payload = gson.fromJson(request.getReader(), JsonObject.class);
        } catch (RuntimeException e) {
            payload = null;
        }

        if (payload == null) {
            responseObject.addProperty("message", "Invalid checkout request");
        } else {
            boolean currentAddress = booleanValue(payload, "isCurrentAddress");
            String firstName = stringValue(payload, "firstName").trim();
            String lastName = stringValue(payload, "lastName").trim();
            String citySelect = stringValue(payload, "citySelect").trim();
            String lineOne = stringValue(payload, "lineOne").trim();
            String lineTwo = stringValue(payload, "lineTwo").trim();
            String postalCode = stringValue(payload, "postalCode").trim();
            String mobile = Util.normalizeMobile(stringValue(payload, "mobile"));

            SessionFactory sf = HibernateUtil.getSessionFactory();
            Session s = null;
            Transaction tr = null;

            try {
                s = sf.openSession();
                tr = s.beginTransaction();

                Address address = null;
                User dbUser = (User) s.get(User.class, user.getId());
                if (dbUser == null) {
                    responseObject.addProperty("message", "Your account no longer exists");
                    tr.rollback();
                    write(response, gson, responseObject);
                    return;
                }
                if (currentAddress) {
                    Criteria addressCriteria = s.createCriteria(Address.class);
                    addressCriteria.add(Restrictions.eq("user.id", dbUser.getId()));
                    addressCriteria.addOrder(Order.desc("id"));
                    List<Address> addresses = addressCriteria.list();
                    if (addresses.isEmpty()) {
                        responseObject.addProperty("message",
                                "Your current address was not found. Please enter a new shipping address.");
                        tr.rollback();
                        write(response, gson, responseObject);
                        return;
                    }
                    address = addresses.get(0);
                } else if (firstName.isEmpty() || firstName.length() > 45) {
                    responseObject.addProperty("message", "First name is required.");
                } else if (lastName.isEmpty() || lastName.length() > 45) {
                    responseObject.addProperty("message", "Last name is required.");
                } else if (!Util.isInteger(citySelect) || Integer.parseInt(citySelect) <= 0) {
                    responseObject.addProperty("message", "Please select a valid city.");
                } else if (lineOne.isEmpty()) {
                    responseObject.addProperty("message", "Address line one is required");
                } else if (lineTwo.isEmpty()) {
                    responseObject.addProperty("message", "Address line two is required");
                } else if (!Util.isCodeValid(postalCode)) {
                    responseObject.addProperty("message", "A valid 5-digit postal code is required");
                } else if (mobile == null) {
                    responseObject.addProperty("message", "A valid mobile number is required");
                } else {
                    City city = (City) s.get(City.class, Integer.valueOf(citySelect));
                    if (city == null) {
                        responseObject.addProperty("message", "Invalid city");
                    } else {
                        address = new Address();
                        address.setFirstName(firstName);
                        address.setLastName(lastName);
                        address.setLineOne(lineOne);
                        address.setLineTwo(lineTwo);
                        address.setCity(city);
                        address.setPostalCode(postalCode);
                        address.setMobile(mobile);
                        address.setUser(dbUser);
                        s.save(address);
                    }
                }

                if (address == null) {
                    tr.rollback();
                } else {
                    processCheckout(s, tr, dbUser, address, responseObject);
                }
            } catch (Exception e) {
                if (tr != null && tr.isActive()) {
                    tr.rollback();
                }
                responseObject.addProperty("status", false);
                responseObject.addProperty("message", "Checkout failed. Please try again.");
                e.printStackTrace();
            } finally {
                HibernateUtil.endTransaction(tr);
                if (s != null) {
                    s.close();
                }
            }
        }

        write(response, gson, responseObject);
    }

    private void processCheckout(Session s, Transaction tr, User user, Address address, JsonObject responseObject) {
        Criteria cartCriteria = s.createCriteria(Cart.class);
        cartCriteria.add(Restrictions.eq("user.id", user.getId()));
        List<Cart> cartList = cartCriteria.list();

        if (cartList.isEmpty()) {
            responseObject.addProperty("message", "Your cart is empty.");
            tr.rollback();
            return;
        }

        double subTotal = 0.0;
        StringBuilder items = new StringBuilder();

        for (Cart cart : cartList) {
            Product product = cart.getProduct();
            if (product == null || product.getStatus() == null
                    || !"Active".equalsIgnoreCase(product.getStatus().getValue())) {
                responseObject.addProperty("message", "One of the products in your cart is no longer available.");
                tr.rollback();
                return;
            }
            if (cart.getQty() <= 0 || cart.getQty() > product.getQty()) {
                responseObject.addProperty("message",
                        "Insufficient stock for " + product.getTitle() + ". Please update your cart.");
                tr.rollback();
                return;
            }
            subTotal += cart.getQty() * product.getPrice();
            items.append(product.getTitle()).append(" x ").append(cart.getQty()).append(", ");
        }

        DeliveryTypes delivery = (DeliveryTypes) s.get(DeliveryTypes.class,
                address.getCity() != null && "Colombo".equalsIgnoreCase(address.getCity().getName())
                        ? WITHIN_COLOMBO : OUT_OF_COLOMBO);
        if (delivery == null) {
            responseObject.addProperty("message", "Delivery options are not configured.");
            tr.rollback();
            return;
        }

        double amount = subTotal + delivery.getPrice();

        try {
            Orders order = new Orders();
            order.setAddress(address);
            order.setCreatedAt(new Date());
            order.setUser(user);
            int orderId = (int) s.save(order);

            OrderStatus pendingStatus = (OrderStatus) s.get(OrderStatus.class, ORDER_PENDING);
            if (pendingStatus == null) {
                responseObject.addProperty("message", "Order status is not configured.");
                tr.rollback();
                return;
            }

            for (Cart cart : cartList) {
                OrderItems orderItem = new OrderItems();
                orderItem.setOrderStatus(pendingStatus);
                orderItem.setOrders(order);
                orderItem.setProduct(cart.getProduct());
                orderItem.setQty(cart.getQty());
                orderItem.setUnitPrice(cart.getProduct().getPrice());
                orderItem.setDeliveryTypes(delivery);
                orderItem.setRating(RATING_DEFAULT);
                s.save(orderItem);
            }

            tr.commit();

            String merchantId = AppConfig.payhereMerchantId();
            String merchantSecret = AppConfig.payhereSecret();
            String orderIdText = "#000" + orderId;
            String currency = "LKR";
            String formattedAmount = new DecimalFormat("0.00",
                    DecimalFormatSymbols.getInstance(Locale.US)).format(amount);

            String secretHash = PayHere.generateMD5(merchantSecret);
            String hash = PayHere.generateMD5(merchantId + orderIdText + formattedAmount + currency + secretHash);

            JsonObject payHereJson = new JsonObject();
            payHereJson.addProperty("sandbox", AppConfig.payhereSandbox());
            payHereJson.addProperty("merchant_id", merchantId);
            payHereJson.addProperty("return_url", AppConfig.baseUrl() + "/invoice.html?order_id=" + orderId);
            payHereJson.addProperty("cancel_url", AppConfig.baseUrl() + "/checkout.html");
            payHereJson.addProperty("notify_url", AppConfig.baseUrl() + "/VerifyPayments");
            payHereJson.addProperty("order_id", orderIdText);
            payHereJson.addProperty("items", items.toString().replaceAll(", $", ""));
            payHereJson.addProperty("amount", formattedAmount);
            payHereJson.addProperty("currency", currency);
            payHereJson.addProperty("hash", hash);
            payHereJson.addProperty("first_name", user.getFirst_name());
            payHereJson.addProperty("last_name", user.getLast_name());
            payHereJson.addProperty("email", user.getEmail());
            payHereJson.addProperty("phone", address.getMobile());
            payHereJson.addProperty("address", address.getLineOne() + ", " + address.getLineTwo());
            payHereJson.addProperty("city", address.getCity() != null ? address.getCity().getName() : "");
            payHereJson.addProperty("country", "Sri Lanka");

            responseObject.addProperty("status", true);
            responseObject.addProperty("message", "Checkout completed. Continue to payment.");
            responseObject.addProperty("orderId", orderId);
            responseObject.add("payhereJson", payHereJson);
        } catch (Exception e) {
            if (tr.isActive()) {
                tr.rollback();
            }
            responseObject.addProperty("status", false);
            responseObject.addProperty("message", "Order could not be created. Please try again.");
            e.printStackTrace();
        }
    }

    private static void write(HttpServletResponse response, Gson gson, JsonObject object) throws IOException {
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(gson.toJson(object));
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

    private static boolean booleanValue(JsonObject object, String key) {
        if (object == null || !object.has(key) || object.get(key).isJsonNull()) {
            return false;
        }
        try {
            return object.get(key).getAsBoolean();
        } catch (RuntimeException e) {
            return false;
        }
    }
}
