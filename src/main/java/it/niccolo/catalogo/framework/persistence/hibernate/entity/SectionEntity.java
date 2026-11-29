package it.niccolo.catalogo.framework.persistence.hibernate.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "catalog_sections", uniqueConstraints =
        @UniqueConstraint(name = "uk_catalog_section_normalized_name", columnNames = "normalized_name"))
public class SectionEntity {
    @Id @Column(length = 36, nullable = false)
    public String id;
    @Column(nullable = false)
    public String name;
    @Column(name = "normalized_name", nullable = false, unique = true)
    public String normalizedName;

    public SectionEntity() { }
}
