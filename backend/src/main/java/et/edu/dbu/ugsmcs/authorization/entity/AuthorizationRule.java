package et.edu.dbu.ugsmcs.authorization.entity;

import et.edu.dbu.ugsmcs.material.entity.MaterialCategory;
import et.edu.dbu.ugsmcs.shared.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

/** FR-3.9.2: the only place where "authorization required" is stored (one rule per category). */
@Entity
@Table(name = "authorization_rule")
public class AuthorizationRule extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "rule_id")
    private Long id;

    @OneToOne
    @JoinColumn(name = "category_id", nullable = false, unique = true)
    private MaterialCategory category;

    @Column(name = "authorization_required", nullable = false)
    private boolean authorizationRequired;

    @Column(name = "updated_by", length = 50)
    private String updatedBy;

    protected AuthorizationRule() {
        // required by JPA
    }

    public AuthorizationRule(MaterialCategory category, boolean authorizationRequired, String updatedBy) {
        this.category = category;
        this.authorizationRequired = authorizationRequired;
        this.updatedBy = updatedBy;
    }

    public Long getId() { return id; }
    public MaterialCategory getCategory() { return category; }
    public boolean isAuthorizationRequired() { return authorizationRequired; }
    public String getUpdatedBy() { return updatedBy; }

    public void setAuthorizationRequired(boolean authorizationRequired) { this.authorizationRequired = authorizationRequired; }
    public void setUpdatedBy(String updatedBy) { this.updatedBy = updatedBy; }
}