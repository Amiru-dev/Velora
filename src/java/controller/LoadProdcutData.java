/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/JSP_Servlet/Servlet.java to edit this template
 */
package controller;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import hibernate.Brand;
import hibernate.Color;
import hibernate.HibernateUtil;
import hibernate.Model;
import hibernate.Quality;
import hibernate.Storage;
import java.io.IOException;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import org.hibernate.Criteria;
import org.hibernate.Session;
import org.hibernate.SessionFactory;

/**
 *
 * @author Dilhara
 */
@WebServlet(name = "LoadProdcutData", urlPatterns = {"/LoadProdcutData"})
public class LoadProdcutData extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {

        JsonObject responseObject = new JsonObject();
        responseObject.addProperty("status", false);

        SessionFactory sf = HibernateUtil.getSessionFactory();
        Session s = null;

        try {
            s = sf.openSession();
            Gson gson = new Gson();

            responseObject.add("brandList", gson.toJsonTree(s.createCriteria(Brand.class).list()));
            responseObject.add("modelList", gson.toJsonTree(s.createCriteria(Model.class).list()));
            responseObject.add("colorList", gson.toJsonTree(s.createCriteria(Color.class).list()));
            responseObject.add("storageList", gson.toJsonTree(s.createCriteria(Storage.class).list()));
            responseObject.add("qualityList", gson.toJsonTree(s.createCriteria(Quality.class).list()));
            responseObject.addProperty("status", true);
        } catch (Exception e) {
            responseObject.addProperty("message", "Unable to load product options");
            e.printStackTrace();
        } finally {
            if (s != null) {
                s.close();
            }
        }

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(new Gson().toJson(responseObject));
    }
}
