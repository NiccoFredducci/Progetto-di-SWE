package it.niccolo.catalogo.framework.persistence.hibernate.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "catalog_authors")
public class AuthorEntity {
    @Id @Column(length = 36, nullable = false)
    public String id;
    @Column(nullable = false)
    public String name;
    @Column(name = "photo_path")
    public String photoPath;
    @Column(length = 4000)
    public String description;
    @Column(name = "avatar_color", length = 7)
    public String avatarColorHex;

    public AuthorEntity() { }
}
