package com.example.projectsync;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentId;
import com.google.firebase.firestore.DocumentSnapshot;

/** One project, stored as a document in the Firestore collection "projects". */
public class Project {

    public static final String COLLECTION = "projects";

    @DocumentId
    private String id;          // filled in by Firestore from the document id, not saved as a field
    private String title;
    private String desc;
    private String field;       // category, e.g. "Health"
    private String authorId;
    private String authorName;
    private long createdAt;     // milliseconds
    private boolean adopted;
    private String adoptedById;   // uid of the company that adopted it (null if not adopted)
    private String adoptedByName; // that company's name, shown on the details screen

    public Project() {
        // Firestore needs an empty constructor
    }

    public Project(String title, String desc, String field, String authorId,
                   String authorName, long createdAt, boolean adopted) {
        this.title = title;
        this.desc = desc;
        this.field = field;
        this.authorId = authorId;
        this.authorName = authorName;
        this.createdAt = createdAt;
        this.adopted = adopted;
    }

    static Project fromDocument(DocumentSnapshot document) {
        // Earlier Flutter documents used a Firestore Timestamp. Java submissions use milliseconds.
        Object storedDate = document.get("createdAt");
        long createdAt = 0;
        if (storedDate instanceof Timestamp) {
            createdAt = ((Timestamp) storedDate).toDate().getTime();
        } else if (storedDate instanceof Number) {
            createdAt = ((Number) storedDate).longValue();
        }

        Project project = new Project(document.getString("title"), document.getString("desc"),
                document.getString("field"), document.getString("authorId"),
                document.getString("authorName"), createdAt,
                Boolean.TRUE.equals(document.getBoolean("adopted")));
        project.setId(document.getId());
        project.setAdoptedById(document.getString("adoptedById"));
        project.setAdoptedByName(document.getString("adoptedByName"));
        return project;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getTitle() { return title; }
    public String getDesc() { return desc; }
    public String getField() { return field; }
    public String getAuthorId() { return authorId; }
    public String getAuthorName() { return authorName; }
    public long getCreatedAt() { return createdAt; }
    public boolean isAdopted() { return adopted; }
    public String getAdoptedById() { return adoptedById; }
    public String getAdoptedByName() { return adoptedByName; }

    public void setTitle(String title) { this.title = title; }
    public void setDesc(String desc) { this.desc = desc; }
    public void setField(String field) { this.field = field; }
    public void setAuthorId(String authorId) { this.authorId = authorId; }
    public void setAuthorName(String authorName) { this.authorName = authorName; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
    public void setAdopted(boolean adopted) { this.adopted = adopted; }
    public void setAdoptedById(String adoptedById) { this.adoptedById = adoptedById; }
    public void setAdoptedByName(String adoptedByName) { this.adoptedByName = adoptedByName; }
}
