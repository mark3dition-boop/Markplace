package com.binus.marketplace.data

sealed class AppResult<out T> {
    data class Success<T>(val data: T, val message: String? = null) : AppResult<T>()
    data class Error(val message: String) : AppResult<Nothing>()
}

data class UserProfile(
    val userId: Int,
    val username: String,
    val firstName: String,
    val lastName: String,
    val bod: String,
    val gender: String,
    val phoneNumber: String,
    val address: String,
    val profileImage: String?,
    val lastActive: String,
)

data class ProductSummary(
    val productId: Int,
    val itemName: String,
    val price: Long,
    val isSold: Boolean,
    val createdAt: String,
    val sellerId: Int,
    val sellerUsername: String,
    val thumbnail: String?,
)

data class SellerInfo(
    val userId: Int,
    val username: String,
    val firstName: String,
    val lastName: String,
    val phoneNumber: String,
    val address: String,
    val profileImage: String?,
    val lastActive: String,
)

data class ProductImageItem(
    val imageId: Int,
    val imageData: String,
    val sortOrder: Int,
)

data class CommentItem(
    val commentId: Int,
    val content: String,
    val createdAt: String,
    val userId: Int,
    val username: String,
    val profileImage: String?,
    val fullName: String? = null,
)

data class ProductDetail(
    val productId: Int,
    val itemName: String,
    val price: Long,
    val description: String,
    val isSold: Boolean,
    val createdAt: String,
    val seller: SellerInfo,
    val images: List<ProductImageItem>,
    val comments: List<CommentItem>,
)

data class NotificationItem(
    val notificationId: Int,
    val productId: Int,
    val productName: String,
    val productThumbnail: String?,
    val actorUsername: String,
    val actorProfileImage: String?,
    val message: String,
    val isRead: Boolean,
    val createdAt: String,
)

data class NotificationsResult(
    val unreadCount: Int,
    val items: List<NotificationItem>,
)
