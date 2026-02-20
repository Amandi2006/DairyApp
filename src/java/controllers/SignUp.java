package controllers;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import entity.User;
import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.annotation.MultipartConfig;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import models.HibernateUtil;
import models.Validations;
import org.hibernate.Criteria;
import org.hibernate.Session;
import org.hibernate.criterion.Restrictions;

 
@MultipartConfig
@WebServlet(name = "SignUp", urlPatterns = {"/SignUp"})
public class SignUp extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse resp) throws ServletException, IOException {

        Gson gson = new Gson();

        JsonObject responseJson = new JsonObject();
        responseJson.addProperty("success", false);

        JsonObject fromJson = gson.fromJson(request.getReader(), JsonObject.class);
        // Get form parameters in json text
        String email = fromJson.get("email").getAsString();
        String userName = fromJson.get("username").getAsString();
        String password = fromJson.get("code").getAsString();

        System.out.println(userName);
        if (email.isEmpty()) {
            // Check if mobile is empty
            responseJson.addProperty("message", "Please Fill Your Mobile Number");
        } else if (!Validations.isEmailValid(email)) {
            // Check if mobile number is valid
            responseJson.addProperty("message", "Your Email is Invalid. Please try again with valid Email.");
        } else if (userName.isEmpty()) {
            // Check if first name is empty
            responseJson.addProperty("message", "Please Fill Your Full Name");
        } else if (password.isEmpty()) {
            // Check if password is empty
            responseJson.addProperty("message", "Please Fill Your Password");
        } else if (!Validations.isPasswordValid(password)) {
            // Check if password is valid
            responseJson.addProperty("message", "Password must be at least 8 characters long, contain at least one lowercase letter, one uppercase letter, one number, one special character (@#$%^&=), and no spaces.");
        } else {

            Session session = HibernateUtil.getSessionFactory().openSession();

            Criteria criteria1 = session.createCriteria(User.class);
            criteria1.add(Restrictions.eq("email", email));

            if (!criteria1.list().isEmpty()) {
                responseJson.addProperty("message", "This Email is Already Used");
            } else {

                User user = new User();
                user.setEmail(email);
                user.setUserName(userName);
                user.setPassword(password);

                try {
                    session.save(user);
                    session.beginTransaction().commit();
                    
                    System.out.println(gson.toJson(user));
                } catch (Exception e) {
                    e.printStackTrace();
                }

                responseJson.addProperty("success", true);
                responseJson.addProperty("message", "Registration Complete");

                session.close();
            }

        }

        resp.setContentType("application/json");
        System.out.println(gson.toJson(responseJson));
        resp.getWriter().write(gson.toJson(responseJson));
    }
}
