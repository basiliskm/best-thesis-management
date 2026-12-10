package gr.aueb.cf.galaxis.model;

public enum Role {
    CANDIDATE,
    RECRUITER,
    ADMIN;

    public boolean isUserType() {
        return this != ADMIN;
    }
}
