package gr.aueb.cf.galaxis.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.Objects;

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
