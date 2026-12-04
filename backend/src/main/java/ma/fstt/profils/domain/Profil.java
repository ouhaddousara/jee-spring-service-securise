package ma.fstt.profils.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

/** A named set of rights, e.g. {@code ADMIN}. Users get rights through their profiles. */
@Entity
@Table(name = "profil")
public class Profil {

    /** The profile that cannot be modified or deleted, to avoid locking everybody out. */
    public static final String ADMIN = "ADMIN";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String nom;

    @Column(nullable = false, length = 255)
    private String description;

    @ManyToMany
    @JoinTable(name = "profil_droit",
            joinColumns = @JoinColumn(name = "profil_id"),
            inverseJoinColumns = @JoinColumn(name = "droit_id"))
    private Set<Droit> droits = new LinkedHashSet<>();

    protected Profil() {
        // required by JPA
    }

    public Profil(String nom, String description) {
        this.nom = nom;
        this.description = description;
    }

    public Long getId() {
        return id;
    }

    public String getNom() {
        return nom;
    }

    public String getDescription() {
        return description;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Set<Droit> getDroits() {
        return Collections.unmodifiableSet(droits);
    }

    public void remplacerDroits(Set<Droit> nouveaux) {
        droits.clear();
        droits.addAll(nouveaux);
    }

    public boolean estAdmin() {
        return ADMIN.equals(getNom());
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        return o instanceof Profil other && Objects.equals(getNom(), other.getNom());
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(getNom());
    }
}
