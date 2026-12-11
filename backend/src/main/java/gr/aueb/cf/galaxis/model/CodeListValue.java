package gr.aueb.cf.galaxis.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.BatchSize;

import java.util.Objects;

// Batch: οι λίστες της αγγελίας και του υποψηφίου φορτώνουν πολλές τιμές μαζί, όχι μία-μία.
@BatchSize(size = 50)
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "code_list_values")
public class CodeListValue extends AbstractEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "cl_code", nullable = false, length = 30, updatable = false)
    private String listCode;

    @Column(nullable = false, unique = true, length = 50, updatable = false)
    private String ucode;

    @Column(nullable = false, length = 200)
    private String description;

    @Column(name = "description_el", length = 200)
    private String descriptionEl;

    @Column(length = 40)
    private String icon;

    @Column(name = "map_x")
    private Integer mapX;

    @Column(name = "map_y")
    private Integer mapY;

    @Getter(AccessLevel.NONE)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_id")
    private CodeListValue parent;

    @Column(name = "display_order", nullable = false)
    private int displayOrder;

    @Column(nullable = false)
    private boolean active = true;

    public CodeListValue(String listCode, String ucode, String description, int displayOrder) {
        this.listCode = listCode;
        this.ucode = ucode;
        this.description = description.strip();
        this.displayOrder = displayOrder;
    }

    public void rename(String description) {
        this.description = description.strip();
    }

    public Long getParentId() {
        return parent == null ? null : parent.getId();
    }

    public CodeListValue getGroup() {
        return parent;
    }

    // Μόνο μια λίστα με λίστα ομάδων (CodeLists.groupListOf) έχει ομάδα, και τότε πάντα.
    public void changeGroup(CodeListValue group) {
        String groupList = CodeLists.groupListOf(listCode);
        if (groupList == null ? group != null : group == null || !group.belongsTo(groupList)) {
            throw new IllegalArgumentException("Value " + ucode + " of " + listCode + " cannot have group "
                    + (group == null ? null : group.getUcode()));
        }
        this.parent = group;
    }

    public String nameIn(String language) {
        return "el".equals(language) && descriptionEl != null ? descriptionEl : description;
    }

    public void renameInGreek(String descriptionEl) {
        this.descriptionEl = blankToNull(descriptionEl);
    }

    public void changeIcon(String icon) {
        this.icon = blankToNull(icon);
    }

    public void placeOnMap(Integer mapX, Integer mapY) {
        this.mapX = mapX;
        this.mapY = mapY;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    public void moveTo(int displayOrder) {
        this.displayOrder = displayOrder;
    }

    public void activate() {
        this.active = true;
    }

    public boolean belongsTo(String expectedListCode) {
        return listCode.equals(expectedListCode);
    }

    public void retire() {
        this.active = false;
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof CodeListValue other)) return false;
        return Objects.equals(ucode, other.getUcode());
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(ucode);
    }
}
