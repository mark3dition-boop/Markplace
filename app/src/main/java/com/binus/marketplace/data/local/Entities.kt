package com.binus.marketplace.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "Users",
    indices = [Index(value = ["username"], unique = true)],
)
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val userId: Int = 0,
    val username: String,
    val firstName: String,
    val lastName: String,
    val passwordHash: String,
    val bod: String,
    val gender: String,
    val phoneNumber: String,
    val address: String,
    val profileImage: String? = null,
    val lastActive: String,
    val createdAt: String,
)

@Entity(
    tableName = "Products",
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["userId"],
            childColumns = ["sellerId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("sellerId")],
)
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val productId: Int = 0,
    val sellerId: Int,
    val itemName: String,
    val price: Long,
    val description: String,
    val isSold: Boolean = false,
    val createdAt: String,
)

@Entity(
    tableName = "ProductImages",
    foreignKeys = [
        ForeignKey(
            entity = ProductEntity::class,
            parentColumns = ["productId"],
            childColumns = ["productId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("productId")],
)
data class ProductImageEntity(
    @PrimaryKey(autoGenerate = true) val imageId: Int = 0,
    val productId: Int,
    val imageData: String,
    val sortOrder: Int = 1,
)

@Entity(
    tableName = "Comments",
    foreignKeys = [
        ForeignKey(
            entity = ProductEntity::class,
            parentColumns = ["productId"],
            childColumns = ["productId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["userId"],
            childColumns = ["userId"],
            onDelete = ForeignKey.NO_ACTION,
        ),
    ],
    indices = [Index("productId"), Index("userId")],
)
data class CommentEntity(
    @PrimaryKey(autoGenerate = true) val commentId: Int = 0,
    val productId: Int,
    val userId: Int,
    val content: String,
    val createdAt: String,
)

@Entity(
    tableName = "Notifications",
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["userId"],
            childColumns = ["userId"],
            onDelete = ForeignKey.NO_ACTION,
        ),
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["userId"],
            childColumns = ["actorId"],
            onDelete = ForeignKey.NO_ACTION,
        ),
        ForeignKey(
            entity = ProductEntity::class,
            parentColumns = ["productId"],
            childColumns = ["productId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("userId"), Index("actorId"), Index("productId")],
)
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true) val notificationId: Int = 0,
    val userId: Int,
    val actorId: Int,
    val productId: Int,
    val message: String,
    val isRead: Boolean = false,
    val createdAt: String,
)
