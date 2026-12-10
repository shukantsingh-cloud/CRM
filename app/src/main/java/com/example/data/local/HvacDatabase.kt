package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.security.PasswordHasher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Database(
    entities = [
        UserEntity::class,
        SessionEntity::class,
        AttendanceEntity::class,
        SalesLeadEntity::class,
        SalesPhotoEntity::class,
        SalesDocumentEntity::class,
        SalesMeetingEntity::class,
        SalesScheduleEntity::class,
        JobEntity::class,
        SiteIssueEntity::class,
        JobDailyLogEntity::class,
        JobChecklistEntity::class,
        JobMachineEntity::class,
        JobMachineUnitEntity::class,
        JobCommissioningEntity::class,
        JobHandoverReportEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class HvacDatabase : RoomDatabase() {
    abstract fun hvacDao(): HvacDao

    companion object {
        @Volatile
        private var INSTANCE: HvacDatabase? = null

        fun getInstance(context: Context): HvacDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    HvacDatabase::class.java,
                    "hvac_field_service.db"
                ).build().also { INSTANCE = it }
            }
        }

        /**
         * Seeds the 4 demo accounts specified in the Infinity HVAC master brief
         * using salted PBKDF2-HMAC-SHA256 password hashes on first launch.
         */
        suspend fun ensureSeededDemoAccounts(db: HvacDatabase) = withContext(Dispatchers.IO) {
            val dao = db.hvacDao()
            if (dao.countUsers() > 0) return@withContext
            val now = System.currentTimeMillis()
            val demoUsers = listOf(
                UserEntity(
                    username = "owner1",
                    passwordHash = PasswordHasher.hashPassword("owner123"),
                    role = "owner",
                    fullName = "Rajesh Menon",
                    phone = "9876543210",
                    email = "owner@infinityhvac.in",
                    createdAt = now
                ),
                UserEntity(
                    username = "tech1",
                    passwordHash = PasswordHasher.hashPassword("tech123"),
                    role = "technician",
                    fullName = "Marcus Vance",
                    phone = "9876543211",
                    email = "tech1@infinityhvac.in",
                    createdAt = now
                ),
                UserEntity(
                    username = "tech2",
                    passwordHash = PasswordHasher.hashPassword("tech123"),
                    role = "technician",
                    fullName = "Elena Rostova",
                    phone = "9876543212",
                    email = "tech2@infinityhvac.in",
                    createdAt = now
                ),
                UserEntity(
                    username = "sales1",
                    passwordHash = PasswordHasher.hashPassword("sales123"),
                    role = "sales",
                    fullName = "Priya Kulkarni",
                    phone = "9876543213",
                    email = "sales1@infinityhvac.in",
                    createdAt = now
                )
            )
            dao.insertUsers(demoUsers)
        }
    }
}
