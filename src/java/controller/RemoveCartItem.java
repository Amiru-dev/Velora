package controller;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import hibernate.Cart;
import hibernate.HibernateUtil;
import hibernate.Product;
import hibernate.User;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import org.hibernate.Criteria;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.hibernate.criterion.Restrictions;

@WebServlet(name = "RemoveCartItem", urlPatterns = {"/RemoveCartItem"})
public class RemoveCartItem extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        
        String prId = request.getParameter("prId");
        Gson gson = new Gson();
        JsonObject responseObject = new JsonObject();
        responseObject.addProperty("status", false);

        if (prId == null || !prId.matches("\\d+")) {
            responseObject.addProperty("message", "Invalid product ID");
        } else {
            int productId = Integer.parseInt(prId);
            HttpSession httpSession = request.getSession();
            User user = (User) httpSession.getAttribute("user");

            if (user != null) { 
                // Remove from database cart
                SessionFactory sf = HibernateUtil.getSessionFactory();
                Session s = sf.openSession();
                Transaction tr = s.beginTransaction();

                try {
                    // Find the cart item for this user and product
                    Criteria c = s.createCriteria(Cart.class);
                    c.add(Restrictions.eq("user.id", user.getId()));
                    c.add(Restrictions.eq("product.id", productId));
                    Cart cartItem = (Cart) c.uniqueResult();

                    if (cartItem != null) {
                        // Delete the cart item
                        s.delete(cartItem);
                        tr.commit();
                        
                        responseObject.addProperty("status", true);
                        responseObject.addProperty("message", "Item removed from cart");
                        responseObject.addProperty("removedProductId", productId);
                    } else {
                        responseObject.addProperty("message", "Item not found in your cart");
                    }
                } catch (Exception e) {
                    if (tr != null) {
                        tr.rollback();
                    }
                    responseObject.addProperty("message", "Error removing item from cart");
                    e.printStackTrace();
                } finally {
                    HibernateUtil.endTransaction(tr);
                    s.close();
                }
            } else { 
                // Remove from session cart (guest user)
                ArrayList<Cart> sessionCart = (ArrayList<Cart>) httpSession.getAttribute("sessionCart");
                if (sessionCart != null && !sessionCart.isEmpty()) {
                    // Find the item to remove
                    Cart itemToRemove = null;
                    for (Cart cart : sessionCart) {
                        if (cart.getProduct().getId() == productId) {
                            itemToRemove = cart;
                            break;
                        }
                    }
                    
                    if (itemToRemove != null) {
                        sessionCart.remove(itemToRemove);
                        httpSession.setAttribute("sessionCart", sessionCart);
                        
                        responseObject.addProperty("status", true);
                        responseObject.addProperty("message", "Item removed from cart");
                        responseObject.addProperty("removedProductId", productId);
                    } else {
                        responseObject.addProperty("message", "Item not found in your cart");
                    }
                } else {
                    responseObject.addProperty("message", "Your cart is empty");
                }
            }
        }

        response.setContentType("application/json");
        response.getWriter().write(gson.toJson(responseObject));
    }
}