package controllers;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import entity.User;
import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import models.HibernateUtil;
import models.Validations;

import org.hibernate.Criteria;
import org.hibernate.Session;
import org.hibernate.criterion.Restrictions;



@WebServlet(name = "SignIn", urlPatterns = {"/SignIn"})
public class SignIn extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse resp) throws ServletException, IOException {

        Gson gson = new Gson();

        JsonObject responseJson = new JsonObject();
        responseJson.addProperty("success", false);

        JsonObject fromJson = gson.fromJson(request.getReader(), JsonObject.class);

        // Get form parameters
        String email = fromJson.get("email").getAsString();
        String password = fromJson.get("code").getAsString();

        if (email.isEmpty()) {
            // Check if mobile is empty
            responseJson.addProperty("message", "Please Fill Your Email");
        } else if (!Validations.isEmailValid(email)) {
            // Check if mobile number is valid
            responseJson.addProperty("message", "Your Email is Invalid. Please try again with valid Email.");
        } else if (password.isEmpty()) {
            // Check if password is empty
            responseJson.addProperty("message", "Please Fill Your Password");
        } else {

            Session session = HibernateUtil.getSessionFactory().openSession();

            Criteria criteria1 = session.createCriteria(User.class);
            criteria1.add(Restrictions.eq("email", email));
            criteria1.add(Restrictions.eq("password", password));

            if (!criteria1.list().isEmpty()) {
                //user found
                User user = (User) criteria1.uniqueResult();
                
                responseJson.add("user", gson.toJsonTree(user));
                responseJson.addProperty("success", true);
                responseJson.addProperty("message", "SignIn Success");
                
            } else {

                responseJson.addProperty("message", "Invalid Credentials");

            }
            session.close();
        }

        resp.setContentType("application/json");
        resp.getWriter().write(gson.toJson(responseJson));
    }
}
