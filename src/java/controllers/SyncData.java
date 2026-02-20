package controllers;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import entity.Notes;
import entity.User;
import java.io.IOException;
import java.util.Date;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import models.HibernateUtil;
import org.hibernate.Criteria;
import org.hibernate.Session;
import org.hibernate.Transaction;
import org.hibernate.criterion.Restrictions;

@WebServlet(name = "SyncData", urlPatterns = {"/SyncData"})
public class SyncData extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Gson gson = new Gson();
        JsonObject responseJson = new JsonObject();
        responseJson.addProperty("success", false);
        Session session = null;
        Transaction tx = null;

        try {
            JsonObject requestJson = gson.fromJson(req.getReader(), JsonObject.class);

          
            JsonObject userJson = requestJson.getAsJsonObject("user");
            if (userJson == null) {
                throw new Exception("User data is missing from the sync request.");
            }
            String email = userJson.get("email").getAsString();
            String password = userJson.get("password").getAsString();  

            session = HibernateUtil.getSessionFactory().openSession();
            tx = session.beginTransaction();
 
            Criteria userCriteria = session.createCriteria(User.class);
            userCriteria.add(Restrictions.eq("email", email));
            userCriteria.add(Restrictions.eq("password", password));
            User user = (User) userCriteria.uniqueResult();

            if (user == null) {
                throw new Exception("Invalid credentials. Sync authentication failed.");
            }
 
            Criteria dbNotesCriteria = session.createCriteria(Notes.class);
            dbNotesCriteria.add(Restrictions.eq("user", user));
            List<Notes> dbNotes = dbNotesCriteria.list();
            
            
            JsonArray localNotesJson = requestJson.getAsJsonArray("notes");
            for (JsonElement noteElement : localNotesJson) {
                JsonObject localNote = noteElement.getAsJsonObject();
                
                String title = localNote.get("title").getAsString();
                boolean isDeleted = localNote.has("is_deleted") && localNote.get("is_deleted").getAsBoolean();
                
               
                Notes matchingDbNote = findNoteByTitle(dbNotes, title);

                if (isDeleted) {
                    if (matchingDbNote != null) {
                        session.delete(matchingDbNote);  
                    }
                    continue;  
                }
                
                Date timestamp = gson.fromJson(localNote.get("timestamp"), Date.class);
                String content = localNote.get("content").getAsString();

                if (matchingDbNote != null) {
                   
                    if (timestamp.after(matchingDbNote.getTime())) {
                        matchingDbNote.setNoteContent(content);
                        matchingDbNote.setTime(timestamp);
                        session.update(matchingDbNote);
                    }
                } else {
                     
                    Notes newNote = new Notes();
                    newNote.setUser(user);
                    newNote.setTitle(title);
                    newNote.setNoteContent(content);
                    newNote.setTime(timestamp);
                    session.save(newNote);
                }
            }
            
            tx.commit();  

            
            session.clear();
            Criteria finalCriteria = session.createCriteria(Notes.class);
            finalCriteria.add(Restrictions.eq("user", user));
            List<Notes> finalNotesList = finalCriteria.list();

           
            responseJson.addProperty("success", true);
            responseJson.add("syncedNotes", convertNotesToJson(finalNotesList));

        } catch (Exception e) {
            if (tx != null) tx.rollback();
            e.printStackTrace();
            responseJson.addProperty("message", "Sync failed: " + e.getMessage());
        } finally {
            if (session != null) session.close();
        }

        resp.setContentType("application/json");
        resp.getWriter().write(gson.toJson(responseJson));
    }
    
     
    private Notes findNoteByTitle(List<Notes> notesList, String title) {
        for (Notes note : notesList) {
            if (note.getTitle().equals(title)) {
                return note;
            }
        }
        return null;
    }
    
    
    private JsonArray convertNotesToJson(List<Notes> notes) {
        JsonArray jsonArray = new JsonArray();
        for (Notes note : notes) {
            JsonObject noteJson = new JsonObject();
            noteJson.addProperty("id", String.valueOf(note.getNote_id()));
            noteJson.addProperty("title", note.getTitle());
            noteJson.addProperty("content", note.getNoteContent());
            noteJson.addProperty("timestamp", note.getTime().toInstant().toString());
           
            jsonArray.add(noteJson);
        }
        return jsonArray;
    }
}