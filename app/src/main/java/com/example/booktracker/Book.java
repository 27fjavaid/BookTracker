package com.example.booktracker;

public class Book {
    private String title;
    private String author;
    private String statusOrProgress;
    private String rating;
    private int coverColor;
    private int currentPage;
    private int totalPages;
    private float ratingValue;
    private String notes;
    private String coverUrl;

    public Book(String title, String author, String statusOrProgress, String rating, int coverColor) {
        this(title, author, statusOrProgress, rating, coverColor, 0, 0, 5.0f, "", "");
    }

    public Book(String title, String author, String statusOrProgress, String rating, int coverColor, int currentPage, int totalPages, float ratingValue, String notes) {
        this(title, author, statusOrProgress, rating, coverColor, currentPage, totalPages, ratingValue, notes, "");
    }

    public Book(String title, String author, String statusOrProgress, String rating, int coverColor, int currentPage, int totalPages, float ratingValue, String notes, String coverUrl) {
        this.title = title;
        this.author = author;
        this.statusOrProgress = statusOrProgress;
        this.rating = rating;
        this.coverColor = coverColor;
        this.currentPage = currentPage;
        this.totalPages = totalPages;
        this.ratingValue = ratingValue;
        this.notes = notes;
        this.coverUrl = coverUrl != null ? coverUrl : "";
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getAuthor() {
        return author;
    }

    public void setAuthor(String author) {
        this.author = author;
    }

    public String getStatusOrProgress() {
        return statusOrProgress;
    }

    public void setStatusOrProgress(String statusOrProgress) {
        this.statusOrProgress = statusOrProgress;
    }

    public String getRating() {
        return rating;
    }

    public void setRating(String rating) {
        this.rating = rating;
    }

    public int getCoverColor() {
        return coverColor;
    }

    public void setCoverColor(int coverColor) {
        this.coverColor = coverColor;
    }

    public int getCurrentPage() {
        return currentPage;
    }

    public void setCurrentPage(int currentPage) {
        this.currentPage = currentPage;
    }

    public int getTotalPages() {
        return totalPages;
    }

    public void setTotalPages(int totalPages) {
        this.totalPages = totalPages;
    }

    public float getRatingValue() {
        return ratingValue;
    }

    public void setRatingValue(float ratingValue) {
        this.ratingValue = ratingValue;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public String getCoverUrl() {
        return coverUrl;
    }

    public void setCoverUrl(String coverUrl) {
        this.coverUrl = coverUrl != null ? coverUrl : "";
    }
}
