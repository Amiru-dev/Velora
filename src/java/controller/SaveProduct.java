package controller;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import hibernate.Brand;
import hibernate.Color;
import hibernate.HibernateUtil;
import hibernate.Model;
import hibernate.Product;
import hibernate.Quality;
import hibernate.Status;
import hibernate.Storage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Date;
import javax.servlet.ServletException;
import javax.servlet.annotation.MultipartConfig;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import javax.servlet.http.Part;
import model.Util;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;

@MultipartConfig(
        maxFileSize = 5L * 1024L * 1024L,
        maxRequestSize = 20L * 1024L * 1024L
)
@WebServlet(name = "SaveProduct", urlPatterns = {"/SaveProduct"})
public class SaveProduct extends HttpServlet {

    private static final int ACTIVE_STATUS_ID = 2;
    private static final int MAX_TITLE_LENGTH = 250;
    private static final int MAX_DESCRIPTION_LENGTH = 5000;

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        JsonObject responseObject = new JsonObject();
        responseObject.addProperty("status", false);

        // Adding products is an admin-only action.
        HttpSession session = request.getSession(false);
        if (session == null || !Boolean.TRUE.equals(session.getAttribute("isAdmin"))) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            responseObject.addProperty("message", "Admin authentication required");
            write(response, responseObject);
            return;
        }

        String brandId = request.getParameter("brandId");
        String modelId = request.getParameter("modelId");
        String title = request.getParameter("title");
        String description = request.getParameter("description");
        String storageId = request.getParameter("storageId");
        String colorId = request.getParameter("colorId");
        String conditionId = request.getParameter("conditionId");
        String price = request.getParameter("price");
        String qty = request.getParameter("qty");

        title = title == null ? "" : title.trim();
        description = description == null ? "" : description.trim();

        Part part1;
        Part part2;
        Part part3;
        try {
            part1 = request.getPart("image1");
            part2 = request.getPart("image2");
            part3 = request.getPart("image3");
        } catch (IllegalStateException | ServletException e) {
            responseObject.addProperty("message", "Each image must be smaller than 5 MB");
            write(response, responseObject);
            return;
        }

        if (!Util.isInteger(brandId) || Integer.parseInt(brandId) == 0) {
            responseObject.addProperty("message", "Please select a brand!");
        } else if (!Util.isInteger(modelId) || Integer.parseInt(modelId) == 0) {
            responseObject.addProperty("message", "Please select a model!");
        } else if (title.isEmpty() || title.length() > MAX_TITLE_LENGTH) {
            responseObject.addProperty("message", "Product title is required (maximum 250 characters)");
        } else if (description.isEmpty() || description.length() > MAX_DESCRIPTION_LENGTH) {
            responseObject.addProperty("message", "Product description is required (maximum 5000 characters)");
        } else if (!Util.isInteger(storageId) || Integer.parseInt(storageId) == 0) {
            responseObject.addProperty("message", "Please select a valid storage");
        } else if (!Util.isInteger(colorId) || Integer.parseInt(colorId) == 0) {
            responseObject.addProperty("message", "Please select a valid color");
        } else if (!Util.isInteger(conditionId) || Integer.parseInt(conditionId) == 0) {
            responseObject.addProperty("message", "Please select a valid condition");
        } else if (!Util.isDouble(price) || Double.parseDouble(price) <= 0) {
            responseObject.addProperty("message", "Enter a valid price greater than 0");
        } else if (!Util.isInteger(qty) || Integer.parseInt(qty) <= 0) {
            responseObject.addProperty("message", "Enter a valid quantity greater than 0");
        } else if (!isValidImage(part1)) {
            responseObject.addProperty("message", "Product image one is required and must be an image");
        } else if (!isValidImage(part2)) {
            responseObject.addProperty("message", "Product image two is required and must be an image");
        } else if (!isValidImage(part3)) {
            responseObject.addProperty("message", "Product image three is required and must be an image");
        } else {
            saveProduct(request, responseObject, brandId, modelId, title, description,
                    storageId, colorId, conditionId, price, qty, part1, part2, part3);
        }

        write(response, responseObject);
    }

    private void saveProduct(HttpServletRequest request, JsonObject responseObject,
            String brandId, String modelId, String title, String description,
            String storageId, String colorId, String conditionId, String price, String qty,
            Part part1, Part part2, Part part3) {

        SessionFactory sf = HibernateUtil.getSessionFactory();
        Session s = null;
        Transaction tx = null;
        Path productFolder = null;

        try {
            s = sf.openSession();
            tx = s.beginTransaction();

            Brand brand = (Brand) s.get(Brand.class, Integer.valueOf(brandId));
            Model model = (Model) s.get(Model.class, Integer.valueOf(modelId));
            Storage storage = (Storage) s.get(Storage.class, Integer.valueOf(storageId));
            Color color = (Color) s.get(Color.class, Integer.valueOf(colorId));
            Quality quality = (Quality) s.get(Quality.class, Integer.valueOf(conditionId));
            Status activeStatus = (Status) s.get(Status.class, ACTIVE_STATUS_ID);

            if (brand == null) {
                responseObject.addProperty("message", "Please select a valid Brand Name!");
            } else if (model == null || model.getBrand() == null || model.getBrand().getId() != brand.getId()) {
                responseObject.addProperty("message", "Please select a suitable Model!");
            } else if (storage == null) {
                responseObject.addProperty("message", "Please select a valid Storage!");
            } else if (color == null) {
                responseObject.addProperty("message", "Please select a valid Color!");
            } else if (quality == null) {
                responseObject.addProperty("message", "Please select a valid Quality!");
            } else if (activeStatus == null) {
                responseObject.addProperty("message", "Active product status is not configured");
            } else {
                Product product = new Product();
                product.setModel(model);
                product.setTitle(title);
                product.setDescription(description);
                product.setStorage(storage);
                product.setColor(color);
                product.setQuality(quality);
                product.setPrice(Double.parseDouble(price));
                product.setQty(Integer.parseInt(qty));
                // Products added from the admin panel are immediately live.
                product.setStatus(activeStatus);
                product.setUser(null);
                product.setCreated_at(new Date());

                int id = (int) s.save(product);

                productFolder = resolveProductFolder(request, id);
                Files.createDirectories(productFolder);

                copy(part1, productFolder.resolve("image1.png"));
                copy(part2, productFolder.resolve("image2.png"));
                copy(part3, productFolder.resolve("image3.png"));

                // The row is committed only after the images were stored, so a
                // failed upload never leaves a half-created product behind.
                tx.commit();
                responseObject.addProperty("status", true);
                responseObject.addProperty("message", "Product added successfully");
            }
        } catch (Exception e) {
            if (tx != null && tx.isActive()) {
                tx.rollback();
            }
            deleteQuietly(productFolder);
            responseObject.addProperty("message", "Unable to save the product. Please try again.");
            e.printStackTrace();
        } finally {
            HibernateUtil.endTransaction(tx);
            if (s != null) {
                s.close();
            }
        }
    }

    private static boolean isValidImage(Part part) {
        if (part == null || part.getSize() <= 0) {
            return false;
        }
        String submittedName = part.getSubmittedFileName();
        if (submittedName == null || submittedName.trim().isEmpty()) {
            return false;
        }
        String contentType = part.getContentType();
        return contentType != null && contentType.toLowerCase().startsWith("image/");
    }

    private static Path resolveProductFolder(HttpServletRequest request, int productId) {
        String realPath = request.getServletContext().getRealPath("/product-images");
        if (realPath == null) {
            realPath = request.getServletContext().getRealPath("");
        }
        if (realPath == null) {
            realPath = System.getProperty("java.io.tmpdir") + File.separator
                    + "velora" + File.separator + "product-images";
        }
        return Paths.get(realPath, String.valueOf(productId));
    }

    private static void copy(Part part, Path target) throws IOException {
        try (InputStream input = part.getInputStream()) {
            Files.copy(input, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static void deleteQuietly(Path folder) {
        if (folder == null) {
            return;
        }
        try {
            File file = folder.toFile();
            File[] children = file.listFiles();
            if (children != null) {
                for (File child : children) {
                    Files.deleteIfExists(child.toPath());
                }
            }
            Files.deleteIfExists(folder);
        } catch (IOException ignored) {
            // Best effort cleanup.
        }
    }

    private static void write(HttpServletResponse response, JsonObject object) throws IOException {
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(new Gson().toJson(object));
    }
}
