package com.example.markplace;

public class Product {
    private final int productId;
    private final String itemName;
    private final long price;
    private final boolean isSold;
    private final String sellerUsername;

    public Product(int productId, String itemName, long price, boolean isSold, String sellerUsername) {
        this.productId = productId;
        this.itemName = itemName;
        this.price = price;
        this.isSold = isSold;
        this.sellerUsername = sellerUsername;
    }

    public int getProductId() { return productId; }
    public String getItemName() { return itemName; }
    public long getPrice() { return price; }
    public boolean isSold() { return isSold; }
    public String getSellerUsername() { return sellerUsername; }
}