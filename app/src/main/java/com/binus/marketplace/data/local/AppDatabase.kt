package com.binus.marketplace.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.binus.marketplace.data.PasswordUtils

@Database(
    entities = [
        UserEntity::class,
        ProductEntity::class,
        ProductImageEntity::class,
        CommentEntity::class,
        NotificationEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun productDao(): ProductDao
    abstract fun productImageDao(): ProductImageDao
    abstract fun commentDao(): CommentDao
    abstract fun notificationDao(): NotificationDao

    suspend fun ensureSeeded() {
        if (userDao().count() > 0) {
            backfillDemoAvatars()
            return
        }

        val budiId = userDao().insert(
            UserEntity(
                username = "budi",
                firstName = "Budi",
                lastName = "Santoso",
                passwordHash = PasswordUtils.hashPassword("Secret123"),
                bod = "2004-05-17T00:00:00",
                gender = "Male",
                phoneNumber = "081234567890",
                address = "BINUS Anggrek, Jl. Kebon Jeruk Raya No. 27",
                profileImage = "drawable://avatar_budi",
                lastActive = "2026-12-18T10:00:00",
                createdAt = "2026-12-01T08:00:00",
            ),
        ).toInt()

        val sitiId = userDao().insert(
            UserEntity(
                username = "siti",
                firstName = "Siti",
                lastName = "Rahma",
                passwordHash = PasswordUtils.hashPassword("Secret123"),
                bod = "2005-03-22T00:00:00",
                gender = "Female",
                phoneNumber = "085612345678",
                address = "BINUS Syahdan, Kemanggisan, Jakarta Barat",
                profileImage = "drawable://avatar_siti",
                lastActive = "2026-12-18T11:30:00",
                createdAt = "2026-12-02T09:00:00",
            ),
        ).toInt()

        val p1 = productDao().insert(
            ProductEntity(
                sellerId = budiId,
                itemName = "Kalkulator Ilmiah Casio FX-991EX",
                price = 285000,
                description = "Kondisi mulus 95%, lengkap dengan tutup geser. Cocok untuk mata kuliah Kalkulus, Aljabar Linear, dan Statistika. Bisa COD di kantin BINUS Anggrek.",
                isSold = false,
                createdAt = "2026-12-18T09:00:00",
            ),
        ).toInt()
        productImageDao().insertAll(listOf(ProductImageEntity(productId = p1, imageData = "drawable://img_sample_calculator", sortOrder = 1)))

        val p2 = productDao().insert(
            ProductEntity(
                sellerId = sitiId,
                itemName = "Tas Ransel Laptop 15.6 Inch",
                price = 185000,
                description = "Dipakai 1 semester, muat laptop 15.6 inch dan charger. Resleting aman, bahan anti cipratan. COD area BINUS Kemanggisan.",
                isSold = false,
                createdAt = "2026-12-18T08:30:00",
            ),
        ).toInt()
        productImageDao().insertAll(listOf(ProductImageEntity(productId = p2, imageData = "drawable://img_sample_backpack", sortOrder = 1)))

        val p3 = productDao().insert(
            ProductEntity(
                sellerId = sitiId,
                itemName = "Mouse Wireless Ergonomis Bluetooth",
                price = 165000,
                description = "Dual mode Bluetooth dan USB receiver, klik senyap, baterai awet. Kondisi mulus lengkap dengan dongle. COD area BINUS.",
                isSold = false,
                createdAt = "2026-12-17T16:20:00",
            ),
        ).toInt()
        productImageDao().insertAll(listOf(ProductImageEntity(productId = p3, imageData = "drawable://img_sample_mouse", sortOrder = 1)))

        val p4 = productDao().insert(
            ProductEntity(
                sellerId = budiId,
                itemName = "Keyboard Mechanical 75% Brown Switch",
                price = 420000,
                description = "Hot-swappable, kabel USB-C detachable, lampu backlight putih hangat. Enak untuk ngoding tugas kuliah dan tidak terlalu berisik di perpus.",
                isSold = false,
                createdAt = "2026-12-17T12:15:00",
            ),
        ).toInt()
        productImageDao().insertAll(listOf(ProductImageEntity(productId = p4, imageData = "drawable://img_sample_keyboard", sortOrder = 1)))

        val p5 = productDao().insert(
            ProductEntity(
                sellerId = sitiId,
                itemName = "Headset Wireless ANC Over-Ear",
                price = 550000,
                description = "Baterai awet sampai 30 jam, earpad masih empuk. Lengkap dengan pouch dan kabel charger. Cocok untuk kelas online dan fokus di BeeHub.",
                isSold = false,
                createdAt = "2026-12-16T19:45:00",
            ),
        ).toInt()
        productImageDao().insertAll(listOf(ProductImageEntity(productId = p5, imageData = "drawable://img_sample_headset", sortOrder = 1)))

        val p6 = productDao().insert(
            ProductEntity(
                sellerId = budiId,
                itemName = "Stand Laptop Aluminium Lipat",
                price = 85000,
                description = "Ringan, kokoh, muat laptop 13 sampai 16 inci. Sudah termasuk kantong kain bawaan.",
                isSold = true,
                createdAt = "2026-12-15T14:00:00",
            ),
        ).toInt()
        productImageDao().insertAll(listOf(ProductImageEntity(productId = p6, imageData = "drawable://img_sample_stand", sortOrder = 1)))

        commentDao().insert(
            CommentEntity(
                productId = p1,
                userId = sitiId,
                content = "Halo kak, kalkulatornya masih ada? Bisa COD di lantai 1 Anggrek besok jam 11?",
                createdAt = "2026-12-18T11:10:00",
            ),
        )
        notificationDao().insert(
            NotificationEntity(
                userId = budiId,
                actorId = sitiId,
                productId = p1,
                message = "Halo kak, kalkulatornya masih ada?",
                isRead = false,
                createdAt = "2026-12-18T11:10:00",
            ),
        )
        commentDao().insert(
            CommentEntity(
                productId = p2,
                userId = budiId,
                content = "Boleh nego tipis ke 165rb kak?",
                createdAt = "2026-12-18T10:45:00",
            ),
        )
        notificationDao().insert(
            NotificationEntity(
                userId = sitiId,
                actorId = budiId,
                productId = p2,
                message = "Boleh nego tipis ke 165rb kak?",
                isRead = false,
                createdAt = "2026-12-18T10:45:00",
            ),
        )
    }

    private suspend fun backfillDemoAvatars() {
        val budi = userDao().findByUsername("budi")
        if (budi != null && budi.profileImage.isNullOrBlank()) {
            userDao().update(budi.copy(profileImage = "drawable://avatar_budi"))
        }
        val siti = userDao().findByUsername("siti")
        if (siti != null && siti.profileImage.isNullOrBlank()) {
            userDao().update(siti.copy(profileImage = "drawable://avatar_siti"))
        }
    }

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "binus_marketplace.db",
                ).build().also { instance = it }
            }
    }
}
