package com.example.markplace;

public class Comment {
    private int commentId;
    private int productId;
    private String authorUsername;
    private String authorFullName;
    private String content;
    private String createdAt;

    public Comment(int commentId, int productId, String authorUsername,
                   String authorFullName, String content, String createdAt) {
        this.commentId = commentId;
        this.productId = productId;
        this.authorUsername = authorUsername;
        this.authorFullName = authorFullName;
        this.content = content;
        this.createdAt = createdAt;
    }

    public int getCommentId() { return commentId; }
    public int getProductId() { return productId; }
    public String getAuthorUsername() { return authorUsername; }
    public String getAuthorFullName() { return authorFullName; }
    public String getContent() { return content; }
    public String getCreatedAt() { return createdAt; }
}