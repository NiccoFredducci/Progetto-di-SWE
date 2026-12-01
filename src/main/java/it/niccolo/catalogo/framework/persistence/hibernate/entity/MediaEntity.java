package it.niccolo.catalogo.framework.persistence.hibernate.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "catalog_media")
public class MediaEntity {
    @Id @Column(length = 36, nullable = false)
    public String id;
    @Column(name = "file_path", nullable = false, length = 4000)
    public String filePath;
    @Column(nullable = false)
    public String title;
    @Column(length = 4000)
    public String description;
    @Column(name = "cover_path", length = 4000)
    public String coverPath;
    @Column(name = "cover_color", length = 7)
    public String coverColorHex;
    @ManyToOne(fetch = FetchType.EAGER, optional = true)
    @JoinColumn(name = "author_id", nullable = true)
    public AuthorEntity author;
    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(name = "media_sections",
            joinColumns = @JoinColumn(name = "media_id"),
            inverseJoinColumns = @JoinColumn(name = "section_id"))
    public Set<SectionEntity> sections = new HashSet<>();

    public MediaEntity() { }
}
