package it.niccolo.catalogo.framework.persistence.hibernate.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "catalog_profiles")
public class ProfileEntity {
    @Id @Column(length = 36, nullable = false)
    public String id;
    @Column(nullable = false)
    public String name;
    @Column(name = "photo_path")
    public String photoPath;
    @Column(name = "avatar_color", length = 7)
    public String avatarColor;
    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(name = "profile_preferred_media",
            joinColumns = @JoinColumn(name = "profile_id"),
            inverseJoinColumns = @JoinColumn(name = "media_id"))
    public Set<MediaEntity> preferredMedia = new HashSet<>();
    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(name = "profile_preferred_authors",
            joinColumns = @JoinColumn(name = "profile_id"),
            inverseJoinColumns = @JoinColumn(name = "author_id"))
    public Set<AuthorEntity> preferredAuthors = new HashSet<>();

    public ProfileEntity() { }
}
