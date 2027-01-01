package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface GarageDao {
    // Jobs
    @Query("SELECT * FROM bike_jobs ORDER BY createdAtMillis DESC, id DESC")
    fun observeJobs(): Flow<List<BikeJobEntity>>

    @Query("SELECT * FROM bike_jobs WHERE id = :id LIMIT 1")
    suspend fun getJobById(id: Long): BikeJobEntity?

    @Query("SELECT * FROM bike_jobs WHERE id = :id LIMIT 1")
    fun observeJobById(id: Long): Flow<BikeJobEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertJob(job: BikeJobEntity): Long

    @Update
    suspend fun updateJob(job: BikeJobEntity)

    @Query("SELECT COUNT(*) FROM bike_jobs")
    suspend fun getJobCount(): Int

    // Workers
    @Query("SELECT * FROM workers ORDER BY totalBikesRepaired DESC, id ASC")
    fun observeWorkers(): Flow<List<WorkerEntity>>

    @Query("SELECT * FROM workers WHERE name = :name LIMIT 1")
    suspend fun getWorkerByName(name: String): WorkerEntity?

    @Query("SELECT * FROM workers WHERE REPLACE(REPLACE(phone, ' ', ''), '+91', '') = REPLACE(REPLACE(:phone, ' ', ''), '+91', '') LIMIT 1")
    suspend fun getWorkerByPhone(phone: String): WorkerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorker(worker: WorkerEntity): Long

    @Update
    suspend fun updateWorker(worker: WorkerEntity)

    @Query("SELECT COUNT(*) FROM workers")
    suspend fun getWorkerCount(): Int

    // Family Members
    @Query("SELECT * FROM family_members ORDER BY id ASC")
    fun observeFamilyMembers(): Flow<List<FamilyMemberEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFamilyMember(member: FamilyMemberEntity): Long

    @Query("SELECT COUNT(*) FROM family_members")
    suspend fun getFamilyMemberCount(): Int

    // Expenses
    @Query("SELECT * FROM expenses ORDER BY createdAtMillis DESC, id DESC")
    fun observeExpenses(): Flow<List<ExpenseEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: ExpenseEntity): Long

    @Query("SELECT COUNT(*) FROM expenses")
    suspend fun getExpenseCount(): Int

    // Service Catalog
    @Query("SELECT * FROM service_catalog ORDER BY id DESC")
    fun observeServices(): Flow<List<ServiceCatalogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertService(service: ServiceCatalogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertServices(services: List<ServiceCatalogEntity>)

    @Query("SELECT COUNT(*) FROM service_catalog")
    suspend fun getServiceCount(): Int

    // Settings
    @Query("SELECT * FROM garage_settings WHERE id = 1 LIMIT 1")
    fun observeSettings(): Flow<GarageSettingsEntity?>

    @Query("SELECT * FROM garage_settings WHERE id = 1 LIMIT 1")
    suspend fun getSettings(): GarageSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: GarageSettingsEntity)
}
