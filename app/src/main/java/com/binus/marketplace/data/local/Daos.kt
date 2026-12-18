package com.binus.marketplace.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

@Dao
interface UserDao {
    @Query("SELECT * FROM Users WHERE LOWER(username) = LOWER(:username) LIMIT 1")
    suspend fun findByUsername(username: String): UserEntity?

    @Query("SELECT * FROM Users WHERE userId = :userId LIMIT 1")
    suspend fun findById(userId: Int): UserEntity?

    @Query("SELECT COUNT(*) FROM Users")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(user: UserEntity): Long

    @Update
    suspend fun update(user: UserEntity)
}

@Dao
interface ProductDao {
    @Query("SELECT * FROM Products WHERE isSold = 0 ORDER BY createdAt DESC LIMIT 30")
    suspend fun getUnsoldRecent(): List<ProductEntity>

    @Query(
        "SELECT * FROM Products WHERE isSold = 0 AND LOWER(itemName) LIKE '%' || LOWER(:keyword) || '%' ORDER BY createdAt DESC",
    )
    suspend fun searchUnsold(keyword: String): List<ProductEntity>

    @Query("SELECT * FROM Products WHERE sellerId = :sellerId ORDER BY createdAt DESC")
    suspend fun getBySeller(sellerId: Int): List<ProductEntity>

    @Query("SELECT * FROM Products WHERE productId = :productId LIMIT 1")
    suspend fun findById(productId: Int): ProductEntity?

    @Insert
    suspend fun insert(product: ProductEntity): Long

    @Update
    suspend fun update(product: ProductEntity)

    @Query("UPDATE Products SET isSold = 1 WHERE productId = :productId")
    suspend fun markAsSold(productId: Int)

    @Query("DELETE FROM Products WHERE productId = :productId")
    suspend fun deleteById(productId: Int)
}

@Dao
interface ProductImageDao {
    @Query("SELECT * FROM ProductImages WHERE productId = :productId ORDER BY sortOrder ASC")
    suspend fun getByProduct(productId: Int): List<ProductImageEntity>

    @Query("SELECT imageData FROM ProductImages WHERE productId = :productId ORDER BY sortOrder ASC LIMIT 1")
    suspend fun getThumbnail(productId: Int): String?

    @Insert
    suspend fun insertAll(images: List<ProductImageEntity>)

    @Query("DELETE FROM ProductImages WHERE productId = :productId")
    suspend fun deleteByProduct(productId: Int)
}

@Dao
interface CommentDao {
    @Query("SELECT * FROM Comments WHERE productId = :productId ORDER BY createdAt DESC")
    suspend fun getByProduct(productId: Int): List<CommentEntity>

    @Insert
    suspend fun insert(comment: CommentEntity): Long

    @Query("DELETE FROM Comments WHERE productId = :productId")
    suspend fun deleteByProduct(productId: Int)
}

@Dao
interface NotificationDao {
    @Query("SELECT * FROM Notifications WHERE userId = :userId ORDER BY createdAt DESC LIMIT 20")
    suspend fun getRecentForUser(userId: Int): List<NotificationEntity>

    @Query("SELECT COUNT(*) FROM Notifications WHERE userId = :userId AND isRead = 0")
    suspend fun countUnread(userId: Int): Int

    @Query("UPDATE Notifications SET isRead = 1 WHERE notificationId = :notificationId AND userId = :userId")
    suspend fun markRead(notificationId: Int, userId: Int): Int

    @Query("UPDATE Notifications SET isRead = 1 WHERE userId = :userId AND isRead = 0")
    suspend fun markAllRead(userId: Int)

    @Insert
    suspend fun insert(notification: NotificationEntity): Long

    @Query("DELETE FROM Notifications WHERE productId = :productId")
    suspend fun deleteByProduct(productId: Int)
}
