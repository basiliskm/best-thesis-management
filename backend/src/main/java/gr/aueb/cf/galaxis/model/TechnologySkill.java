package gr.aueb.cf.galaxis.model;

// Μια τεχνολογία με βαθμό 1–10: του υποψηφίου (υποχρεωτικός) ή ο ελάχιστος μιας αγγελίας (κενό = οποιοσδήποτε).
public record TechnologySkill(CodeListValue technology, Integer level) {
    public static final int MIN_LEVEL = 1;
    public static final int MAX_LEVEL = 10;

    public TechnologySkill {
        if (level != null && !validLevel(level)) {
            throw new IllegalArgumentException("A level is from " + MIN_LEVEL + " to " + MAX_LEVEL);
        }
    }

    public static boolean validLevel(int level) {
        return level >= MIN_LEVEL && level <= MAX_LEVEL;
    }

    public static boolean atLeast(int level, Integer minimum) {
        return minimum == null || level >= minimum;
    }
}
