package com.ua.gamestore.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "games")
public class Game {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private String title;
    @Column(nullable = false)
    private String studio;
    private String genre;
    @Column(nullable = false, columnDefinition = "numeric")
    private BigDecimal price;
    private int releaseYear;
    @Column(columnDefinition = "text")
    private String description;
    private String platform;

    protected Game() {
    }

    public Game(Long id, String title, String studio, String genre,
                BigDecimal price, int releaseYear, String description) {
        this(id, title, studio, genre, price, releaseYear, description, null);
    }

    public Game(Long id, String title, String studio, String genre,
                BigDecimal price, int releaseYear, String description, String platform) {
        this.id = id;
        this.title = title;
        this.studio = studio;
        this.genre = genre;
        this.price = price;
        this.releaseYear = releaseYear;
        this.description = description;
        this.platform = platform;
    }

    public Long id() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String title() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String studio() {
        return studio;
    }

    public void setStudio(String studio) {
        this.studio = studio;
    }

    public String genre() {
        return genre;
    }

    public void setGenre(String genre) {
        this.genre = genre;
    }

    public BigDecimal price() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public int releaseYear() {
        return releaseYear;
    }

    public void setReleaseYear(int releaseYear) {
        this.releaseYear = releaseYear;
    }

    public String description() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String platform() {
        return platform;
    }

    public void setPlatform(String platform) {
        this.platform = platform;
    }
}
